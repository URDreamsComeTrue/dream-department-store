package com.mongsang.wallet.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.support.MapperTest;
import com.mongsang.support.TestMembers;
import com.mongsang.wallet.domain.Attendance;
import com.mongsang.wallet.domain.StarCatcherPlay;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class AttendanceMapperTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 21);
    private static final LocalDateTime NOW = DAY.atTime(9, 0);

    @Autowired
    private AttendanceMapper attendanceMapper;

    @Autowired
    private StarCatcherPlayMapper starCatcherPlayMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, 1L, 2L);
    }

    @Test
    @DisplayName("같은 회원이 같은 날 두 번 출석하면 UNIQUE 키가 막는다")
    void uniquePerDay() {
        attendanceMapper.insert(new Attendance(null, 1L, DAY, 1, 10, NOW));

        assertThatThrownBy(() -> attendanceMapper.insert(new Attendance(null, 1L, DAY, 1, 10, NOW)))
                .isInstanceOf(DuplicateKeyException.class);
        attendanceMapper.insert(new Attendance(null, 2L, DAY, 1, 10, NOW));
    }

    @Test
    @DisplayName("날짜로 한 줄을 찾고, 달 범위로 출석한 날을 오름차순으로 읽는다")
    void findByDateAndMonth() {
        attendanceMapper.insert(new Attendance(null, 1L, DAY.minusDays(1), 1, 10, NOW));
        attendanceMapper.insert(new Attendance(null, 1L, DAY, 2, 10, NOW));
        attendanceMapper.insert(new Attendance(null, 1L, LocalDate.of(2026, 11, 30), 1, 10, NOW));

        assertThat(attendanceMapper.findByMemberIdAndDate(1L, DAY))
                .get()
                .extracting(Attendance::streak)
                .isEqualTo(2);
        assertThat(attendanceMapper.findDatesBetween(1L, LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 1)))
                .containsExactly(DAY.minusDays(1), DAY);
    }

    @Test
    @DisplayName("별빛 잡기 판 수는 회원과 날짜별로 센다")
    void countPlays() {
        starCatcherPlayMapper.insert(new StarCatcherPlay(null, 1L, DAY, 10, 10, NOW));
        starCatcherPlayMapper.insert(new StarCatcherPlay(null, 1L, DAY, 30, 20, NOW));
        starCatcherPlayMapper.insert(new StarCatcherPlay(null, 1L, DAY.minusDays(1), 5, 5, NOW));
        starCatcherPlayMapper.insert(new StarCatcherPlay(null, 2L, DAY, 5, 5, NOW));

        assertThat(starCatcherPlayMapper.countByMemberIdAndDate(1L, DAY)).isEqualTo(2);
    }
}
