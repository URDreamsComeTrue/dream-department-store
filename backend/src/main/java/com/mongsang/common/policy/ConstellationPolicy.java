package com.mongsang.common.policy;

import com.mongsang.dream.domain.DreamTag;
import java.util.EnumMap;
import java.util.Map;

/**
 * 기운별 별자리 이름과 완성에 필요한 별 수. 기획이 바뀌면 여기만 고친다.
 *
 * <p>프론트 frontend/src/constants/constellations.js의 별자리 모양(점 개수)과 같은 값이다. 바꿀 때 둘 다 고친다.
 */
public final class ConstellationPolicy {

    private static final Map<DreamTag, String> NAMES = new EnumMap<>(Map.of(
            DreamTag.SUCCESS, "왕관자리",
            DreamTag.NEW_START, "날개자리",
            DreamTag.RELATIONSHIP, "하트자리",
            DreamTag.WEALTH, "복주머니자리",
            DreamTag.HEALTH, "새싹자리",
            DreamTag.CONCEPTION, "초승달자리"));

    private static final Map<DreamTag, Integer> STARS_NEEDED = new EnumMap<>(Map.of(
            DreamTag.SUCCESS, 7,
            DreamTag.NEW_START, 7,
            DreamTag.RELATIONSHIP, 8,
            DreamTag.WEALTH, 8,
            DreamTag.HEALTH, 8,
            DreamTag.CONCEPTION, 8));

    public static String nameOf(DreamTag tag) {
        return NAMES.get(tag);
    }

    /** 별자리를 완성하는 데 필요한 별 수 */
    public static int starsNeeded(DreamTag tag) {
        return STARS_NEEDED.get(tag);
    }

    private ConstellationPolicy() {}
}
