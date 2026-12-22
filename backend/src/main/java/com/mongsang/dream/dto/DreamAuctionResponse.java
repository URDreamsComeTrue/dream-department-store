package com.mongsang.dream.dto;

import com.mongsang.auction.domain.Auction;
import com.mongsang.common.time.SeoulTime;
import java.time.OffsetDateTime;

/**
 * 보관함 카드에 붙는 진행 중 경매 요약.
 *
 * @param currentPrice 현재가. 입찰이 없으면 시작가
 * @param bidCount 0일 때만 경매를 내릴 수 있다
 */
public record DreamAuctionResponse(long id, int currentPrice, int bidCount, OffsetDateTime endsAt) {

    static DreamAuctionResponse from(Auction auction) {
        return new DreamAuctionResponse(
                auction.getId(),
                auction.currentPrice(),
                auction.getBidCount(),
                SeoulTime.toOffset(auction.getEndsAt()));
    }
}
