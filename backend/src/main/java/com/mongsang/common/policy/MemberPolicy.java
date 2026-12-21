package com.mongsang.common.policy;

import java.util.List;
import java.util.Map;

/**
 * 회원과 캐릭터 꾸미기 규칙. 기획이 바뀌면 여기만 고친다.
 *
 * <p>꾸미기 값 목록은 프론트 frontend/src/constants/avatar.js, guideNpcs.js와 같은 값이다. 바꿀 때 둘 다 고친다.
 */
public final class MemberPolicy {

    public static final int NICKNAME_MIN_LENGTH = 2;
    public static final int NICKNAME_MAX_LENGTH = 16;

    /** 꾸미기 항목마다 고를 수 있는 값. 첫 번째 값이 아니라 {@link #DEFAULT_PROFILE}이 기본값이다 */
    public static final Map<String, List<String>> PROFILE_CHOICES = Map.of(
            "avatar", List.of("girl", "boy"),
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
