package com.mongsang.wallet.domain;

/** 별빛이 들어오거나 나간 이유. starlight_history.reason에 이름 그대로 저장한다. */
public enum StarlightReason {
    /** 가입 선물 */
    SIGNUP_GIFT,
    /** 출석 (연속 보너스 포함) */
    ATTENDANCE,
    /** 별빛 잡기 미니게임 */
    STAR_CATCHER,
    /** 꿈 방울을 데려오며 낸 꿈값 */
    PURCHASE,
    /** 내가 맡긴 꿈을 누가 데려가서 받은 꿈값 */
    SALE,
    /** 고마운 마음을 보내고 받은 보상 */
    REVIEW_SENT,
    /** 고마운 마음을 받고 받은 보상 */
    REVIEW_RECEIVED
}
