package com.mongsang.auction.dto;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.AuctionStatus;
import com.mongsang.common.policy.AuctionPolicy;
import com.mongsang.common.time.SeoulTime;
import java.time.OffsetDateTime;

/**
 * 특별관 카드 하나. 꿈 이야기와 풀이, 다른 회원이 누구인지는 일부러 담지 않는다. (봉인 규칙)
 *
 * @param grade 별 등급 1~5
 * @param currentPrice 현재가. 입찰이 없으면 시작가
 * @param minimumNextBid 다음 입찰의 최소 총 입찰가
 * @param mine 내가 올린 경매면 true
 * @param leading 내가 최고 입찰자면 true. 낙찰된 경매면 내가 낙찰받았다는 뜻
 */
public record AuctionResponse(
        long id,
        String tag,
        String mood,
        int score,
        int grade,
        int startPrice,
        int currentPrice,
        int minimumNextBid,
        int bidCount,
        AuctionStatus status,
        boolean mine,
        boolean leading,
        OffsetDateTime endsAt,
        OffsetDateTime createdAt) {

    /** @param memberId 보는 사람. 비회원이면 null */
    public static AuctionResponse of(Auction auction, Long memberId) {
        return new AuctionResponse(
                auction.getId(),
                auction.getTag().getLabel(),
                auction.getMood(),
                auction.getScore(),
                AuctionPolicy.gradeOf(auction.getScore()),
                auction.getStartPrice(),
                auction.currentPrice(),
                auction.minimumNextBid(),
                auction.getBidCount(),
                auction.getStatus(),
                memberId != null && auction.isSoldBy(memberId),
                memberId != null && auction.isLedBy(memberId),
                SeoulTime.toOffset(auction.getEndsAt()),
                SeoulTime.toOffset(auction.getCreatedAt()));
    }
}
