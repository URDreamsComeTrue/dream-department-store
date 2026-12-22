package com.mongsang.dream.service;

import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 분류 결과 표(classificationToken)를 만들고 확인한다.
 *
 * <p>왜 필요한가: 꿈 분류 결과는 DB에 저장하지 않는다(분류만으로는 아무것도 남기지 않는 규칙). 그런데 사용자가 "보관하기"를
 * 누르면 그때 본 결과 그대로 저장해야 한다. AI를 다시 부르면 결과가 달라질 수 있어서, 분류할 때 결과에 서버만 아는 비밀 키로
 * 서명(HMAC-SHA256)을 붙여 브라우저에 맡겨 두고, 보관할 때 돌려받아 서명을 확인한다. 브라우저가 값을 하나라도 바꾸면 서명이
 * 맞지 않아 거절된다.
 *
 * <p>표 모양: {@code v2.발급시각.내용해시.분류.태그.분위기.풀이.모델.점수.서명} (각 칸은 Base64URL). 꿈 내용은 표에 넣지 않고
 * 해시만 넣는다. 보관 요청에 함께 온 내용의 해시와 맞는지 확인한다.
 *
 * <p>상태를 갖지 않는다(키는 만들 때 한 번 정해짐). Mac 객체는 스레드에 안전하지 않아서 호출할 때마다 새로 만든다.
 */
@Component
public class ClassificationTokenCodec {

    private static final Logger log = LoggerFactory.getLogger(ClassificationTokenCodec.class);

    private static final String ALGORITHM = "HmacSHA256";
    private static final String VERSION = "v2";
    private static final String SEPARATOR = ".";
    private static final int FIELD_COUNT = 10;
    private static final int RANDOM_SECRET_BYTES = 32;
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final SecretKeySpec key;
    private final Clock clock;

    public ClassificationTokenCodec(@Value("${mongsang.dream.token-secret:}") String secret, Clock clock) {
        this.key = new SecretKeySpec(secretBytes(secret), ALGORITHM);
        this.clock = clock;
    }

    /** 길몽, 잔잔한 꿈의 분류 결과에 서명을 붙인 표를 만든다. */
    public String issue(String content, DreamClassification classification) {
        if (classification.fortune() == Fortune.BAD) {
            throw new IllegalArgumentException("BAD dream cannot be kept");
        }
        String payload = String.join(
                SEPARATOR,
                VERSION,
                encode(String.valueOf(clock.instant().getEpochSecond())),
                encode(Dream.hashOf(content)),
                encode(classification.fortune().name()),
                encode(classification.tag().name()),
                encode(classification.mood()),
                encode(classification.reading()),
                encode(Objects.requireNonNullElse(classification.model(), "")),
                encode(classification.score() == null ? "" : String.valueOf(classification.score())));
        return payload + SEPARATOR + sign(payload);
    }

    /**
     * 표를 확인하고 분류 결과를 꺼낸다.
     *
     * @return 서명이 맞고, 시간이 지나지 않았고, 내용이 같으면 분류 결과. 하나라도 어긋나면 빈 값
     */
    public Optional<DreamClassification> verify(String token, String content) {
        if (token == null || content == null) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.", -1);
        if (parts.length != FIELD_COUNT || !VERSION.equals(parts[0])) {
            return Optional.empty();
        }
        int signatureStart = token.lastIndexOf(SEPARATOR);
        String payload = token.substring(0, signatureStart);
        byte[] expected = sign(payload).getBytes(StandardCharsets.US_ASCII);
        byte[] actual = parts[FIELD_COUNT - 1].getBytes(StandardCharsets.US_ASCII);
        // 한 글자씩 비교하다 중간에 멈추면 걸린 시간으로 서명을 추측할 수 있어서, 항상 끝까지 비교하는 함수를 쓴다.
        if (!MessageDigest.isEqual(expected, actual)) {
            return Optional.empty();
        }
        try {
            Instant issuedAt = Instant.ofEpochSecond(Long.parseLong(decode(parts[1])));
            if (issuedAt.plus(DreamPolicy.CLASSIFICATION_TOKEN_TTL).isBefore(clock.instant())) {
                return Optional.empty();
            }
            if (!decode(parts[2]).equals(Dream.hashOf(content))) {
                return Optional.empty();
            }
            return Optional.of(new DreamClassification(
                    Fortune.valueOf(decode(parts[3])),
                    DreamTag.valueOf(decode(parts[4])),
                    decode(parts[5]),
                    decode(parts[6]),
                    decode(parts[7]),
                    parts[8].isEmpty() ? null : Integer.valueOf(decode(parts[8]))));
        } catch (IllegalArgumentException e) {
            // 서명은 맞는데 값이 이상한 경우: 이 서버가 예전 형식으로 만든 표 등. 위조가 아니므로 조용히 거절한다.
            return Optional.empty();
        }
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return ENCODER.encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            // HmacSHA256은 모든 자바 실행 환경이 제공하고 키도 비어 있지 않으므로 여기 올 일은 없다.
            throw new IllegalStateException("cannot sign classification token", e);
        }
    }

    private static String encode(String value) {
        return ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(DECODER.decode(value), StandardCharsets.UTF_8);
    }

    /**
     * 비밀 키가 설정되어 있지 않으면 앱이 뜰 때 무작위 키를 만든다. 로컬 개발은 이걸로 충분하지만, 서버를 다시 켜면 그 전에 받은
     * 표는 쓸 수 없게 된다. 운영에서는 환경 변수 MONGSANG_DREAM_TOKEN_SECRET에 긴 무작위 문자열을 넣는다.
     */
    private static byte[] secretBytes(String secret) {
        if (secret != null && !secret.isBlank()) {
            return secret.getBytes(StandardCharsets.UTF_8);
        }
        log.warn("mongsang.dream.token-secret is empty, using a random key until restart");
        byte[] random = new byte[RANDOM_SECRET_BYTES];
        new SecureRandom().nextBytes(random);
        return random;
    }
}
