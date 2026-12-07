package com.mongsang.bubble.domain;

import java.time.LocalDateTime;

/** bubble 테이블 한 행. MyBatis가 필드에 값을 채운다. */
public class Bubble {

    private Long id;
    private Long dreamId;
    private Long sellerId;
    private Long buyerId;
    private String tag;
    private String color;
    private int price;
    private String messageToBuyer;
    private BubbleStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime soldAt;

    protected Bubble() {}

    public boolean isOnSale() {
        return status == BubbleStatus.ON_SALE;
    }

    public boolean isSoldBy(long memberId) {
        return sellerId != null && sellerId == memberId;
    }

    public Long getId() {
        return id;
    }

    public Long getDreamId() {
        return dreamId;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public Long getBuyerId() {
        return buyerId;
    }

    public String getTag() {
        return tag;
    }

    public String getColor() {
        return color;
    }

    public int getPrice() {
        return price;
    }

    public String getMessageToBuyer() {
        return messageToBuyer;
    }

    public BubbleStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getSoldAt() {
        return soldAt;
    }
}
