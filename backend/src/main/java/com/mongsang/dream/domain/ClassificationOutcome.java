package com.mongsang.dream.domain;

import com.mongsang.dream.classifier.DreamClassification;

/**
 * 오늘의 꿈 분류 한 번의 결과.
 *
 * @param classification AI가 돌려준 분류
 * @param remainingToday 이 사람이 오늘 더 분류할 수 있는 횟수 (0이면 오늘은 끝)
 */
public record ClassificationOutcome(DreamClassification classification, int remainingToday) {}
