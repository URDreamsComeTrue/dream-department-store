package com.mongsang.dream.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.mongsang.auction.domain.Auction;
import com.mongsang.bubble.domain.SellerNews;
import com.mongsang.common.time.SeoulTime;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamStatus;
import com.mongsang.dream.domain.Fortune;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/**
 * 보관함의 꿈 한 개.
 *
 * @param content 꿈 이야기. 누가 데려간 꿈(GIVEN)이면 null (앞부분도 보내지 않는다)
 * @param tag 기운의 한국어 이름 (예: "합격 응원")
 * @param reading 풀이. 꿈 내용이 드러날 수 있어서 누가 데려간 꿈이면 null
 * @param status KEPT 보관 중, SEALED 진열 중, AUCTIONED 경매 중, GIVEN 데려감
 * @param bubble 지금 방울 요약. 진열한 적 없거나 진열을 취소했으면 null
 * @param auction 진행 중인 경매 요약. 경매 중이 아니면 null
 * @param news 판매자 소식. 아직 아무도 데려가지 않았으면 null
 * @param isNew 마지막으로 소식을 읽은 뒤 데려가졌거나 고마운 마음을 받았으면 true (카드의 NEW)
 */
public record DreamResponse(
        Long id,
        String content,
        Fortune fortune,
        String tag,
        String mood,
        String reading,
        DreamStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        DreamBubbleResponse bubble,
        DreamAuctionResponse auction,
        SellerNewsResponse news,
        @JsonProperty("isNew") boolean isNew) {

    /** 방울 정보 없이 (방금 보관한 꿈) */
    public static DreamResponse from(Dream dream) {
        return of(dream, null, null, null);
    }

    /**
     * @param news 이 꿈의 방울과 소식. 없으면 null
     * @param auction 이 꿈의 진행 중 경매. 없으면 null
     * @param newsSeenAt 판매자 소식을 마지막으로 읽은 시각. 읽은 적 없으면 null
     */
    public static DreamResponse of(Dream dream, SellerNews news, Auction auction, LocalDateTime newsSeenAt) {
        boolean storyVisible = dream.isStoryVisibleToSeller();
        return new DreamResponse(
                dream.getId(),
                storyVisible ? dream.getContent() : null,
                dream.getFortune(),
                dream.getTag() == null ? null : dream.getTag().getLabel(),
                dream.getMood(),
                storyVisible ? dream.getReading() : null,
                dream.getStatus(),
                SeoulTime.toOffset(dream.getCreatedAt()),
                SeoulTime.toOffset(dream.getUpdatedAt()),
                news == null ? null : DreamBubbleResponse.from(news),
                auction == null ? null : DreamAuctionResponse.from(auction),
                news == null ? null : news.taken().map(SellerNewsResponse::from).orElse(null),
                news != null && news.isNewSince(newsSeenAt));
    }
}
