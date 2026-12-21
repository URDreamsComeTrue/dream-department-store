package com.mongsang.dream.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * 꿈의 기운(태그) 6종.
 *
 * <p>API와 DB에는 화면에 보이는 한국어 이름(label)을 그대로 쓴다. (예: {@code "tag": "합격 응원"}) 서버는 이 enum으로 값이
 * 6종 안에 있는지만 검증한다.
 */
public enum DreamTag {
    SUCCESS("합격 응원"),
    NEW_START("새출발"),
    RELATIONSHIP("인연"),
    WEALTH("풍요"),
    HEALTH("건강"),
    CONCEPTION("태몽");

    private final String label;

    DreamTag(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** 한국어 이름으로 태그를 찾는다. 6종에 없는 이름이면 빈 값을 돌려준다. */
    public static Optional<DreamTag> fromLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        String trimmed = label.strip();
        return Arrays.stream(values()).filter(tag -> tag.label.equals(trimmed)).findFirst();
    }
}
