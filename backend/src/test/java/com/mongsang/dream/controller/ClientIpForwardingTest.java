package com.mongsang.dream.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.MysqlTestContainer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * 프록시(Caddy, nginx) 뒤에서도 실제 방문자의 IP로 세는지 확인한다.
 *
 * <p>X-Forwarded-For는 Tomcat이 처리하므로 MockMvc로는 확인할 수 없다. 그래서 진짜 서버를 빈 포트에 띄운다.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = "mongsang.auction.auto-close=false")
@ImportTestcontainers(MysqlTestContainer.class)
class ClientIpForwardingTest {

    private static final String VISITOR_IP = "203.0.113.9";
    private static final String CADDY_IP = "172.18.0.2";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
        given(dreamClassifier.classify(anyString()))
                .willReturn(new DreamClassification(Fortune.GOOD, DreamTag.WEALTH, "포근함", "좋은 꿈이에요.", "fake", 85));
    }

    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("프록시를 거쳐 온 요청은 프록시가 아니라 방문자의 IP로 기록한다")
    void recordsVisitorIp() throws Exception {
        // when
        int status = classify(VISITOR_IP + ", " + CADDY_IP);

        // then
        assertThat(status).isEqualTo(200);
        assertThat(recordedIp()).isEqualTo(VISITOR_IP);
    }

    @Test
    @DisplayName("방문자가 헤더 앞에 가짜 IP를 적어 보내도 프록시가 확인한 IP로 기록한다")
    void ignoresSpoofedIp() throws Exception {
        // when
        int status = classify("198.51.100.1, " + VISITOR_IP + ", " + CADDY_IP);

        // then
        assertThat(status).isEqualTo(200);
        assertThat(recordedIp()).isEqualTo(VISITOR_IP);
    }

    private int classify(String forwardedFor) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + port + "/api/dreams/classifications"))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", forwardedFor)
                .POST(HttpRequest.BodyPublishers.ofString("{\"content\":\"돼지가 들어오는 꿈\"}"))
                .build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }

    private String recordedIp() {
        return jdbcTemplate.queryForObject("SELECT client_ip FROM classification_usage", String.class);
    }
}
