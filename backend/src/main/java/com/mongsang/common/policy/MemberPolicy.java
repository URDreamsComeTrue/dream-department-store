package com.mongsang.common.policy;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 회원과 캐릭터 꾸미기 규칙. 기획이 바뀌면 여기만 고친다.
 *
 * <p>꾸미기 값 목록은 프론트 frontend/src/constants/avatar.js, guideNpcs.js와 같은 값이다. 바꿀 때 둘 다 고친다.
 */
public final class MemberPolicy {

    public static final int NICKNAME_MIN_LENGTH = 2;
    public static final int NICKNAME_MAX_LENGTH = 16;

    /** 아이디: 영문 소문자, 숫자, 밑줄 4~16자 (입력은 소문자로 바꿔서 검사한다) */
    public static final Pattern LOGIN_ID_PATTERN = Pattern.compile("^[a-z0-9_]{4,16}$");

    /** 비밀번호 최소 길이 */
    public static final int PASSWORD_MIN_LENGTH = 8;

    /** 비밀번호 최대 길이. BCrypt는 72바이트까지만 쓰므로 그보다 긴 입력은 받지 않는다 (한글 1자 = 3바이트) */
    public static final int PASSWORD_MAX_BYTES = 72;

    /** 이메일 최대 길이 (member.email 컬럼 크기) */
    public static final int EMAIL_MAX_LENGTH = 254;

    /** 인증번호가 유효한 시간. 프론트 constants/policy.js VERIFICATION_CODE_MINUTES와 같다 */
    public static final Duration VERIFICATION_CODE_TTL = Duration.ofMinutes(10);

    /** 인증번호를 맞힌 뒤 받은 표(verificationToken)로 가입, 아이디 찾기를 끝내야 하는 시간 */
    public static final Duration VERIFICATION_TOKEN_TTL = Duration.ofMinutes(30);

    /** 인증번호를 틀릴 수 있는 횟수. 넘으면 다시 받아야 한다 (6자리 번호 무작위 대입 방지) */
    public static final int VERIFICATION_MAX_ATTEMPTS = 5;

    /** 같은 이메일로 인증번호를 다시 보내려면 기다려야 하는 시간 (메일 폭탄 방지) */
    public static final Duration VERIFICATION_RESEND_COOLDOWN = Duration.ofSeconds(60);

    /** 꾸미기 항목마다 고를 수 있는 값. 첫 번째 값이 아니라 {@link #DEFAULT_PROFILE}이 기본값이다 */
    public static final Map<String, List<String>> PROFILE_CHOICES = Map.of(
            "avatar", List.of("girl", "boy", "sleepy"),
            "hair", List.of("long", "bob", "short"),
            "hairColor", List.of("brown", "gold", "purple"),
            "skinTone", List.of("peach", "warm", "deep"),
            "eyeColor", List.of("night", "amber", "violet"),
            "outfit", List.of("pink", "blue", "purple"),
            "outfitDetail", List.of("gold", "silver", "none"),
            "accessory", List.of("none", "bow", "crown", "flower", "hat"),
            "guideNpc", List.of("luna", "cat", "rabbit", "owl"));

    /** 아직 꾸미지 않은 회원의 기본 모습 */
    public static final Map<String, String> DEFAULT_PROFILE = Map.of(
            "avatar", "girl",
            "hair", "long",
            "hairColor", "brown",
            "skinTone", "peach",
            "eyeColor", "night",
            "outfit", "pink",
            "outfitDetail", "gold",
            "accessory", "bow",
            "guideNpc", "luna");

    /** key 항목에서 value를 고를 수 있으면 true */
    public static boolean isAllowed(String key, String value) {
        List<String> choices = PROFILE_CHOICES.get(key);
        return choices != null && choices.contains(value);
    }

    private MemberPolicy() {}
}
