package com.mongsang.bubble.domain;

/** 데려온 꿈의 상태 */
public enum PurchaseStatus {
    /** 데려옴: 꿈병에 담겨 있다. 적용했다가 풀린 꿈도 KEPT이고, 남은 24시간(effect_until)은 계속 흐른다 */
    KEPT,
    /** 효과 중: 캐릭터 주변에 기운이 나타난다. 한 회원에 하나뿐이다 */
    APPLIED,
    /** 별이 됨: 별자리의 별 하나가 되었다 */
    STAR
}
