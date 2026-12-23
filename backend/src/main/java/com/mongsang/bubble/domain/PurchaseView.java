package com.mongsang.bubble.domain;

import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;

/**
 * 데려온 꿈 하나를 화면에 보여 주기 위해 purchase와 bubble을 합친 읽기 전용 값.
 *
 * @param reviewed 고마운 마음을 보냈으면 true
 * @param fromAuction 특별관에서 낙찰받은 꿈이면 true
 * @param sellerId 맡긴 분. 탈퇴했으면 null (고마운 마음 보상을 건너뛴다)
 */
public record PurchaseView(
        long id,
        long bubbleId,
        long dreamId,
        DreamTag tag,
        String mood,
        String messageToBuyer,
        String buyerNote,
        PurchaseStatus status,
        LocalDateTime purchasedAt,
        LocalDateTime openedAt,
        LocalDateTime effectUntil,
        boolean reviewed,
        Long sellerId,
        boolean fromAuction) {

    public boolean isOpened() {
        return openedAt != null;
    }

    /** 이 꿈의 24시간이 끝나는 시각. 적용한 적이 없거나 이미 별이 되었으면 null */
    public LocalDateTime runningUntil() {
        return status == PurchaseStatus.STAR ? null : effectUntil;
    }

    @Override
    public String toString() {
        return "PurchaseView[id=" + id + ", status=" + status + "]";
    }
}
