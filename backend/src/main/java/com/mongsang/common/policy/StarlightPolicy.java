package com.mongsang.common.policy;

/** 별빛 관련 비즈니스 숫자를 한 곳에 모은다. 기획이 바뀌면 여기만 고친다. */
public final class StarlightPolicy {

    /** 하루 한 번 출석 보상 */
    public static final int ATTENDANCE_REWARD = 10;

    /** 모든 꿈 방울의 꿈값 */
    public static final int BUBBLE_PRICE = 30;

    /** 후기 작성 시 구매자, 판매자에게 각각 지급 */
    public static final int REVIEW_REWARD = 10;

    private StarlightPolicy() {}
}
