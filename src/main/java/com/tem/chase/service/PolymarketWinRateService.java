package com.tem.chase.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tem.chase.config.PolymarketApiConfig;
import com.tem.chase.dto.PolymarketTradeResponse;
import com.tem.chase.repository.SmartWalletRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PolymarketWinRateService {

    private final PolymarketApiConfig  apiConfig;
    private final SmartWalletRepository walletRepository;
    private final RestTemplate          restTemplate;
    private final ObjectMapper          objectMapper;

    private static final String GAMMA_BASE = "https://gamma-api.polymarket.com";

    // ── 정기 스케줄 (1시간마다) ──────────────────────────────────────────────

    @Scheduled(fixedDelay = 3_600_000, initialDelay = 10_000)
    public void scheduledUpdate() {
        log.info("[WinRate] 정기 승률 업데이트 시작");
        updateAllWalletWinRates();
    }

    // ── 전체 지갑 업데이트 (REST 엔드포인트에서도 수동 호출 가능) ──────────

    @Transactional
    public void updateAllWalletWinRates() {
        walletRepository.findAll().forEach(wallet -> {
            try {
                double rate = calculateWinRate(wallet.getAddress());
                wallet.setWinRate(rate);
                walletRepository.save(wallet);
                log.info("[WinRate] {} → {}%", wallet.getNickname(), rate);
            } catch (Exception e) {
                log.error("[WinRate] {} 업데이트 실패: {}", wallet.getAddress(), e.getMessage());
            }
        });
    }

    // ── 단일 지갑 승률 계산 ──────────────────────────────────────────────────

    public double calculateWinRate(String walletAddress) throws Exception {
        List<PolymarketTradeResponse.Trade> trades = fetchTrades(walletAddress);

        if (trades.isEmpty()) {
            log.info("[WinRate] {} — 거래 내역 없음", walletAddress);
            return 0.0;
        }

        int wins = 0, losses = 0;
        // assetId 기준으로 Gamma API 중복 호출 방지
        Map<String, Boolean> cache = new HashMap<>();

        for (PolymarketTradeResponse.Trade trade : trades) {
            if (!"MATCHED".equals(trade.getStatus())) continue;

            String assetId  = trade.getAsset_id();
            String outcome  = trade.getOutcome();
            if (assetId == null || outcome == null) continue;

            if (!cache.containsKey(assetId)) {
                Boolean won = resolveMarket(assetId, outcome);
                if (won == null) continue;   // 미결 마켓 → 계산 제외
                cache.put(assetId, won);
            }

            Boolean won = cache.get(assetId);
            if (won == null) continue;
            if (won) wins++; else losses++;
        }

        int total = wins + losses;
        if (total == 0) return 0.0;

        double rate = wins * 100.0 / total;
        return Math.round(rate * 10.0) / 10.0;   // 소수점 1자리
    }

    // ── CLOB API: 거래 내역 조회 ─────────────────────────────────────────────

    private List<PolymarketTradeResponse.Trade> fetchTrades(String walletAddress) throws Exception {
        String path      = "/trades?maker_address=" + walletAddress + "&limit=500";
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String signature = generateSignature(timestamp, "GET", path, "");

        HttpHeaders headers = new HttpHeaders();
        headers.set("POLY-API-KEY",    apiConfig.getApiKey());
        headers.set("POLY-SIGNATURE",  signature);
        headers.set("POLY-TIMESTAMP",  timestamp);
        headers.set("POLY-PASSPHRASE", apiConfig.getPassphrase());

        try {
            ResponseEntity<PolymarketTradeResponse> resp = restTemplate.exchange(
                apiConfig.getApiUrl() + path,
                HttpMethod.GET,
                new HttpEntity<>(headers),
                PolymarketTradeResponse.class
            );
            if (resp.getBody() == null || resp.getBody().getData() == null) return List.of();
            return resp.getBody().getData();

        } catch (HttpClientErrorException e) {
            log.error("[CLOB] {} 거래 조회 실패 {}: {}", walletAddress,
                      e.getStatusCode(), e.getResponseBodyAsString());
            return List.of();
        }
    }

    // ── Gamma API: 마켓 결과 확인 ────────────────────────────────────────────

    /**
     * @return true = 해당 포지션 승리, false = 패배, null = 마켓 아직 미결
     */
    private Boolean resolveMarket(String assetId, String tradedOutcome) {
        try {
            String url = GAMMA_BASE + "/markets?clob_token_ids=" + assetId;
            ResponseEntity<String> resp = restTemplate.getForEntity(url, String.class);
            if (resp.getBody() == null) return null;

            JsonNode markets = objectMapper.readTree(resp.getBody());
            if (!markets.isArray() || markets.isEmpty()) return null;

            JsonNode market = markets.get(0);
            // 아직 열려 있는 마켓이면 결과 없음
            if (!market.path("closed").asBoolean(false)) return null;

            JsonNode tokens = market.get("tokens");
            if (tokens == null || !tokens.isArray()) return null;

            for (JsonNode token : tokens) {
                if (!assetId.equals(token.path("token_id").asText())) continue;

                // winner 필드 우선 사용
                if (token.has("winner")) {
                    return token.path("winner").asBoolean(false);
                }
                // 없으면 price로 판단 (결과 확정 시 승리 = 1.0, 패배 = 0.0)
                double price = token.path("price").asDouble(-1);
                if (price >= 0) return price > 0.99;
            }
        } catch (Exception e) {
            log.warn("[Gamma] 마켓 조회 실패 assetId={}: {}", assetId, e.getMessage());
        }
        return null;
    }

    // ── HMAC-SHA256 서명 생성 ────────────────────────────────────────────────

    private String generateSignature(String timestamp, String method,
                                     String path, String body) throws Exception {
        String message    = timestamp + method.toUpperCase() + path + body;
        byte[] secretBytes = Base64.getDecoder().decode(apiConfig.getApiSecret());
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
        byte[] hash = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }
}
