package com.mongsang.bubble.domain;

import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;

/**
 * 데려온 꿈 하나를 화면에 보여 주기 위해 purchase와 bubble을 합친 읽기 전용 값.
 *
 * @param reviewed 고마운 마음을 보냈으면 true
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
        boolean reviewed) {

    public boolean isOpened() {
        return openedAt != null;
    }

    @Override
    public String toString() {
        return "PurchaseView[id=" + id + ", status=" + status + "]";
    }
}
