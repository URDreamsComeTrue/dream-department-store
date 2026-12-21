package com.mongsang.bubble.domain;

/**
 * 데려온 꿈의 봉인 속 이야기. 구매자에게만 보여 준다.
 *
 * @param content 꿈 이야기
 * @param reading AI 풀이
 */
public record PurchaseDetail(PurchaseView view, String content, String reading) {

    @Override
    public String toString() {
        return "PurchaseDetail[" + view + "]";
    }
}
