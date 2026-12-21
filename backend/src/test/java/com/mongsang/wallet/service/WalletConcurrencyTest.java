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
import com.mongsang.wallet.domain.StarlightReason;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

/** 진짜 MySQL에서 같은 지갑을 동시에 바꿔도 잔액과 내역이 맞는지 확인한다. */
@IntegrationTest
class WalletConcurrencyTest {

    @Autowired
    private WalletService walletService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("잔액 100에서 30씩 동시에 10번 쓰면 3번만 성공하고 잔액은 10, 내역은 3줄이다")
    void spendConcurrently() throws InterruptedException {
        // given
        TestMembers.insert(jdbcTemplate, 1L, 100);

        // when
        List<Outcome<Integer>> outcomes = ConcurrentExecutor.runAtOnce(
                10, i -> () -> walletService.spend(1L, 30, StarlightReason.PURCHASE, "꿈값", null));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(3);
        assertThat(outcomes)
                .filteredOn(o -> !o.isSuccess())
                .allSatisfy(o -> assertThat(((BusinessException) o.error()).getErrorCode())
                        .isEqualTo(ErrorCode.INSUFFICIENT_STARLIGHT));
        assertThat(TestMembers.balanceOf(jdbcTemplate, 1L)).isEqualTo(10);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM starlight_history", Integer.class))
                .isEqualTo(3);
    }

    @Test
    @DisplayName("두 회원이 서로에게 동시에 보내도(A->B, B->A) 순서대로 잠가서 데드락 없이 모두 끝나고 합계가 같다")
    void crossTransferWithoutDeadlock() throws InterruptedException {
        // given
        TestMembers.insert(jdbcTemplate, 1L, 1000);
        TestMembers.insert(jdbcTemplate, 2L, 1000);

        // when: 짝수 스레드는 1 -> 2, 홀수 스레드는 2 -> 1 로 10씩 보낸다
        List<Outcome<Void>> outcomes = ConcurrentExecutor.runAtOnce(20, i -> () -> {
            long from = i % 2 == 0 ? 1L : 2L;
            long to = i % 2 == 0 ? 2L : 1L;
            transactionTemplate.executeWithoutResult(status -> {
                walletService.lockInOrder(from, to);
                walletService.spend(from, 10, StarlightReason.PURCHASE, "보냄", null);
                walletService.earn(to, 10, StarlightReason.SALE, "받음", null);
            });
            return null;
        });

        // then
        assertThat(outcomes).allMatch(Outcome::isSuccess);
        assertThat(TestMembers.balanceOf(jdbcTemplate, 1L) + TestMembers.balanceOf(jdbcTemplate, 2L))
                .isEqualTo(2000);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM starlight_history", Integer.class))
                .isEqualTo(40);
    }
}
