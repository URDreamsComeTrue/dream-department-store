package com.mongsang.dream.domain;

import java.util.List;

/**
 * 보관함 한 페이지.
 *
 * <p>전체 개수(COUNT)를 따로 세지 않고, 한 개 더 읽어서 다음 페이지가 있는지만 알려 준다. 화면이 "더 보기" 방식이라 전체 개수가
 * 필요 없고, 쿼리도 한 번이면 된다.
 *
 * @param dreams 이번 페이지의 꿈 (최신순)
 * @param hasNext 다음 페이지가 있는지
 */
public record DreamSlice(List<Dream> dreams, boolean hasNext) {

    public DreamSlice {
        dreams = List.copyOf(dreams);
    }
}
