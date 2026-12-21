package com.mongsang.dream.dto;

import com.mongsang.bubble.domain.ReviewReaction;
import com.mongsang.bubble.domain.SellerNews;
import com.mongsang.common.time.SeoulTime;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 판매자 소식: 데려간 시각, 꿈값, 데려간 분의 사연, 받은 고마운 마음.
 *
 * @param review 아직 받지 않았으면 null
 */
public record SellerNewsResponse(OffsetDateTime takenAt, int price, String buyerNote, Review review) {

    static SellerNewsResponse from(SellerNews.Taken taken) {
        return new SellerNewsResponse(
                SeoulTime.toOffset(taken.takenAt()),
                taken.price(),
                taken.buyerNote(),
                taken.thanks().map(Review::from).orElse(null));
    }

    /** 받은 고마운 마음 */
    public record Review(List<ReviewReaction> reactions, String message, OffsetDateTime createdAt) {

        static Review from(SellerNews.Thanks thanks) {
            return new Review(thanks.reactions(), thanks.message(), SeoulTime.toOffset(thanks.createdAt()));
        }
    }
}
