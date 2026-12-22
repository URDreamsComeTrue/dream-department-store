package com.mongsang.bubble.domain;

import java.time.LocalDateTime;

/**
 * review 테이블 한 행. 데려온 꿈 하나에 보내는 고마운 마음이다. 보낸 뒤에는 바꾸지 않는다.
 *
 * <p>반응은 review_reaction 테이블에 따로 저장한다.
 */
public class Review {

    private Long id;
    private long purchaseId;
    private String message;
    private LocalDateTime createdAt;

    /** MyBatis가 조회 결과를 채울 때 쓴다. */
    protected Review() {}

    /** @param message 감사 한마디. 없으면 빈 문자열 */
    public static Review of(long purchaseId, String message, LocalDateTime now) {
        Review review = new Review();
        review.purchaseId = purchaseId;
        review.message = message == null ? "" : message;
        review.createdAt = now;
        return review;
    }

    public Long getId() {
        return id;
    }

    public long getPurchaseId() {
        return purchaseId;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 감사 한마디가 로그에 남지 않도록 빼고 보여 준다 */
    @Override
    public String toString() {
        return "Review[id=" + id + ", purchaseId=" + purchaseId + "]";
    }
}
