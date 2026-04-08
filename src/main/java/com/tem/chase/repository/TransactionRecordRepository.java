package com.tem.chase.repository;

import com.tem.chase.entity.TransactionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransactionRecordRepository extends JpaRepository<TransactionRecord, Long> {

    List<TransactionRecord> findTop50ByOrderByReceivedAtDesc();

    long countByReceivedAtAfter(LocalDateTime since);

    long countByWalletAddress(String walletAddress);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM TransactionRecord t WHERE t.receivedAt >= :since")
    Double sumAmountSince(LocalDateTime since);
}
