package com.mongsang.dream.dto;

import com.mongsang.bubble.domain.BubbleStatus;
import com.mongsang.bubble.domain.SellerNews;
import com.mongsang.common.policy.BubblePolicy;
import com.mongsang.common.time.SeoulTime;
import java.time.OffsetDateTime;

/** 보관함 카드에 붙는 지금 방울 요약 (진열 중이거나 데려간 방울) */
public record DreamBubbleResponse(
        long id, BubbleStatus status, String wish, String messageToBuyer, OffsetDateTime createdAt) {

    static DreamBubbleResponse from(SellerNews news) {
        return new DreamBubbleResponse(
                news.bubbleId(),
                news.bubbleStatus(),
                BubblePolicy.wishOf(news.tag()),
                news.messageToBuyer(),
                SeoulTime.toOffset(news.listedAt()));
    }
}
