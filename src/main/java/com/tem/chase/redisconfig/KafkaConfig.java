package com.tem.chase.redisconfig;

import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;

/**
 * Kafka 활성화 설정.
 * ConsumerFactory, KafkaListenerContainerFactory, ObjectMapper는
 * Spring Boot가 application.properties(spring.kafka.*)를 읽어 자동 구성합니다.
 */
@EnableKafka
@Configuration
public class KafkaConfig {
}
