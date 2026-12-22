package com.mongsang.bubble.domain;

import com.mongsang.dream.domain.DreamTag;

/**
 * 맡기기 요청. 보관한 꿈이면 dreamId, 오늘의 꿈에서 바로 맡기면 content와 classificationToken.
 *
 * @param tag 진열장에 보일 기운
 */
public record BubbleListing(
        Long dreamId, String content, String classificationToken, DreamTag tag, String messageToBuyer) {

    public boolean fromKeptDream() {
        return dreamId != null;
    }

    @Override
    public String toString() {
        return "BubbleListing[dreamId=" + dreamId + ", tag=" + tag + "]";
    }
}
