package com.mongsang.bubble.dto;

import com.mongsang.common.policy.BubblePolicy;
import com.mongsang.common.policy.DreamPolicy;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 꿈 맡기기. 보관한 꿈이면 dreamId, 오늘의 꿈에서 바로 맡기면 content와 분류 때 받은 classificationToken을 보낸다.
 *
 * @param tag 진열장에 보일 기운의 한국어 이름 (예: "합격 응원")
 * @param messageToBuyer 데려갈 분에게 남기는 말 (선택, 80자)
 */
public record BubbleCreateRequest(
        Long dreamId,
        @Size(max = DreamPolicy.CONTENT_MAX_LENGTH) String content,
        String classificationToken,
        @NotBlank String tag,

        @Size(max = BubblePolicy.MESSAGE_TO_BUYER_MAX_LENGTH)
        String messageToBuyer) {

    /** dreamId 하나만 오거나, content와 classificationToken이 함께 와야 한다 */
    @AssertTrue
    public boolean isSourceValid() {
        boolean fromKept = dreamId != null;
        boolean fromToday = content != null && !content.isBlank() && classificationToken != null;
        return fromKept != fromToday;
    }

    @Override
    public String toString() {
        return "BubbleCreateRequest[dreamId=" + dreamId + ", tag=" + tag + "]";
    }
}
