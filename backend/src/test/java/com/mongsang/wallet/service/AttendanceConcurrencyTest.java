package com.mongsang.wallet.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.support.ConcurrentExecutor;
import com.mongsang.support.ConcurrentExecutor.Outcome;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import com.mongsang.support.TestFixtureInserter;
import com.mongsang.wallet.dto.AttendanceResponse;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class AttendanceConcurrencyTest {

    @Autowired
    private AttendanceService attendanceService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private TestFixtureInserter fixture;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
        fixture = new TestFixtureInserter(jdbcTemplate);
    }

    /** 커밋된 데이터가 다른 테스트에 영향을 주지 않도록 끝나고도 비운다. */
    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("출석 버튼을 동시에 10번 눌러도 별빛은 한 번(10)만 지급된다")
    void attendConcurrently() throws InterruptedException {
        // given
        long memberId = fixture.insertMemberWithWallet("luna", 0);

        // when
        List<Outcome<AttendanceResponse>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> attendanceService.attend(memberId));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(outcomes)
                .filteredOn(outcome -> !outcome.isSuccess())
                .allSatisfy(outcome -> assertThat(outcome.error())
                        .isInstanceOf(BusinessException.class)
                        .extracting(e -> ((BusinessException) e).getErrorCode())
                        .isEqualTo(ErrorCode.ALREADY_ATTENDED));
        assertThat(fixture.balanceOf(memberId)).isEqualTo(10);
    }
}
