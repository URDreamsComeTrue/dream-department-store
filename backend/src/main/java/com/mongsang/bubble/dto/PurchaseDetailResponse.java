package com.mongsang.bubble.dto;

import com.mongsang.bubble.domain.PurchaseDetail;
import com.mongsang.bubble.domain.PurchaseStatus;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.common.policy.BubblePolicy;
import com.mongsang.common.time.SeoulTime;
import java.time.OffsetDateTime;

/**
 * 데려온 꿈의 봉인 속 이야기. 구매자에게만 준다.
 *
 * @param fromAuction 특별관에서 낙찰받은 꿈이면 true
 * @param content 꿈 이야기
 * @param reading AI 풀이
 * @param messageToBuyer 맡긴 분이 남긴 말
 * @param buyerNote 내가 남긴 앞둔 날 사연
 */
public record PurchaseDetailResponse(
        long id,
        long bubbleId,
        String tag,
        String mood,
        String wish,
        PurchaseStatus status,
        boolean opened,
        OffsetDateTime effectUntil,
        boolean reviewed,
        boolean fromAuction,
        OffsetDateTime createdAt,
        String content,
        String reading,
        String messageToBuyer,
        String buyerNote) {

    public static PurchaseDetailResponse from(PurchaseDetail detail) {
        PurchaseView view = detail.view();
        return new PurchaseDetailResponse(
                view.id(),
                view.bubbleId(),
                view.tag().getLabel(),
                view.mood(),
                BubblePolicy.wishOf(view.tag()),
                view.status(),
                view.isOpened(),
                view.status() == PurchaseStatus.APPLIED ? SeoulTime.toOffset(view.effectUntil()) : null,
                view.reviewed(),
                view.fromAuction(),
                SeoulTime.toOffset(view.purchasedAt()),
                detail.content(),
                detail.reading(),
                view.messageToBuyer(),
                view.buyerNote());
    }

    @Override
    public String toString() {
        return "PurchaseDetailResponse[id=" + id + "]";
    }
}
