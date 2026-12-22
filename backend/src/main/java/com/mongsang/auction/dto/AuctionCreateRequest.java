package com.mongsang.auction.dto;

import com.mongsang.common.policy.DreamPolicy;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

/** 경매 올리기. 보관한 꿈이면 dreamId, 오늘의 꿈에서 바로 올리면 content와 분류 때 받은 classificationToken을 보낸다 */
public record AuctionCreateRequest(
        Long dreamId,
        @Size(max = DreamPolicy.CONTENT_MAX_LENGTH) String content,
        String classificationToken) {

    /** dreamId 하나만 오거나, content와 classificationToken이 함께 와야 한다 */
    @AssertTrue
    public boolean isSourceValid() {
        boolean fromKept = dreamId != null;
        boolean fromToday = content != null && !content.isBlank() && classificationToken != null;
        return fromKept != fromToday;
    }

    @Override
    public String toString() {
        return "AuctionCreateRequest[dreamId=" + dreamId + "]";
    }
}
