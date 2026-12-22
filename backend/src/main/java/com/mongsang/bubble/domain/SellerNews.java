package com.mongsang.bubble.domain;

import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 내 꿈 보관함 카드 한 장에 붙는 방울 요약과 판매자 소식.
 *
 * @param fromAuction 특별관에서 낙찰된 꿈이면 true
 * @param taken 누군가 데려갔으면 있음
 */
public record SellerNews(
        long dreamId,
        long bubbleId,
        BubbleStatus bubbleStatus,
        DreamTag tag,
        String messageToBuyer,
        LocalDateTime listedAt,
        boolean fromAuction,
        Optional<Taken> taken) {

    /**
     * 데려간 분의 소식.
     *
     * @param thanks 고마운 마음을 받았으면 있음
     */
    public record Taken(LocalDateTime takenAt, int price, String buyerNote, Optional<Thanks> thanks) {}

    /** 받은 고마운 마음 */
    public record Thanks(List<ReviewReaction> reactions, String message, LocalDateTime createdAt) {

        public Thanks {
            reactions = List.copyOf(reactions);
        }
    }

    /** seenAt(판매자 소식을 마지막으로 읽은 시각, 없으면 null) 뒤에 데려가졌거나 고마운 마음을 받았으면 true */
    public boolean isNewSince(LocalDateTime seenAt) {
        if (taken.isEmpty()) {
            return false;
        }
        Taken news = taken.get();
        LocalDateTime last = news.thanks()
                .map(Thanks::createdAt)
                .filter(at -> at.isAfter(news.takenAt()))
                .orElse(news.takenAt());
        return seenAt == null || last.isAfter(seenAt);
    }
}
