package com.mongsang.common.time;

import com.mongsang.common.config.ClockConfig;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/**
 * DB에는 서울 시각을 LocalDateTime(시간대 없음)으로 저장한다. API 응답에는 "+09:00"을 붙여 내보내서, 브라우저가 어느 나라에
 * 있든 같은 순간으로 읽게 한다.
 */
public final class SeoulTime {

    private SeoulTime() {}

    /** 서울 시각을 +09:00이 붙은 시각으로 바꾼다. null이면 null. */
    public static OffsetDateTime toOffset(LocalDateTime seoulTime) {
        if (seoulTime == null) {
            return null;
        }
        return seoulTime.atZone(ClockConfig.SERVICE_ZONE).toOffsetDateTime();
    }
}
