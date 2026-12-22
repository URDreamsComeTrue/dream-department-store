package com.mongsang.bubble.domain;

import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;

/**
 * 판매자 소식 SQL 한 행. bubble에 purchase, review를 LEFT JOIN 한 그대로다. 반응을 붙여 {@link SellerNews}로 만든다.
 *
 * @param takenAt 아직 아무도 데려가지 않았으면 null (purchase 쪽 값은 모두 null)
 * @param reviewId 고마운 마음을 아직 받지 않았으면 null (review 쪽 값은 모두 null)
 */
public record SellerNewsRow(
        long dreamId,
        long bubbleId,
        BubbleStatus bubbleStatus,
        DreamTag tag,
        String messageToBuyer,
        LocalDateTime listedAt,
        LocalDateTime takenAt,
        Integer price,
        String buyerNote,
        Long reviewId,
        String reviewMessage,
        LocalDateTime reviewedAt,
        boolean fromAuction) {

    @Override
    public String toString() {
        return "SellerNewsRow[dreamId=" + dreamId + ", bubbleId=" + bubbleId + "]";
    }
}
