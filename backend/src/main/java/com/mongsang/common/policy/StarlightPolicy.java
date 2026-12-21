package com.mongsang.common.policy;

/** 별빛 관련 비즈니스 숫자를 한 곳에 모은다. 기획이 바뀌면 여기만 고친다. */
public final class StarlightPolicy {

    /** 새 회원 가입 선물 */
    public static final int SIGNUP_GIFT = 100;

    /** 하루 한 번 출석 보상 */
    public static final int ATTENDANCE_REWARD = 10;

    /** 모든 꿈 방울의 꿈값. 데려가면 판매자에게 같은 금액을 준다 */
    public static final int BUBBLE_PRICE = 30;

    /** 고마운 마음을 보낼 때 구매자, 판매자에게 각각 지급 */
    public static final int REVIEW_REWARD = 10;

    /** 별빛 내역 한 번에 보여 주는 기본 개수 */
    public static final int HISTORY_DEFAULT_SIZE = 30;

    /** 별빛 내역 한 번에 보여 주는 최대 개수 */
    public static final int HISTORY_MAX_SIZE = 100;

    private StarlightPolicy() {}
}
