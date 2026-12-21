package com.mongsang.wallet.dto;

import com.mongsang.wallet.domain.AttendanceMonth;
import java.time.LocalDate;
import java.util.List;

/**
 * 출석 달력 한 달.
 *
 * @param month "2026-12"
 * @param dates 출석한 날 "2026-12-21" (오름차순)
 */
public record AttendanceMonthResponse(String month, List<LocalDate> dates, boolean checkedInToday, int streak) {

    public static AttendanceMonthResponse from(AttendanceMonth month) {
        return new AttendanceMonthResponse(
                month.month().toString(), month.dates(), month.checkedInToday(), month.streak());
    }
}
