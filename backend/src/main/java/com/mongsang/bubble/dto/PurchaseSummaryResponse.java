package com.mongsang.bubble.dto;

import com.mongsang.bubble.domain.PurchaseStatus;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.common.policy.BubblePolicy;
import com.mongsang.common.time.SeoulTime;
import java.time.OffsetDateTime;

/**
 * 데려온 꿈 카드 하나. 꿈 이야기는 담지 않는다(상세에서만).
 *
 * @param status KEPT 데려옴, APPLIED 효과 중, STAR 별이 됨
 * @param opened 봉인을 열었으면 true
 * @param effectUntil 24시간이 끝나는 시각. 한 번이라도 적용했고 아직 별이 아닐 때만 (적용이 풀린 꿈에도 있음)
 * @param reviewed 고마운 마음을 보냈으면 true
 * @param fromAuction 특별관에서 낙찰받은 꿈이면 true
 */
public record PurchaseSummaryResponse(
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
        OffsetDateTime createdAt) {

    public static PurchaseSummaryResponse from(PurchaseView view) {
        return new PurchaseSummaryResponse(
                view.id(),
                view.bubbleId(),
                view.tag().getLabel(),
                view.mood(),
                BubblePolicy.wishOf(view.tag()),
                view.status(),
                view.isOpened(),
                SeoulTime.toOffset(view.runningUntil()),
                view.reviewed(),
                view.fromAuction(),
                SeoulTime.toOffset(view.purchasedAt()));
    }
}
