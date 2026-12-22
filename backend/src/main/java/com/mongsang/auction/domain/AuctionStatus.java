package com.mongsang.auction.domain;

/** 경매 상태. OPEN에서 나머지 셋 중 하나로 한 번만 바뀐다 */
public enum AuctionStatus {
    /** 진행 중 */
    OPEN,
    /** 낙찰: 최고 입찰자가 꿈을 데려갔다 */
    SOLD,
    /** 유찰: 입찰 없이 마감되어 꿈이 보관함으로 돌아갔다 */
    UNSOLD,
    /** 입찰이 없을 때 판매자가 내렸다 */
    CANCELED
}
