package com.mongsang.wallet.domain;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * 출석 달력 한 달.
 *
 * @param dates 그 달에 출석한 날 (오름차순)
 * @param streak 지금 이어지고 있는 연속 출석 일수. 오늘 아직 안 했으면 어제까지 센 값
 */
public record AttendanceMonth(YearMonth month, List<LocalDate> dates, boolean checkedInToday, int streak) {}
