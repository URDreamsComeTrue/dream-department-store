package com.mongsang.auction.dto;

import com.mongsang.auction.domain.BidResult;

/**
 * 입찰 결과.
 *
 * @param balance 입찰금을 맡긴 뒤 내 별빛 잔액 (헤더 갱신용)
 */
public record BidResponse(AuctionResponse auction, int balance) {

    public static BidResponse of(BidResult result, long memberId) {
        return new BidResponse(AuctionResponse.of(result.auction(), memberId), result.balance());
    }
}
