package com.mongsang.bubble.domain;

import java.time.LocalDateTime;

/**
 * purchase 테이블 한 행. 데려온 꿈 하나다. 봉인 열기, 효과, 별 되기가 모두 이 행에 이어진다.
 *
 * <p>상태 변경은 Mapper의 조건부 UPDATE로 한다. (같은 요청이 동시에 두 번 와도 한 번만 바뀌게)
 */
public class Purchase {

    private Long id;
    private long bubbleId;
    private Long buyerId;
    private Long sellerId;
    private int paidAmount;
    private String buyerNote;
    private PurchaseStatus status;
    private LocalDateTime purchasedAt;
    private LocalDateTime openedAt;
    private LocalDateTime effectUntil;
    private LocalDateTime starredAt;

    /** MyBatis가 조회 결과를 채울 때 쓴다. */
    protected Purchase() {}

    public static Purchase of(
            long bubbleId, long buyerId, long sellerId, int paidAmount, String buyerNote, LocalDateTime now) {
        Purchase purchase = new Purchase();
        purchase.bubbleId = bubbleId;
        purchase.buyerId = buyerId;
        purchase.sellerId = sellerId;
        purchase.paidAmount = paidAmount;
        purchase.buyerNote = buyerNote == null ? "" : buyerNote;
        purchase.status = PurchaseStatus.KEPT;
        purchase.purchasedAt = now;
        return purchase;
    }

    public boolean isOpened() {
        return openedAt != null;
    }

    public Long getId() {
        return id;
    }

    public long getBubbleId() {
        return bubbleId;
    }

    public Long getBuyerId() {
        return buyerId;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public int getPaidAmount() {
        return paidAmount;
    }

    public String getBuyerNote() {
        return buyerNote;
    }

    public PurchaseStatus getStatus() {
        return status;
    }

    public LocalDateTime getPurchasedAt() {
        return purchasedAt;
    }

    public LocalDateTime getOpenedAt() {
        return openedAt;
    }

    public LocalDateTime getEffectUntil() {
        return effectUntil;
    }

    public LocalDateTime getStarredAt() {
        return starredAt;
    }

    @Override
    public String toString() {
        return "Purchase[id=" + id + ", bubbleId=" + bubbleId + ", status=" + status + "]";
    }
}
