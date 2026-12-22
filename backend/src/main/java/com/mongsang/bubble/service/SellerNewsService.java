package com.mongsang.bubble.service;

import com.mongsang.bubble.domain.ReviewReaction;
import com.mongsang.bubble.domain.ReviewReactionRow;
import com.mongsang.bubble.domain.SellerNews;
import com.mongsang.bubble.domain.SellerNewsRow;
import com.mongsang.bubble.mapper.ReviewMapper;
import com.mongsang.bubble.mapper.SellerNewsMapper;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * 판매자 소식 (F12 보관함 카드, 헤더 MY 옆 점). 내가 맡긴 방울을 누가 데려갔는지, 고마운 마음을 받았는지 알려 준다.
 *
 * <p>읽기만 하므로 트랜잭션을 걸지 않는다. "읽은 시각"은 회원 프로필(member_profile.seller_news_seen_at)에 있어서 부르는 쪽이
 * 넘겨준다.
 */
@Service
public class SellerNewsService {

    private final SellerNewsMapper sellerNewsMapper;
    private final ReviewMapper reviewMapper;

    public SellerNewsService(SellerNewsMapper sellerNewsMapper, ReviewMapper reviewMapper) {
        this.sellerNewsMapper = sellerNewsMapper;
        this.reviewMapper = reviewMapper;
    }

    /**
     * 보관함 한 페이지의 꿈들에 붙일 방울 요약과 소식. SQL은 꿈 수와 상관없이 많아야 두 번이다.
     *
     * @return 꿈 id -> 소식. 진열한 적 없거나 진열을 취소한 꿈은 없다
     */
    public Map<Long, SellerNews> findByDreamIds(long sellerId, Collection<Long> dreamIds) {
        if (dreamIds.isEmpty()) {
            return Map.of();
        }
        List<SellerNewsRow> rows = sellerNewsMapper.findByDreamIds(sellerId, dreamIds);
        List<Long> reviewIds = rows.stream()
                .map(SellerNewsRow::reviewId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, List<ReviewReaction>> reactions = reviewIds.isEmpty()
                ? Map.of()
                : reviewMapper.findReactionsByReviewIds(reviewIds).stream()
                        .collect(Collectors.groupingBy(
                                ReviewReactionRow::reviewId,
                                Collectors.mapping(ReviewReactionRow::reaction, Collectors.toList())));

        Map<Long, SellerNews> byDream = new HashMap<>();
        for (SellerNewsRow row : rows) {
            byDream.putIfAbsent(row.dreamId(), toNews(row, reactions));
        }
        return byDream;
    }

    /** seenAt(마지막으로 읽은 시각, 없으면 null) 뒤에 새 소식이 있으면 true */
    public boolean hasNewsSince(long sellerId, LocalDateTime seenAt) {
        return sellerNewsMapper.existsSince(sellerId, seenAt);
    }

    private static SellerNews toNews(SellerNewsRow row, Map<Long, List<ReviewReaction>> reactions) {
        Optional<SellerNews.Taken> taken = Optional.ofNullable(row.takenAt())
                .map(takenAt -> new SellerNews.Taken(
                        takenAt,
                        row.price() == null ? 0 : row.price(),
                        row.buyerNote() == null ? "" : row.buyerNote(),
                        Optional.ofNullable(row.reviewId())
                                .map(reviewId -> new SellerNews.Thanks(
                                        reactions.getOrDefault(reviewId, List.of()),
                                        row.reviewMessage() == null ? "" : row.reviewMessage(),
                                        row.reviewedAt()))));
        return new SellerNews(
                row.dreamId(),
                row.bubbleId(),
                row.bubbleStatus(),
                row.tag(),
                row.messageToBuyer(),
                row.listedAt(),
                row.fromAuction(),
                taken);
    }
}
