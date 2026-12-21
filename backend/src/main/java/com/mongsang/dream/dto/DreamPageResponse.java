package com.mongsang.dream.dto;

import com.mongsang.dream.domain.DreamSlice;
import java.util.List;

/**
 * 내 꿈 보관함 한 페이지.
 *
 * @param dreams 최신순 꿈 목록
 * @param page 이번 페이지 번호 (0부터)
 * @param size 한 페이지 크기
 * @param hasNext 다음 페이지가 있으면 true ("더 보기" 버튼)
 */
public record DreamPageResponse(List<DreamResponse> dreams, int page, int size, boolean hasNext) {

    public static DreamPageResponse of(DreamSlice slice, int page, int size) {
        return new DreamPageResponse(
                slice.dreams().stream().map(DreamResponse::from).toList(), page, size, slice.hasNext());
    }
}
