package com.mongsang.wallet.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.support.ConcurrentExecutor;
import com.mongsang.support.ConcurrentExecutor.Outcome;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import com.mongsang.support.TestMembers;
import com.mongsang.wallet.domain.AttendanceResult;
import com.mongsang.wallet.domain.StarCatcherResult;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** 진짜 MySQL에서 출석과 별빛 잡기를 동시에 여러 번 보내도 하루 규칙이 지켜지는지 확인한다. */
@IntegrationTest
class AttendanceConcurrencyTest {

    @Autowired
    private AttendanceService attendanceService;

    @Autowired
    private StarCatcherService starCatcherService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
        TestMembers.insert(jdbcTemplate, 1L, 0);
    }

    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("같은 회원이 동시에 10번 출석해도 1번만 성공하고 별빛은 10만 들어간다")
    void checkInConcurrently() throws InterruptedException {
        // when
        List<Outcome<AttendanceResult>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> attendanceService.checkIn(1L));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(outcomes)
                .filteredOn(o -> !o.isSuccess())
                .allSatisfy(o -> assertThat(((BusinessException) o.error()).getErrorCode())
                        .isEqualTo(ErrorCode.ALREADY_CHECKED_IN));
        assertThat(TestMembers.balanceOf(jdbcTemplate, 1L)).isEqualTo(10);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM starlight_history", Integer.class))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("같은 회원이 별빛 잡기를 동시에 10판 보내도 3판만 기록되고 보상도 3판만큼이다")
    void starCatcherConcurrently() throws InterruptedException {
        // when
        List<Outcome<StarCatcherResult>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> starCatcherService.finishPlay(1L, 10));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(3);
        assertThat(outcomes)
                .filteredOn(o -> !o.isSuccess())
                .allSatisfy(o -> assertThat(((BusinessException) o.error()).getErrorCode())
                        .isEqualTo(ErrorCode.STAR_CATCHER_DAILY_LIMIT));
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM star_catcher_play", Integer.class))
                .isEqualTo(3);
        assertThat(TestMembers.balanceOf(jdbcTemplate, 1L)).isEqualTo(30);
        assertThat(starCatcherService.remainingPlaysToday(1L)).isZero();
    }
}
