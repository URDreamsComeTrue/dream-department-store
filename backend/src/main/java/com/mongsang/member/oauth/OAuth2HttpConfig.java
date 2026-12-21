package com.mongsang.member.oauth;

import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** 소셜 로그인 제공자를 부를 HTTP 클라이언트. 제공자가 느려도 요청 스레드가 오래 묶이지 않도록 시간 제한을 둔다 */
@Configuration
@EnableConfigurationProperties(OAuth2Properties.class)
public class OAuth2HttpConfig {

    public static final String REST_CLIENT = "oauth2RestClient";

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(5);

    @Bean(REST_CLIENT)
    public RestClient oauth2RestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        return RestClient.builder().requestFactory(factory).build();
    }
}
