package com.mongsang.dream.classifier;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Claude API 클라이언트 설정.
 *
 * <p>클라이언트는 내부에 HTTP 연결과 스레드를 들고 있어서 앱 전체에서 하나만 만들어 같이 쓴다(여러 스레드가 동시에 써도 안전).
 * Spring은 Bean의 close()를 앱이 꺼질 때 자동으로 불러 주므로 연결이 새지 않는다.
 */
@Configuration
@EnableConfigurationProperties(DreamAiProperties.class)
public class DreamAiConfig {

    /** 일시적인 오류(429, 5xx, 연결 끊김)는 SDK가 한 번 더 시도한다. 사용자가 오래 기다리지 않도록 1번만. */
    static final int MAX_RETRIES = 1;

    static final String API_KEY_HEADER = "x-api-key";

    @Bean
    public AnthropicClient dreamAiClient(DreamAiProperties properties) {
        AnthropicOkHttpClient.Builder builder =
                AnthropicOkHttpClient.builder().timeout(properties.timeout()).maxRetries(MAX_RETRIES);
        // 키가 비어 있어도 앱은 떠야 한다(로컬 개발, 테스트). 그때 분류 API는 503을 돌려준다.
        String apiKey = properties.apiKey() == null ? "" : properties.apiKey();
        builder.apiKey(apiKey);
        // SSAFY GMS 안내는 키를 x-api-key 헤더로 보내라고 한다. SDK는 기본으로 Authorization: Bearer를 쓰는데,
        // x-api-key를 직접 넣어 두면 SDK가 Bearer를 붙이지 않는다.
        builder.putHeader(API_KEY_HEADER, apiKey);
        if (properties.baseUrl() != null && !properties.baseUrl().isBlank()) {
            builder.baseUrl(properties.baseUrl());
        }
        return builder.build();
    }
}
