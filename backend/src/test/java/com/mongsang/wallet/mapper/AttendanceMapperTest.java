package com.mongsang.wallet.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.support.MapperTest;
import com.mongsang.support.TestFixtureInserter;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class AttendanceMapperTest {

    @Autowired
    private AttendanceMapper attendanceMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long memberId;

    @BeforeEach
    void setUp() {
        memberId = new TestFixtureInserter(jdbcTemplate).insertMemberWithWallet("luna", 0);
    }

    @Test
    @DisplayName("같은 날 두 번 출석하면 DB가 DuplicateKeyException으로 거절한다")
    void rejectSecondAttendanceOnSameDay() {
        // given
        LocalDate today = LocalDate.of(2026, 12, 4);
        attendanceMapper.insertAttendance(memberId, today);

        // when, then
        assertThatThrownBy(() -> attendanceMapper.insertAttendance(memberId, today))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("다른 날에는 다시 출석할 수 있다")
    void allowAttendanceOnNextDay() {
        // given
        attendanceMapper.insertAttendance(memberId, LocalDate.of(2026, 12, 4));

        // when
        attendanceMapper.insertAttendance(memberId, LocalDate.of(2026, 12, 5));

        // then
        assertThat(attendanceMapper.countByMemberId(memberId)).isEqualTo(2);
    }
}
