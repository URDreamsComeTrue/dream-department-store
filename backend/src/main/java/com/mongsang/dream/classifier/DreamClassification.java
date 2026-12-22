package com.mongsang.dream.classifier;

import com.mongsang.common.policy.AuctionPolicy;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;

/**
 * AI가 돌려준 분류 결과.
 *
 * <p>생성자에서 규칙을 검사하므로, 이 객체가 만들어졌다면 값은 항상 올바르다. 흉몽(BAD)이면 태그와 분위기가 없고, 길몽과
 * 잔잔한 꿈은 태그와 분위기가 반드시 있다.
 *
 * @param fortune 길흉 분류
 * @param tag 기운 태그. 흉몽이면 null
 * @param mood 분위기 한 단어. 흉몽이면 null
 * @param reading 짧은 풀이
 * @param model 분류에 쓴 AI 모델 이름 (나중에 꿈을 보관할 때 함께 남긴다)
 * @param score 길몽 점수 0~100. 특별관 경매의 별 등급이 된다. 길몽이 아니면 null
 */
public record DreamClassification(
        Fortune fortune, DreamTag tag, String mood, String reading, String model, Integer score) {

    public static final int MOOD_MAX_LENGTH = 20;
    public static final int READING_MAX_LENGTH = 400;

    public DreamClassification {
        if (fortune == null) {
            throw new IllegalArgumentException("fortune is required");
        }
        if (reading == null || reading.isBlank() || reading.length() > READING_MAX_LENGTH) {
            throw new IllegalArgumentException("reading is blank or too long");
        }
        if (fortune == Fortune.BAD) {
            tag = null;
            mood = null;
        } else {
            if (tag == null) {
                throw new IllegalArgumentException("tag is required unless BAD");
            }
            if (mood == null || mood.isBlank() || mood.length() > MOOD_MAX_LENGTH) {
                throw new IllegalArgumentException("mood is blank or too long");
            }
            mood = mood.strip();
        }
        if (fortune == Fortune.GOOD) {
            if (score == null || score < AuctionPolicy.SCORE_MIN || score > AuctionPolicy.SCORE_MAX) {
                throw new IllegalArgumentException("score is missing or out of range");
            }
        } else {
            score = null;
        }
        reading = reading.strip();
    }
}
