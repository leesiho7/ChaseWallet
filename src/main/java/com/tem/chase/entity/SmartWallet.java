package com.tem.chase.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.AllArgsConstructor;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SmartWallet {
    @Id
    private String address; // 지갑 주소 (PK)
    private String nickname;
    private Double winRate;
    private String source;  // 어디서 찾은 지갑인지 (ex: "HongKong_Web3_Event")
}
