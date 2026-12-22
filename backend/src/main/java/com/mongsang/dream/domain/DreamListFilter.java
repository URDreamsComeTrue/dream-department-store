package com.mongsang.dream.domain;

/**
 * 내 꿈 보관함의 필터 칩. 화면의 "전체, 보관 중, 진열 중, 경매 중, 데려감"에 맞춘다.
 *
 * <p>화면 이름(LISTED)과 DB 상태 이름(SEALED)이 달라서 이 enum이 둘을 이어 준다.
 */
public enum DreamListFilter {
    ALL(null),
    KEPT(DreamStatus.KEPT),
    LISTED(DreamStatus.SEALED),
    AUCTION(DreamStatus.AUCTIONED),
    GIVEN(DreamStatus.GIVEN);

    private final DreamStatus status;

    DreamListFilter(DreamStatus status) {
        this.status = status;
    }

    /** 이 필터가 고르는 상태. ALL이면 null(상태로 거르지 않음) */
    public DreamStatus getStatus() {
        return status;
    }
}
