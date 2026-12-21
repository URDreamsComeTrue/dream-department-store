package com.mongsang.bubble.dto;

import com.mongsang.bubble.domain.Bubble;
import com.mongsang.bubble.domain.BubbleStatus;
import com.mongsang.common.policy.BubblePolicy;
import com.mongsang.common.time.SeoulTime;
import java.time.OffsetDateTime;

/**
 * 진열장에 보이는 방울 하나. 꿈 이야기, 풀이, 남긴 말 필드는 일부러 두지 않는다. (봉인 규칙)
 *
 * @param wish 기운별 소원 문구
 * @param mine 내가 맡긴 방울이면 true
 * @param takenByMe 내가 데려간 방울이면 true
 */
public record BubbleResponse(
        long id,
        String tag,
        String mood,
        String wish,
        int price,
        BubbleStatus status,
        boolean mine,
        boolean takenByMe,
        OffsetDateTime createdAt) {

    /** @param memberId 보는 사람. 비회원이면 null */
    public static BubbleResponse of(Bubble bubble, Long memberId) {
        return new BubbleResponse(
                bubble.getId(),
                bubble.getTag().getLabel(),
                bubble.getMood(),
                BubblePolicy.wishOf(bubble.getTag()),
                bubble.getPrice(),
                bubble.getStatus(),
                memberId != null && bubble.isSoldBy(memberId),
                memberId != null && bubble.isTakenBy(memberId),
                SeoulTime.toOffset(bubble.getCreatedAt()));
    }
}
