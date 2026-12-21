package com.mongsang.common.policy;

import java.time.Duration;

/** 오늘의 꿈 분류와 보관에 관한 비즈니스 숫자를 한 곳에 모은다. 기획이 바뀌면 여기만 고친다. */
public final class DreamPolicy {

    /** 오늘의 꿈 최소 글자 수 */
    public static final int CONTENT_MIN_LENGTH = 5;

    /** 오늘의 꿈 최대 글자 수 */
    public static final int CONTENT_MAX_LENGTH = 600;

    /**
     * 한 사람(회원 계정 또는 비회원 쿠키)이 서울 날짜 하루에 분류할 수 있는 횟수.
     *
     * <p>classification_usage의 UNIQUE(usage_date, subject_key, slot)로 DB가 보장한다. slot은 1부터 이 값까지다.
     */
    public static final int DAILY_CLASSIFICATION_LIMIT_PER_SUBJECT = 3;

    /**
     * 같은 IP에서 하루에 분류할 수 있는 최대 횟수.
     *
     * <p>비회원은 쿠키를 지우면 다시 분류할 수 있으므로 IP 기준 상한을 함께 둔다. 같은 와이파이를 쓰는 여러 사람을 생각해 1보다
     * 넉넉하게 잡는다.
     */
    public static final int DAILY_CLASSIFICATION_LIMIT_PER_IP = 10;

    /** 서비스 전체에서 하루에 분류할 수 있는 최대 횟수. AI 키 사용량이 정해져 있어서 둔다. */
    public static final int DAILY_CLASSIFICATION_LIMIT_TOTAL = 500;

    /**
     * 분류 결과 표(classificationToken)를 보관에 쓸 수 있는 시간.
     *
     * <p>오늘의 꿈을 분류하고 로그인한 뒤 보관하는 시간까지 넉넉히 잡는다. 지나면 다시 분류해야 한다.
     */
    public static final Duration CLASSIFICATION_TOKEN_TTL = Duration.ofHours(24);

    /** 보관함 목록 한 페이지 기본 개수 */
    public static final int DREAM_PAGE_DEFAULT_SIZE = 20;

    /** 보관함 목록 한 페이지 최대 개수 */
    public static final int DREAM_PAGE_MAX_SIZE = 100;

    /** 흉몽 쪽지 최소 글자 수 */
    public static final int NOTE_MIN_LENGTH = 2;

    /** 흉몽 쪽지 최대 글자 수 */
    public static final int NOTE_MAX_LENGTH = 300;

    /**
     * 한 회원이 벽난로에 접어 둘 수 있는 쪽지 수. 태우지 않고 계속 쌓이는 것을 막는다.
     *
     * <p>로그인 전에 브라우저에 접어 둔 쪽지를 옮길 때(import)도 이 수를 넘으면 거절한다.
     */
    public static final int NOTE_MAX_COUNT = 100;

    private DreamPolicy() {}
}
