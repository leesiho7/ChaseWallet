package com.tem.chase.repository;

import com.tem.chase.entity.SmartWallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SmartWalletRepository extends JpaRepository<SmartWallet, String> {
    // PK가 String(address) 이므로 findById(walletAddress) 로 바로 조회 가능
    // 별도 커스텀 메서드 불필요
}
