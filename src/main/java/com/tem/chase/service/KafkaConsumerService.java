package com.tem.chase.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tem.chase.dto.TransactionDto;
import com.tem.chase.entity.TransactionRecord;
import com.tem.chase.repository.SmartWalletRepository;
import com.tem.chase.repository.TransactionRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaConsumerService {

    private final ObjectMapper objectMapper;
    private final WalletMatchService walletMatchService;
    private final TransactionRecordRepository transactionRepository;
    private final SmartWalletRepository walletRepository;
    private final SseService sseService;

    @KafkaListener(topics = "wallet-trades")
    public void consume(String message) {
        try {
            log.info("Kafka 메시지 수신: {}", message);

            TransactionDto tx = objectMapper.readValue(message, TransactionDto.class);

            // DB에서 닉네임 조회
            String nickname = walletRepository.findById(tx.walletAddress())
                .map(w -> w.getNickname())
                .orElse(tx.walletAddress().substring(0, 8) + "...");

            // 트랜잭션 DB 저장
            TransactionRecord record = TransactionRecord.builder()
                .txHash(tx.txHash())
                .walletAddress(tx.walletAddress())
                .nickname(nickname)
                .tokenSymbol(tx.tokenSymbol())
                .amount(tx.amount())
                .platform(tx.platform())
                .receivedAt(LocalDateTime.now())
                .build();

            transactionRepository.save(record);

            // SSE로 모든 연결된 브라우저에 실시간 브로드캐스트
            sseService.broadcast(record);

            // 텔레그램 알림
            walletMatchService.checkAndNotify(tx);

        } catch (Exception e) {
            log.error("Kafka 메시지 처리 중 에러: {}", e.getMessage());
        }
    }
}
