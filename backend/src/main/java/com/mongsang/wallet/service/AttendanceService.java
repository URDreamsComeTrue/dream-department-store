package com.mongsang.wallet.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.wallet.domain.Attendance;
import com.mongsang.wallet.domain.AttendanceMonth;
import com.mongsang.wallet.domain.AttendanceResult;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.mapper.AttendanceMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 출석 (F36). 하루 한 번 +10, 연속 3일째 +20, 연속 7의 배수 일째 +50. 날짜는 서울 기준(Clock).
 *
 * <p>하루 한 번은 UNIQUE(member_id, attend_date)가 보장한다. 같은 회원이 동시에 두 번 눌러도 두 번째 INSERT가
 * DuplicateKeyException으로 실패하고, 트랜잭션이 되돌아가서 별빛도 한 번만 들어간다.
 */
@Service
public class AttendanceService {

    private final AttendanceMapper attendanceMapper;
    private final WalletService walletService;
    private final Clock clock;

    public AttendanceService(AttendanceMapper attendanceMapper, WalletService walletService, Clock clock) {
        this.attendanceMapper = attendanceMapper;
        this.walletService = walletService;
        this.clock = clock;
    }

    @Transactional
    public AttendanceResult checkIn(long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        int streak = streakUntil(memberId, today.minusDays(1)) + 1;
        int reward = StarlightPolicy.attendanceReward(streak);

        Attendance attendance = new Attendance(null, memberId, today, streak, reward, now);
        try {
            attendanceMapper.insert(attendance);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.ALREADY_CHECKED_IN);
        }

        String description = StarlightPolicy.attendanceBonus(streak) > 0 ? "연속 " + streak + "일 출석" : "출석";
        int balance = walletService.earn(memberId, reward, StarlightReason.ATTENDANCE, description, null);
        return new AttendanceResult(reward, streak, balance);
    }

    /** 출석 달력 한 달과 지금 연속 일수 */
    public AttendanceMonth findMonth(long memberId, YearMonth month) {
        List<LocalDate> dates = attendanceMapper.findDatesBetween(
                memberId, month.atDay(1), month.plusMonths(1).atDay(1));
        LocalDate today = LocalDate.now(clock);
        int todayStreak = streakUntil(memberId, today);
        boolean checkedInToday = todayStreak > 0;
        int streak = checkedInToday ? todayStreak : streakUntil(memberId, today.minusDays(1));
        return new AttendanceMonth(month, dates, checkedInToday, streak);
    }

    /** 지금 달 (서울 기준). month 파라미터가 없을 때 쓴다 */
    public YearMonth currentMonth() {
        return YearMonth.now(clock);
    }

    public boolean hasCheckedInToday(long memberId) {
        return streakUntil(memberId, LocalDate.now(clock)) > 0;
    }

    /** date에 출석했으면 그날까지의 연속 일수, 안 했으면 0 */
    private int streakUntil(long memberId, LocalDate date) {
        return attendanceMapper
                .findByMemberIdAndDate(memberId, date)
                .map(Attendance::streak)
                .orElse(0);
    }
}
