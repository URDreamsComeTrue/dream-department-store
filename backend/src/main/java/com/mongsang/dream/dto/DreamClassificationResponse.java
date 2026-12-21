package com.mongsang.dream.dto;

import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Fortune;

/**
 * 오늘의 꿈 분류 응답.
 *
 * @param fortune GOOD, CALM, BAD
 * @param tag 기운 태그의 한국어 이름 (예: "합격 응원"). 흉몽이면 null
 * @param mood 분위기. 흉몽이면 null
 * @param reading 풀이
 * @param keptDreamId 같은 내용을 이미 보관했으면 그 꿈 ID. 꿈 보관 기능을 만들 때 채운다 (지금은 항상 null)
 */
public record DreamClassificationResponse(Fortune fortune, String tag, String mood, String reading, Long keptDreamId) {

    public static DreamClassificationResponse from(DreamClassification classification) {
        String tagLabel =
                classification.tag() == null ? null : classification.tag().getLabel();
        return new DreamClassificationResponse(
                classification.fortune(), tagLabel, classification.mood(), classification.reading(), null);
    }
}
