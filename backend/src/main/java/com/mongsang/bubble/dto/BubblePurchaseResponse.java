package com.mongsang.bubble.dto;

import com.mongsang.bubble.domain.PurchaseReceipt;

/** 데려오기 결과. balance로 헤더의 별빛을 바로 갱신한다 */
public record BubblePurchaseResponse(long purchaseId, long bubbleId, int price, int balance) {

    public static BubblePurchaseResponse from(PurchaseReceipt receipt) {
        return new BubblePurchaseResponse(receipt.purchaseId(), receipt.bubbleId(), receipt.price(), receipt.balance());
    }
}
