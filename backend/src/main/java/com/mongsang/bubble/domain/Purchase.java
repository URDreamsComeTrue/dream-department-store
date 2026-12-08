package com.mongsang.bubble.domain;

import java.time.LocalDateTime;

/** purchase 테이블 한 행. 구매가 확정될 때 생성한다. */
public class Purchase {

    private Long id;
    private final long bubbleId;
    private final long buyerId;
    private final long sellerId;
    private final int paidAmount;
    private LocalDateTime purchasedAt;

    public Purchase(long bubbleId, long buyerId, long sellerId, int paidAmount) {
        this.bubbleId = bubbleId;
        this.buyerId = buyerId;
        this.sellerId = sellerId;
        this.paidAmount = paidAmount;
    }

    public Long getId() {
        return id;
    }

    /** MyBatis가 INSERT 후 생성된 기본 키를 채운다. */
    public void setId(Long id) {
        this.id = id;
    }

    public long getBubbleId() {
        return bubbleId;
    }

    public long getBuyerId() {
        return buyerId;
    }

    public long getSellerId() {
        return sellerId;
    }

    public int getPaidAmount() {
        return paidAmount;
    }

    public LocalDateTime getPurchasedAt() {
        return purchasedAt;
    }
}
