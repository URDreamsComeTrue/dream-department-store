package com.mongsang.dream.domain;

import java.util.Objects;

/**
 * "누가 꿈을 분류했는지"를 나타낸다. 하루 분류 횟수를 세는 기준이다.
 *
 * <p>회원이면 회원 ID, 비회원이면 브라우저 쿠키에 담긴 무작위 ID로 구분한다.
 *
 * @param memberId 회원 ID. 비회원이면 null
 * @param guestId 비회원 쿠키 ID. 회원이면 null
 */
public record ClassificationSubject(Long memberId, String guestId) {

    public ClassificationSubject {
        if ((memberId == null) == (guestId == null)) {
            throw new IllegalArgumentException("memberId와 guestId 중 정확히 하나만 있어야 합니다.");
        }
    }

    public static ClassificationSubject member(long memberId) {
        return new ClassificationSubject(memberId, null);
    }

    public static ClassificationSubject guest(String guestId) {
        return new ClassificationSubject(null, Objects.requireNonNull(guestId));
    }

    public boolean isGuest() {
        return memberId == null;
    }

    /** classification_usage.subject_key에 저장하는 값. 회원과 비회원 ID가 겹치지 않도록 접두어를 붙인다. */
    public String key() {
        return memberId != null ? "member:" + memberId : "guest:" + guestId;
    }
}
