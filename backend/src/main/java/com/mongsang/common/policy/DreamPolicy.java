package com.mongsang.common.policy;

/** 오늘의 꿈 분류에 관한 비즈니스 숫자를 한 곳에 모은다. 기획이 바뀌면 여기만 고친다. */
public final class DreamPolicy {

    /** 오늘의 꿈 최소 글자 수 */
    public static final int CONTENT_MIN_LENGTH = 5;

    /** 오늘의 꿈 최대 글자 수 */
    public static final int CONTENT_MAX_LENGTH = 600;

    /**
     * 같은 IP에서 하루에 분류할 수 있는 최대 횟수.
     *
     * <p>비회원은 쿠키를 지우면 다시 분류할 수 있으므로 IP 기준 상한을 함께 둔다. 같은 와이파이를 쓰는 여러 사람을 생각해 1보다
     * 넉넉하게 잡는다.
     */
    public static final int DAILY_CLASSIFICATION_LIMIT_PER_IP = 10;

    /** 서비스 전체에서 하루에 분류할 수 있는 최대 횟수. AI 키 사용량이 정해져 있어서 둔다. */
    public static final int DAILY_CLASSIFICATION_LIMIT_TOTAL = 500;

    // 한 사람(회원 계정 또는 비회원 쿠키)이 하루 1번이라는 규칙은 숫자 상수가 아니라
    // classification_usage 테이블의 UNIQUE(usage_date, subject_key)로 보장한다.

    private DreamPolicy() {}
}
