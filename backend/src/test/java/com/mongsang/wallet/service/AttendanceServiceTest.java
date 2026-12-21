package com.mongsang.wallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.wallet.domain.Attendance;
import com.mongsang.wallet.domain.AttendanceMonth;
import com.mongsang.wallet.domain.AttendanceResult;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.mapper.AttendanceMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    /** 2026-12-21 23:30 UTC는 서울 날짜로 12월 22일이다 */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T23:30:00Z"), ZoneId.of("Asia/Seoul"));

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    @Mock
    private AttendanceMapper attendanceMapper;

    @Mock
    private WalletService walletService;

    private AttendanceService attendanceService;

    @BeforeEach
    void setUp() {
        attendanceService = new AttendanceService(attendanceMapper, walletService, CLOCK);
    }

    @Test
    @DisplayName("어제 출석이 없으면 연속 1일, 10 별빛이고 날짜는 서울 기준이다")
    void firstDay() {
        // given
        given(attendanceMapper.findByMemberIdAndDate(1L, TODAY.minusDays(1))).willReturn(Optional.empty());
        given(walletService.earn(1L, 10, StarlightReason.ATTENDANCE, "출석", null))
                .willReturn(110);

        // when
        AttendanceResult result = attendanceService.checkIn(1L);

        // then
        assertThat(result).isEqualTo(new AttendanceResult(10, 1, 110));
        verify(attendanceMapper).insert(any(Attendance.class));
    }

    @Test
    @DisplayName("어제까지 연속 2일이면 오늘 연속 3일째라 30 별빛이고 내역에 연속 일수를 적는다")
    void thirdDayBonus() {
        // given
        given(attendanceMapper.findByMemberIdAndDate(1L, TODAY.minusDays(1)))
                .willReturn(Optional.of(attendance(TODAY.minusDays(1), 2)));
        given(walletService.earn(1L, 30, StarlightReason.ATTENDANCE, "연속 3일 출석", null))
                .willReturn(130);

        // when
        AttendanceResult result = attendanceService.checkIn(1L);

        // then
        assertThat(result).isEqualTo(new AttendanceResult(30, 3, 130));
    }

    @Test
    @DisplayName("오늘 이미 출석했으면(UNIQUE 위반) W001이고 별빛을 주지 않는다")
    void alreadyCheckedIn() {
        // given
        given(attendanceMapper.findByMemberIdAndDate(1L, TODAY.minusDays(1))).willReturn(Optional.empty());
        willThrow(new DuplicateKeyException("dup")).given(attendanceMapper).insert(any());

        // when, then
        assertThatThrownBy(() -> attendanceService.checkIn(1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ALREADY_CHECKED_IN);
        verify(walletService, never()).earn(anyLong(), anyInt(), any(), anyString(), any());
    }

    @Test
    @DisplayName("달력: 오늘 아직 안 했으면 어제까지의 연속 일수를 보여 준다")
    void monthBeforeCheckIn() {
        // given
        YearMonth december = YearMonth.of(2026, 12);
        given(attendanceMapper.findDatesBetween(1L, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1)))
                .willReturn(List.of(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21)));
        given(attendanceMapper.findByMemberIdAndDate(1L, TODAY)).willReturn(Optional.empty());
        given(attendanceMapper.findByMemberIdAndDate(1L, TODAY.minusDays(1)))
                .willReturn(Optional.of(attendance(TODAY.minusDays(1), 2)));

        // when
        AttendanceMonth month = attendanceService.findMonth(1L, december);

        // then
        assertThat(month.checkedInToday()).isFalse();
        assertThat(month.streak()).isEqualTo(2);
        assertThat(month.dates()).hasSize(2);
        assertThat(attendanceService.currentMonth()).isEqualTo(december);
    }

    private static Attendance attendance(LocalDate date, int streak) {
        return new Attendance(1L, 1L, date, streak, 10, date.atStartOfDay());
    }
}
