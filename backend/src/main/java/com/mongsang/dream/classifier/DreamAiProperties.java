package com.mongsang.dream.classifier;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 꿈 분류 AI 호출 설정. application.yml의 mongsang.ai.* 값이 들어온다.
 *
 * <p>키는 환경 변수 MONGSANG_AI_API_KEY로만 넣고 커밋하지 않는다. toString()에서 키를 가려서, 실수로 로그에 찍혀도 키가
 * 새지 않게 한다.
 *
 * @param baseUrl AI API 기본 주소. SSAFY GMS는 https://gms.ssafy.io/gmsapi/api.anthropic.com
 * @param apiKey API 키 (SSAFY GMS KEY)
 * @param model 모델 이름 (예: claude-opus-5-5)
 * @param timeout 응답을 기다리는 최대 시간
 */
@ConfigurationProperties(prefix = "mongsang.ai")
public record DreamAiProperties(String baseUrl, String apiKey, String model, Duration timeout) {

    /** 한 번 재시도해도 nginx가 기다리는 시간(기본 60초) 안에 끝나도록 30초보다 짧게 잡는다. */
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(25);

    public DreamAiProperties {
        if (timeout == null) {
            timeout = DEFAULT_TIMEOUT;
        }
    }

    /** 주소, 키, 모델이 모두 채워져 있어야 AI를 부를 수 있다. */
    public boolean isConfigured() {
        return hasText(baseUrl) && hasText(apiKey) && hasText(model);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    @Override
    public String toString() {
        return "DreamAiProperties[baseUrl=" + baseUrl + ", apiKey=" + (hasText(apiKey) ? "****" : "(empty)")
                + ", model=" + model + ", timeout=" + timeout + "]";
    }
}
