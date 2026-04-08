package com.tem.chase.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
@Getter
public class PolymarketApiConfig {

    @Value("${polymarket.api.key}")
    private String apiKey;

    @Value("${polymarket.api.secret}")
    private String apiSecret;

    @Value("${polymarket.api.passphrase}")
    private String passphrase;

    @Value("${polymarket.api.url}")
    private String apiUrl;

    /**
     * 폴리마켓 API 통신에 사용할 RestTemplate 빈 등록
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}