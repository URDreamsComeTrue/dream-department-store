package com.mongsang.wallet.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * attendance 한 행. 하루 한 번 출석 기록이다.
 *
 * @param streak 오늘을 포함한 연속 출석 일수
 * @param reward 받은 별빛 (10 + 연속 보너스)
 */
public record Attendance(
        Long id, long memberId, LocalDate attendDate, int streak, int reward, LocalDateTime createdAt) {}
