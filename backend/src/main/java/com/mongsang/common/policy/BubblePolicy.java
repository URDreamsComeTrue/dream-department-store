package com.mongsang.common.policy;

import com.mongsang.dream.domain.DreamTag;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

/**
 * 꿈 방울 진열장 규칙. 기획이 바뀌면 여기만 고친다. (꿈값은 {@link StarlightPolicy#BUBBLE_PRICE})
 *
 * <p>소원 문구는 프론트 frontend/src/constants/bubbleTags.js의 BUBBLE_TAG_WISHES와 같은 값이다. 바꿀 때 둘 다 고친다.
 */
public final class BubblePolicy {

    /** 맡길 때 데려갈 분에게 남기는 말 최대 글자 수 */
    public static final int MESSAGE_TO_BUYER_MAX_LENGTH = 80;

    /** 데려올 때 남기는 "앞둔 날" 사연 최대 글자 수 */
    public static final int BUYER_NOTE_MAX_LENGTH = 60;

    /** 데려온 꿈을 적용했을 때 기운이 머무는 시간. 지나면 조회할 때 별이 된다 */
    public static final Duration EFFECT_DURATION = Duration.ofHours(24);

    /** 고마운 마음의 감사 한마디 최대 길이 */
    public static final int REVIEW_MESSAGE_MAX_LENGTH = 80;

    /** 진열장 한 페이지 기본 개수 */
    public static final int PAGE_DEFAULT_SIZE = 20;

    /** 진열장 한 페이지 최대 개수 */
    public static final int PAGE_MAX_SIZE = 100;

    private static final Map<DreamTag, String> WISHES = new EnumMap<>(Map.of(
            DreamTag.SUCCESS, "오래 준비한 날을 앞둔 당신에게",
            DreamTag.NEW_START, "새로운 길 앞에 선 당신에게",
            DreamTag.RELATIONSHIP, "반가운 소식을 기다리는 당신에게",
            DreamTag.WEALTH, "애쓴 만큼 거두고 싶은 당신에게",
            DreamTag.HEALTH, "숨 고를 틈이 필요한 당신에게",
            DreamTag.CONCEPTION, "새 생명을 기다리는 당신에게"));

    /** 진열장에 보이는 기운별 소원 문구 */
    public static String wishOf(DreamTag tag) {
        return tag == null ? "" : WISHES.getOrDefault(tag, "");
    }

    private BubblePolicy() {}
}
