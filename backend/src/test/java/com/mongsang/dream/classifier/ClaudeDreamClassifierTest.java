package com.mongsang.dream.classifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anthropic.client.AnthropicClient;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * 진짜 AI 대신 테스트 안에서 띄운 작은 HTTP 서버가 응답한다.
 *
 * <p>SDK가 실제로 보내는 요청(주소, 헤더, 본문)과, 응답을 분류 결과로 바꾸는 과정을 네트워크와 키 없이 확인한다.
 */
class ClaudeDreamClassifierTest {

    private static final String API_KEY = "test-key";
    private static final String MODEL = "claude-opus-5-5";

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final AtomicReference<String> responseBody = new AtomicReference<>();
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private final AtomicReference<String> lastPath = new AtomicReference<>();
    private final AtomicReference<String> lastApiKey = new AtomicReference<>();
    private final AtomicReference<String> lastAuthorization = new AtomicReference<>();
    private final AtomicReference<String> lastRequestBody = new AtomicReference<>();
    private final AtomicInteger requestCount = new AtomicInteger();

    private HttpServer server;
    private AnthropicClient client;
    private ClaudeDreamClassifier classifier;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestCount.incrementAndGet();
            lastPath.set(exchange.getRequestURI().getPath());
            lastApiKey.set(exchange.getRequestHeaders().getFirst("x-api-key"));
            lastAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            lastRequestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus.get(), body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();

        // SSAFY GMS처럼 기본 주소 뒤에 경로가 붙은 형태로 흉내 낸다.
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/gmsapi/api.anthropic.com";
        // 앱과 똑같은 설정(DreamAiConfig)으로 클라이언트를 만든다.
        DreamAiProperties properties = new DreamAiProperties(baseUrl, API_KEY, MODEL, Duration.ofSeconds(5));
        client = new DreamAiConfig().dreamAiClient(properties);
        classifier = new ClaudeDreamClassifier(client, properties);
    }

    @AfterEach
    void tearDown() {
        client.close();
        server.stop(0);
    }

    @Test
    @DisplayName("GMS 주소의 /v1/messages로 키, 모델, 구조화 출력, 낮은 effort를 담아 요청하고 길몽 결과를 돌려준다")
    void classifyGood() {
        // given
        respondWith(answer("GOOD", "합격 응원", "설렘", "좋은 꿈이에요."), "end_turn");

        // when
        DreamClassification result = classifier.classify("문이 열리는 꿈");

        // then
        assertThat(result.fortune()).isEqualTo(Fortune.GOOD);
        assertThat(result.tag()).isEqualTo(DreamTag.SUCCESS);
        assertThat(result.mood()).isEqualTo("설렘");
        assertThat(result.reading()).isEqualTo("좋은 꿈이에요.");
        assertThat(result.model()).isEqualTo(MODEL);
        assertThat(result.score()).isEqualTo(85);

        assertThat(lastPath.get()).isEqualTo("/gmsapi/api.anthropic.com/v1/messages");
        assertThat(lastApiKey.get()).isEqualTo(API_KEY);
        assertThat(lastAuthorization.get()).isNull();
        JsonNode request = jsonMapper.readTree(lastRequestBody.get());
        assertThat(request.path("model").asString()).isEqualTo(MODEL);
        assertThat(request.path("messages").path(0).toString()).contains("문이 열리는 꿈");
        assertThat(request.path("output_config").path("effort").asString()).isEqualTo("low");
        assertThat(request.path("output_config").path("format").path("type").asString())
                .isEqualTo("json_schema");
    }

    @Test
    @DisplayName("전통 해몽을 기준으로 분류하라는 지시를 시스템 프롬프트에 담아 보낸다")
    void sendsTraditionalReadingRule() {
        // given
        respondWith(answer("GOOD", "풍요", "든든함", "재물이 들어오는 꿈이에요."), "end_turn");

        // when
        classifier.classify("엄청나게 큰 똥을 밟았다");

        // then
        JsonNode request = jsonMapper.readTree(lastRequestBody.get());
        assertThat(request.path("system").toString()).contains("한국 전통 해몽을 기준으로");
    }

    @Test
    @DisplayName("흉몽이면 태그와 분위기 없이 돌려준다")
    void classifyBad() {
        // given
        respondWith(answer("BAD", "", "", "무거운 꿈이었네요."), "end_turn");

        // when
        DreamClassification result = classifier.classify("쫓기는 꿈");

        // then
        assertThat(result.fortune()).isEqualTo(Fortune.BAD);
        assertThat(result.tag()).isNull();
        assertThat(result.mood()).isNull();
    }

    @Test
    @DisplayName("6종에 없는 태그를 돌려주면 임의로 고치지 않고 실패로 처리한다")
    void unknownTag() {
        // given
        respondWith(answer("GOOD", "행운", "설렘", "풀이"), "end_turn");

        // when, then
        assertThatThrownBy(() -> classifier.classify("꿈 이야기")).isInstanceOf(DreamClassifierException.class);
    }

    @Test
    @DisplayName("AI가 거절(refusal)로 끝내면 실패로 처리한다")
    void refusal() {
        // given
        respondWith(answer("GOOD", "인연", "설렘", "풀이"), "refusal");

        // when, then
        assertThatThrownBy(() -> classifier.classify("꿈 이야기")).isInstanceOf(DreamClassifierException.class);
    }

    @Test
    @DisplayName("길이 제한(max_tokens)으로 잘리면 실패로 처리한다")
    void maxTokens() {
        // given
        respondWith(answer("GOOD", "인연", "설렘", "풀이"), "max_tokens");

        // when, then
        assertThatThrownBy(() -> classifier.classify("꿈 이야기")).isInstanceOf(DreamClassifierException.class);
    }

    @Test
    @DisplayName("AI 서버가 500을 돌려주면 실패로 처리한다")
    void serverError() {
        // given
        responseStatus.set(500);
        responseBody.set("{\"type\":\"error\",\"error\":{\"type\":\"api_error\",\"message\":\"boom\"}}");

        // when, then
        assertThatThrownBy(() -> classifier.classify("꿈 이야기")).isInstanceOf(DreamClassifierException.class);
    }

    @Test
    @DisplayName("키가 설정되지 않았으면 AI를 부르지 않고 실패로 처리한다")
    void notConfigured() {
        // given
        ClaudeDreamClassifier notConfigured =
                new ClaudeDreamClassifier(client, new DreamAiProperties("http://unused", "", MODEL, null));

        // when, then
        assertThatThrownBy(() -> notConfigured.classify("꿈 이야기")).isInstanceOf(DreamClassifierException.class);
        assertThat(requestCount.get()).isZero();
    }

    @Test
    @DisplayName("설정 값을 문자열로 바꿔도 API 키는 드러나지 않는다")
    void propertiesHideApiKey() {
        DreamAiProperties properties = new DreamAiProperties("http://x", "secret-key", MODEL, null);
        assertThat(properties.toString()).doesNotContain("secret-key").contains("****");
    }

    private String answer(String fortune, String tag, String mood, String reading) {
        return jsonMapper.writeValueAsString(
                Map.of("fortune", fortune, "tag", tag, "mood", mood, "reading", reading, "score", 85));
    }

    /** Claude Messages API 응답 모양으로 감싼다. 구조화 출력은 text 블록 안에 JSON 문자열로 온다. */
    private void respondWith(String answerJson, String stopReason) {
        responseStatus.set(200);
        responseBody.set(jsonMapper.writeValueAsString(Map.of(
                "id",
                "msg_test",
                "type",
                "message",
                "role",
                "assistant",
                "model",
                MODEL,
                "content",
                java.util.List.of(Map.of("type", "text", "text", answerJson)),
                "stop_reason",
                stopReason,
                "usage",
                Map.of("input_tokens", 10, "output_tokens", 20))));
    }
}
