package com.mongsang.common.policy;

import java.time.Duration;

/** 특별관 경매 규칙. 기획이 바뀌면 여기만 고친다. */
public final class AuctionPolicy {

    /** 경매가 열려 있는 시간. 등록할 때 마감 시각을 정하고 그 뒤로 바꾸지 않는다 */
    public static final Duration DURATION = Duration.ofHours(48);

    /** 다음 입찰은 현재가보다 최소 이만큼 높아야 한다. 첫 입찰은 시작가 그대로 할 수 있다 */
    public static final int MIN_BID_RAISE = 10;

    /** 별 등급 하나당 시작가. 1성 20, 5성 100 */
    public static final int START_PRICE_PER_GRADE = 20;

    /** 특별관에 한 번에 보여 주는 진행 중 경매 최대 개수 */
    public static final int OPEN_LIST_SIZE = 100;

    /** 특별관에 보여 주는 마감된 경매 개수 */
    public static final int ENDED_LIST_SIZE = 30;

    /** 자동 마감이 한 번에 정리하는 경매 최대 개수. 남은 것은 몇 초 뒤 다음 차례에 정리한다 */
    public static final int SETTLE_BATCH_SIZE = 100;

    /** AI가 매기는 길몽 점수 범위 */
    public static final int SCORE_MIN = 0;

    public static final int SCORE_MAX = 100;

    /** AI 점수를 별 등급(1~5)으로 바꾼다. 90 이상 5성, 80 이상 4성, 70 이상 3성, 60 이상 2성, 나머지 1성 */
    public static int gradeOf(int score) {
        if (score >= 90) {
            return 5;
        }
        if (score >= 80) {
            return 4;
        }
        if (score >= 70) {
            return 3;
        }
        if (score >= 60) {
            return 2;
        }
        return 1;
    }

    /** 별 등급에 따른 시작가 */
    public static int startPriceOf(int score) {
        return gradeOf(score) * START_PRICE_PER_GRADE;
    }

    private AuctionPolicy() {}
}
