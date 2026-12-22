package com.mongsang.auction.domain;

import java.util.List;

/**
 * 특별관 화면 한 장.
 *
 * @param open 진행 중인 경매 (마감이 가까운 순)
 * @param ended 최근에 마감된 경매 (늦게 마감된 순)
 */
public record AuctionBoard(List<Auction> open, List<Auction> ended) {

    public AuctionBoard {
        open = List.copyOf(open);
        ended = List.copyOf(ended);
    }
}
