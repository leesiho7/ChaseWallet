package com.tem.chase.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
public class TelegramBotService {

    private final String token;
    private final String chatId;
    private final RestTemplate restTemplate;

    // application.properties의 값을 생성자로 주입받음
    public TelegramBotService(
            @Value("${telegram.bot.token}") String token,
            @Value("${telegram.chat.id}") String chatId) {
        this.token = token;
        this.chatId = chatId;
        this.restTemplate = new RestTemplate();
        log.info("🚀 텔레그램 서비스 초기화 완료: Chat ID = {}", chatId);
    }

    /**
     * 텔레그램으로 HTML 메시지를 전송합니다.
     * @param text HTML 태그가 포함된 메시지 본문
     */
    public void sendMessage(String text) {
        try {
            // URL 파라미터로 보낼 때 문자가 깨지지 않도록 인코딩 (필수)
            String encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8);
            
            // parse_mode=HTML 옵션을 붙여야 <b>, <a> 태그 등이 작동함
            String url = String.format(
                    "https://api.telegram.org/bot%s/sendMessage?chat_id=%s&parse_mode=HTML&text=%s",
                    token, chatId, encodedText
            );

            restTemplate.getForObject(url, String.class);
            log.info("✅ 텔레그램 알림 전송 성공");
        } catch (Exception e) {
            log.error("❌ 텔레그램 알림 전송 실패: {}", e.getMessage());
        }
    }
}