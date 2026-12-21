package com.mongsang.bubble.domain;

/** 진열장 방울의 상태 */
public enum BubbleStatus {
    /** 진열 중: 누구나 데려갈 수 있다 */
    ON_SALE,
    /** 팔림: 한 사람이 데려갔다 */
    SOLD,
    /** 진열 취소: 판매자가 내렸다. 꿈은 보관함으로 돌아간다 */
    WITHDRAWN
}
