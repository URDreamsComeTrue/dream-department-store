package com.mongsang.common.policy;

/** 별빛 관련 비즈니스 숫자를 한 곳에 모은다. 기획이 바뀌면 여기만 고친다. */
public final class StarlightPolicy {

    /** 새 회원 가입 선물 */
    public static final int SIGNUP_GIFT = 100;

    /** 하루 한 번 출석 보상 */
    public static final int ATTENDANCE_REWARD = 10;

    /** 연속 3일째 출석 추가 보상 */
    public static final int ATTENDANCE_STREAK_3_BONUS = 20;

    /** 연속 7일째, 그 뒤 7의 배수 일째 출석 추가 보상 */
    public static final int ATTENDANCE_STREAK_7_BONUS = 50;

    /** 별빛 잡기 하루 판 수 (서울 날짜) */
    public static final int STAR_CATCHER_PLAYS_PER_DAY = 3;

    /** 별빛 잡기 한 판 최대 보상. 잡은 별빛 1개당 1 */
    public static final int STAR_CATCHER_MAX_REWARD = 20;

    /** 별빛 잡기 한 판에 보낼 수 있는 잡은 수 상한. 30초 게임에서 나올 수 없는 값은 입력 오류로 본다 */
    public static final int STAR_CATCHER_MAX_CAUGHT = 999;

    /** 모든 꿈 방울의 꿈값. 데려가면 판매자에게 같은 금액을 준다 */
    public static final int BUBBLE_PRICE = 30;

    /** 고마운 마음을 보낼 때 구매자, 판매자에게 각각 지급 */
    public static final int REVIEW_REWARD = 10;

    /** 별빛 내역 한 번에 보여 주는 기본 개수 */
    public static final int HISTORY_DEFAULT_SIZE = 30;

    /** 별빛 내역 한 번에 보여 주는 최대 개수 */
    public static final int HISTORY_MAX_SIZE = 100;

    /**
     * 연속 출석 일수에 따른 출석 보상. 매일 10, 연속 3일째 +20, 연속 7의 배수 일째 +50.
     *
     * @param streak 오늘을 포함한 연속 출석 일수 (1 이상)
     */
    public static int attendanceReward(int streak) {
        return ATTENDANCE_REWARD + attendanceBonus(streak);
    }

    /** 연속 출석 추가 보상. 없으면 0 */
    public static int attendanceBonus(int streak) {
        if (streak == 3) {
            return ATTENDANCE_STREAK_3_BONUS;
        }
        if (streak >= 7 && streak % 7 == 0) {
            return ATTENDANCE_STREAK_7_BONUS;
        }
        return 0;
    }

    /** 잡은 별빛 수에 따른 별빛 잡기 보상 */
    public static int starCatcherReward(int caughtStars) {
        return Math.min(STAR_CATCHER_MAX_REWARD, Math.max(0, caughtStars));
    }

    private StarlightPolicy() {}
}
