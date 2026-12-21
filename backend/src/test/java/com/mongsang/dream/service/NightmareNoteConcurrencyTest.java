package com.mongsang.dream.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.dream.domain.NightmareNote;
import com.mongsang.support.ConcurrentExecutor;
import com.mongsang.support.ConcurrentExecutor.Outcome;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import com.mongsang.support.TestMembers;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** 진짜 MySQL에서 쪽지를 동시에 접어도 100장을 넘지 않는지 확인한다. */
@IntegrationTest
class NightmareNoteConcurrencyTest {

    @Autowired
    private NightmareNoteService nightmareNoteService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
        TestMembers.insert(jdbcTemplate, 1L);
    }

    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("95장이 있을 때 동시에 10장을 접으면 5장만 들어가 딱 100장이 된다")
    void foldConcurrently() throws InterruptedException {
        // given
        nightmareNoteService.foldAll(1L, java.util.Collections.nCopies(95, "미리 접어 둔 쪽지"));

        // when
        List<Outcome<NightmareNote>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> nightmareNoteService.fold(1L, "동시에 접은 쪽지 " + i));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(5);
        assertThat(outcomes)
                .filteredOn(o -> !o.isSuccess())
                .allSatisfy(o -> assertThat(((BusinessException) o.error()).getErrorCode())
                        .isEqualTo(ErrorCode.NOTE_TOO_MANY));
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM nightmare_note", Integer.class))
                .isEqualTo(DreamPolicy.NOTE_MAX_COUNT);
    }
}
