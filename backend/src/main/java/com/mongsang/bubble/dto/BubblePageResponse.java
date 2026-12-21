package com.mongsang.bubble.dto;

import com.mongsang.bubble.domain.BubbleSlice;
import java.util.List;

/** 진열장 한 페이지 */
public record BubblePageResponse(List<BubbleResponse> bubbles, int page, int size, boolean hasNext) {

    public static BubblePageResponse of(BubbleSlice slice, Long memberId, int page, int size) {
        return new BubblePageResponse(
                slice.bubbles().stream()
                        .map(bubble -> BubbleResponse.of(bubble, memberId))
                        .toList(),
                page,
                size,
                slice.hasNext());
    }
}
