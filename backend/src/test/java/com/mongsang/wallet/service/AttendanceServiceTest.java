package com.mongsang.wallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.dto.AttendanceResponse;
import com.mongsang.wallet.mapper.AttendanceMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

/** DB 없이 Service의 판단 로직만 검사하는 단위 테스트. Mapper와 WalletService는 Mockito 가짜 객체로 바꾼다. */
@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    @Mock
    private AttendanceMapper attendanceMapper;

    @Mock
    private WalletService walletService;

    private AttendanceService attendanceService;

    @BeforeEach
    void setUp() {
        // 2026-12-04 09:00 (서울)로 시간을 고정한다
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-04T00:00:00Z"), SEOUL);
        attendanceService = new AttendanceService(attendanceMapper, walletService, fixedClock);
    }

    @Test
    @DisplayName("오늘 처음 출석하면 별빛 10을 받는다")
    void attendFirstTimeToday() {
        // given
        long memberId = 1L;
        given(walletService.earn(memberId, StarlightPolicy.ATTENDANCE_REWARD, StarlightReason.ATTENDANCE, null))
                .willReturn(10);

        // when
        AttendanceResponse response = attendanceService.attend(memberId);

        // then
        assertThat(response).isEqualTo(new AttendanceResponse(TODAY, 10, 10));
        verify(attendanceMapper).insertAttendance(memberId, TODAY);
    }

    @Test
    @DisplayName("이미 출석한 날이면 ALREADY_ATTENDED 예외가 나고 별빛을 주지 않는다")
    void attendTwiceOnSameDay() {
        // given
        long memberId = 1L;
        given(attendanceMapper.insertAttendance(memberId, TODAY)).willThrow(new DuplicateKeyException("duplicate"));

        // when, then
        assertThatThrownBy(() -> attendanceService.attend(memberId))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ALREADY_ATTENDED);
        verify(walletService, never()).earn(anyLong(), anyInt(), any(), any());
    }
}
