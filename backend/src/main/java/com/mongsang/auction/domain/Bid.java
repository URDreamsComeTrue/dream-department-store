package com.mongsang.auction.domain;

import java.time.LocalDateTime;

/** bid 테이블 한 행. 입찰 기록은 고치거나 지우지 않는다 */
public record Bid(long auctionId, long bidderId, int amount, LocalDateTime createdAt) {}
