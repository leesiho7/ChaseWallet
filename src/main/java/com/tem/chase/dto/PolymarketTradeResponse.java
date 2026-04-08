package com.tem.chase.dto;

import lombok.Data;
import java.util.List;

@Data
public class PolymarketTradeResponse {

    private List<Trade> data;

    @Data
    public static class Trade {
        private String id;
        private String asset_id;          // Gamma API 조회용 token ID
        private String market;            // condition ID
        private String side;              // "BUY" | "SELL"
        private String price;             // 매수/매도 가격 (0~1)
        private String size;              // USDC 수량
        private String outcome;           // "Yes" | "No"
        private String status;            // "MATCHED" 인 것만 계산에 사용
        private String maker_address;
        private String transaction_hash;
        private String match_time;
    }
}
