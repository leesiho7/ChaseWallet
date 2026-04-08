package com.tem.chase.dto;

public record WalletSummaryDto(
    String address,
    String nickname,
    Double winRate,
    String source,
    long detectionCount
) {}
