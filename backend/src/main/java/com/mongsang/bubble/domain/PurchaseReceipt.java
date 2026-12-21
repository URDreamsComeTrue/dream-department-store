package com.mongsang.bubble.domain;

/**
 * 데려오기 결과.
 *
 * @param balance 꿈값을 낸 뒤 내 잔액
 */
public record PurchaseReceipt(long purchaseId, long bubbleId, int price, int balance) {}
