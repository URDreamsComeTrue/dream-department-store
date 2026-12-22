package com.mongsang.bubble.domain;

import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;

/** 낙찰된 경매를 "데려온 꿈"으로 만들 때 필요한 값 */
public record AuctionWin(
        long auctionId,
        long dreamId,
        long sellerId,
        long buyerId,
        DreamTag tag,
        String mood,
        int price,
        LocalDateTime wonAt) {}
