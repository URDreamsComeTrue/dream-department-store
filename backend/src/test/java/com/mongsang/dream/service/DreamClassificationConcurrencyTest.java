package com.mongsang.dream.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.dream.classifier.DreamClassifierException;
import com.mongsang.dream.domain.ClassificationSubject;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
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

/** 진짜 MySQL에서 동시에 요청을 보내, 하루 1번과 IP 상한이 정확히 지켜지는지 확인한다. AI는 가짜로 바꾼다. */
@IntegrationTest
class DreamClassificationConcurrencyTest {

    private static final String IP = "198.51.100.7";
    private static final DreamClassification GOOD_RESULT =
            new DreamClassification(Fortune.GOOD, DreamTag.WEALTH, "포근함", "풍요로운 꿈이에요.", "fake");

    @Autowired
    private DreamClassificationService dreamClassificationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
        TestMembers.insert(jdbcTemplate, 1L);
    }

    /** 커밋된 데이터가 다른 테스트에 영향을 주지 않도록 끝나고도 비운다. */
    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("같은 비회원이 동시에 10번 보내도 한 번만 분류되고 나머지는 D001이다")
    void sameGuestConcurrently() throws InterruptedException {
        // given
        given(dreamClassifier.classify(anyString())).willReturn(GOOD_RESULT);
        ClassificationSubject guest = ClassificationSubject.guest("same-guest");

        // when
        List<Outcome<DreamClassification>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> dreamClassificationService.classify("꿈 이야기", guest, IP));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(outcomes)
                .filteredOn(outcome -> !outcome.isSuccess())
                .allSatisfy(outcome ->
                        assertThat(errorCodeOf(outcome)).isEqualTo(ErrorCode.CLASSIFICATION_ALREADY_USED_TODAY));
        assertThat(usageCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("한 IP에서 서로 다른 비회원 20명이 동시에 보내도 IP 상한만큼만 통과한다")
    void ipLimitConcurrently() throws InterruptedException {
        // given
        given(dreamClassifier.classify(anyString())).willReturn(GOOD_RESULT);
        int threads = DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_IP * 2;

        // when
        List<Outcome<DreamClassification>> outcomes = ConcurrentExecutor.runAtOnce(
                threads,
                i -> () -> dreamClassificationService.classify("꿈 이야기", ClassificationSubject.guest("guest-" + i), IP));

        // then: 동시에 몰리면 상한보다 적게 통과할 수는 있어도, 많이 통과하면 안 된다.
        long successCount = outcomes.stream().filter(Outcome::isSuccess).count();
        assertThat(successCount).isLessThanOrEqualTo(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_IP);
        assertThat(usageCount()).isEqualTo((int) successCount);
        assertThat(outcomes)
                .filteredOn(outcome -> !outcome.isSuccess())
                .allSatisfy(
                        outcome -> assertThat(errorCodeOf(outcome)).isEqualTo(ErrorCode.CLASSIFICATION_CLOSED_TODAY));
    }

    @Test
    @DisplayName("AI가 실패하면 기록이 남지 않아 같은 날 다시 분류할 수 있다")
    void aiFailureThenRetry() {
        // given
        ClassificationSubject member = ClassificationSubject.member(1L);
        given(dreamClassifier.classify(anyString()))
                .willThrow(new DreamClassifierException("timeout"))
                .willReturn(GOOD_RESULT);

        // when
        Throwable firstError = catchThrowable(() -> dreamClassificationService.classify("꿈 이야기", member, IP));
        DreamClassification retried = dreamClassificationService.classify("꿈 이야기", member, IP);

        // then
        assertThat(((BusinessException) firstError).getErrorCode()).isEqualTo(ErrorCode.CLASSIFICATION_UNAVAILABLE);
        assertThat(retried).isEqualTo(GOOD_RESULT);
        assertThat(usageCount()).isEqualTo(1);
    }

    private static Throwable catchThrowable(Runnable runnable) {
        return org.assertj.core.api.Assertions.catchThrowable(runnable::run);
    }

    private static ErrorCode errorCodeOf(Outcome<?> outcome) {
        assertThat(outcome.error()).isInstanceOf(BusinessException.class);
        return ((BusinessException) outcome.error()).getErrorCode();
    }

    private int usageCount() {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM classification_usage", Integer.class);
        return count == null ? 0 : count;
    }
}
