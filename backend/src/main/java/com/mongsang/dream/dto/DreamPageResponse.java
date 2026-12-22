package com.mongsang.dream.dto;

import com.mongsang.auction.domain.Auction;
import com.mongsang.bubble.domain.SellerNews;
import com.mongsang.dream.domain.DreamListFilter;
import com.mongsang.dream.domain.DreamSlice;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 내 꿈 보관함 한 페이지.
 *
 * @param dreams 최신순 꿈 목록
 * @param page 이번 페이지 번호 (0부터)
 * @param size 한 페이지 크기
 * @param hasNext 다음 페이지가 있으면 true ("더 보기" 버튼)
 * @param counts 필터 칩마다의 꿈 개수 { ALL, KEPT, LISTED, AUCTION, GIVEN }
 */
public record DreamPageResponse(
        List<DreamResponse> dreams, int page, int size, boolean hasNext, Map<String, Integer> counts) {

    /**
     * @param newsByDream 꿈 id -> 방울과 판매자 소식
     * @param auctionByDream 꿈 id -> 진행 중인 경매
     * @param newsSeenAt 판매자 소식을 마지막으로 읽은 시각. 읽은 적 없으면 null
     */
    public static DreamPageResponse of(
            DreamSlice slice,
            int page,
            int size,
            Map<Long, SellerNews> newsByDream,
            Map<Long, Auction> auctionByDream,
            LocalDateTime newsSeenAt,
            Map<DreamListFilter, Integer> counts) {
        List<DreamResponse> dreams = slice.dreams().stream()
                .map(dream -> DreamResponse.of(
                        dream, newsByDream.get(dream.getId()), auctionByDream.get(dream.getId()), newsSeenAt))
                .toList();
        Map<String, Integer> countByName = new LinkedHashMap<>();
        for (DreamListFilter filter : DreamListFilter.values()) {
            countByName.put(filter.name(), counts.getOrDefault(filter, 0));
        }
        return new DreamPageResponse(dreams, page, size, slice.hasNext(), countByName);
    }
}
