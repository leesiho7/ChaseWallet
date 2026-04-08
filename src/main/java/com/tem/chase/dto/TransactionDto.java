package com.tem.chase.dto;

public record TransactionDto(
    String txHash,
    String walletAddress,
    String tokenSymbol,
    Double amount,
    String platform
) {}
