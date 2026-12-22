package com.mongsang.auction.dto;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.AuctionBoard;
import java.util.List;

/** 특별관 화면: 진행 중인 경매(마감이 가까운 순)와 최근 마감된 경매 */
public record AuctionBoardResponse(List<AuctionResponse> open, List<AuctionResponse> ended) {

    public static AuctionBoardResponse of(AuctionBoard board, Long memberId) {
        return new AuctionBoardResponse(toResponses(board.open(), memberId), toResponses(board.ended(), memberId));
    }

    private static List<AuctionResponse> toResponses(List<Auction> auctions, Long memberId) {
        return auctions.stream()
                .map(auction -> AuctionResponse.of(auction, memberId))
                .toList();
    }
}
