package com.mongsang.dream.dto;

import com.mongsang.common.policy.AuctionPolicy;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Fortune;

/**
 * 오늘의 꿈 분류 응답.
 *
 * @param fortune GOOD, CALM, BAD
 * @param tag 기운 태그의 한국어 이름 (예: "합격 응원"). 흉몽이면 null
 * @param mood 분위기. 흉몽이면 null
 * @param reading 풀이
 * @param score 길몽 점수 0~100. 길몽이 아니면 null
 * @param grade 특별관 별 등급 1~5. 길몽이 아니면 null
 * @param keptDreamId 로그인 회원이 같은 내용을 이미 보관했으면 그 꿈 ID. 아니면 null
 * @param classificationToken 보관할 때 그대로 돌려보내는 표(서버 서명이 붙은 분류 결과). 흉몽이면 null
 * @param remainingToday 오늘 더 분류할 수 있는 횟수. 0이면 화면을 "오늘의 꿈 접수 완료"로 잠근다
 */
public record DreamClassificationResponse(
        Fortune fortune,
        String tag,
        String mood,
        String reading,
        Integer score,
        Integer grade,
        Long keptDreamId,
        String classificationToken,
        int remainingToday) {

    public static DreamClassificationResponse of(
            DreamClassification classification, Long keptDreamId, String classificationToken, int remainingToday) {
        String tagLabel =
                classification.tag() == null ? null : classification.tag().getLabel();
        return new DreamClassificationResponse(
                classification.fortune(),
                tagLabel,
                classification.mood(),
                classification.reading(),
                classification.score(),
                classification.score() == null ? null : AuctionPolicy.gradeOf(classification.score()),
                keptDreamId,
                classificationToken,
                remainingToday);
    }
}
