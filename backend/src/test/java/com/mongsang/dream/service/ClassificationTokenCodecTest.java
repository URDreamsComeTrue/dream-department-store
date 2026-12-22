package com.mongsang.dream.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ClassificationTokenCodecTest {

    private static final String SECRET = "test-secret-test-secret-test-secret";
    private static final Instant ISSUED_AT = Instant.parse("2026-12-21T00:00:00Z");
    private static final String CONTENT = "문이 열리는 꿈을 꿨어요";
    private static final DreamClassification GOOD =
            new DreamClassification(Fortune.GOOD, DreamTag.SUCCESS, "설렘", "좋은 꿈이에요.", "test-model", 85);

    private final ClassificationTokenCodec codec = codecAt(ISSUED_AT, SECRET);

    @Test
    @DisplayName("발급한 표를 같은 내용으로 확인하면 분류 결과가 그대로 나온다")
    void roundTrip() {
        // given
        String token = codec.issue(CONTENT, GOOD);

        // when, then
        assertThat(codec.verify(token, CONTENT)).contains(GOOD);
    }

    @Test
    @DisplayName("점수가 없는 잔잔한 꿈도 표로 만들었다가 그대로 꺼낸다")
    void roundTripWithoutScore() {
        DreamClassification calm =
                new DreamClassification(Fortune.CALM, DreamTag.HEALTH, "고요함", "잔잔한 꿈이에요.", "test-model", null);

        assertThat(codec.verify(codec.issue(CONTENT, calm), CONTENT)).contains(calm);
    }

    @Test
    @DisplayName("앞뒤 공백만 다른 내용은 같은 꿈으로 본다")
    void ignoresSurroundingWhitespace() {
        String token = codec.issue(CONTENT, GOOD);

        assertThat(codec.verify(token, "  " + CONTENT + "\n")).contains(GOOD);
    }

    @Test
    @DisplayName("내용이 다르면 거절한다")
    void rejectsOtherContent() {
        String token = codec.issue(CONTENT, GOOD);

        assertThat(codec.verify(token, "다른 꿈 이야기예요")).isEmpty();
    }

    @Test
    @DisplayName("분류 칸을 바꿔치기하면 서명이 맞지 않아 거절한다")
    void rejectsTamperedFortune() {
        // given: 잔잔한 꿈 표의 분류 칸만 GOOD으로 바꾼다
        DreamClassification calm =
                new DreamClassification(Fortune.CALM, DreamTag.HEALTH, "고요함", "잔잔한 꿈이에요.", "test-model", null);
        String[] parts = codec.issue(CONTENT, calm).split("\\.");
        parts[3] = Base64.getUrlEncoder().withoutPadding().encodeToString("GOOD".getBytes(StandardCharsets.UTF_8));
        String tampered = String.join(".", parts);

        // when, then
        assertThat(codec.verify(tampered, CONTENT)).isEmpty();
    }

    @Test
    @DisplayName("다른 비밀 키로 만든 표는 거절한다")
    void rejectsOtherSecret() {
        String token = codecAt(ISSUED_AT, "another-secret-another-secret").issue(CONTENT, GOOD);

        assertThat(codec.verify(token, CONTENT)).isEmpty();
    }

    @Test
    @DisplayName("유효 시간이 지나면 거절하고, 딱 그 시각까지는 받아 준다")
    void expires() {
        String token = codec.issue(CONTENT, GOOD);
        Instant deadline = ISSUED_AT.plus(DreamPolicy.CLASSIFICATION_TOKEN_TTL);

        assertThat(codecAt(deadline, SECRET).verify(token, CONTENT)).contains(GOOD);
        assertThat(codecAt(deadline.plusSeconds(1), SECRET).verify(token, CONTENT))
                .isEmpty();
    }

    @Test
    @DisplayName("형식이 깨진 표나 빈 값은 예외 없이 거절한다")
    void rejectsGarbage() {
        assertThat(codec.verify(null, CONTENT)).isEmpty();
        assertThat(codec.verify("", CONTENT)).isEmpty();
        assertThat(codec.verify("v2.a.b", CONTENT)).isEmpty();
        assertThat(codec.verify("v2.!.!.!.!.!.!.!.!.!", CONTENT)).isEmpty();
    }

    @Test
    @DisplayName("흉몽에는 표를 만들지 않는다")
    void badDreamHasNoToken() {
        DreamClassification bad = new DreamClassification(Fortune.BAD, null, null, "무거운 꿈이었네요.", "m", null);

        assertThatThrownBy(() -> codec.issue(CONTENT, bad)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("비밀 키가 비어 있으면 무작위 키를 써서, 다른 인스턴스의 표는 통하지 않는다")
    void randomSecretWhenEmpty() {
        ClassificationTokenCodec first = codecAt(ISSUED_AT, "");
        ClassificationTokenCodec second = codecAt(ISSUED_AT, "");
        String token = first.issue(CONTENT, GOOD);

        assertThat(first.verify(token, CONTENT)).contains(GOOD);
        assertThat(second.verify(token, CONTENT)).isEmpty();
    }

    private static ClassificationTokenCodec codecAt(Instant now, String secret) {
        return new ClassificationTokenCodec(secret, Clock.fixed(now, ZoneId.of("Asia/Seoul")));
    }
}
