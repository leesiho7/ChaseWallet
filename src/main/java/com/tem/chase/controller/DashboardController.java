package com.tem.chase.controller;

import com.tem.chase.dto.WalletSummaryDto;
import com.tem.chase.entity.TransactionRecord;
import com.tem.chase.repository.SmartWalletRepository;
import com.tem.chase.repository.TransactionRecordRepository;
import com.tem.chase.service.PolymarketWinRateService;
import com.tem.chase.service.SseService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DashboardController {

    private final SmartWalletRepository walletRepository;
    private final TransactionRecordRepository transactionRepository;
    private final SseService sseService;
    private final PolymarketWinRateService winRateService;

    @GetMapping("/wallets")
    public List<WalletSummaryDto> getWallets() {
        return walletRepository.findAll().stream()
            .map(w -> new WalletSummaryDto(
                w.getAddress(),
                w.getNickname(),
                w.getWinRate(),
                w.getSource(),
                transactionRepository.countByWalletAddress(w.getAddress())
            ))
            .sorted((a, b) -> Double.compare(
                b.winRate() != null ? b.winRate() : 0,
                a.winRate() != null ? a.winRate() : 0
            ))
            .collect(Collectors.toList());
    }

    @GetMapping("/recent-transactions")
    public List<TransactionRecord> getRecentTransactions() {
        return transactionRepository.findTop50ByOrderByReceivedAtDesc();
    }

    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        var wallets = walletRepository.findAll();
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();

        long todayTrades = transactionRepository.countByReceivedAtAfter(todayStart);
        Double todayVolume = transactionRepository.sumAmountSince(todayStart);

        OptionalDouble avgWinRate = wallets.stream()
            .filter(w -> w.getWinRate() != null)
            .mapToDouble(w -> w.getWinRate())
            .average();

        Map<String, Object> stats = new HashMap<>();
        stats.put("trackedWallets", wallets.size());
        stats.put("avgWinRate", avgWinRate.isPresent()
            ? Math.round(avgWinRate.getAsDouble() * 10.0) / 10.0 : 0.0);
        stats.put("todayTrades", todayTrades);
        stats.put("todayVolume", todayVolume != null ? todayVolume : 0.0);
        return stats;
    }

    /** 승률 수동 갱신 (테스트 / 즉시 반영용) */
    @PostMapping("/update-win-rates")
    public ResponseEntity<String> triggerWinRateUpdate() {
        winRateService.updateAllWalletWinRates();
        return ResponseEntity.ok("승률 업데이트 완료");
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(HttpServletResponse response) {
        // ngrok · 리버스 프록시 버퍼링 방지 — SSE 실시간 전달 보장
        response.setHeader("X-Accel-Buffering", "no");
        response.setHeader("Cache-Control", "no-cache, no-transform");
        response.setHeader("Connection", "keep-alive");
        return sseService.createEmitter();
    }
}
