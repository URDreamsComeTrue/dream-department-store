package com.mongsang.bubble.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.bubble.domain.PurchaseReceipt;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.support.ConcurrentExecutor;
import com.mongsang.support.ConcurrentExecutor.Outcome;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import com.mongsang.support.TestDreams;
import com.mongsang.support.TestMembers;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** 진짜 MySQL에서 같은 방울을 동시에 데려오거나, 데려오기와 진열 취소가 겹쳐도 규칙이 지켜지는지 확인한다. */
@IntegrationTest
class BubblePurchaseConcurrencyTest {

    private static final long SELLER = 100L;

    @Autowired
    private BubbleService bubbleService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
        TestMembers.insert(jdbcTemplate, SELLER, 0);
    }

    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("10명이 같은 방울을 동시에 데려와도 1명만 성공하고, 별빛은 그 1명만 30 줄고 판매자는 30 받는다")
    void onlyOneBuyerWins() throws InterruptedException {
        // given
        long bubbleId = TestDreams.insertOnSaleBubble(jdbcTemplate, SELLER, "모두가 원하는 꿈");
        for (long buyer = 1; buyer <= 10; buyer++) {
            TestMembers.insert(jdbcTemplate, buyer, 100);
        }

        // when
        List<Outcome<PurchaseReceipt>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> bubbleService.purchase(i + 1L, bubbleId, "사연"));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(outcomes)
                .filteredOn(o -> !o.isSuccess())
                .allSatisfy(o -> assertThat(((BusinessException) o.error()).getErrorCode())
                        .isEqualTo(ErrorCode.BUBBLE_ALREADY_TAKEN));
        assertThat(count("SELECT COUNT(*) FROM purchase")).isEqualTo(1);
        assertThat(count("SELECT SUM(balance) FROM wallet WHERE member_id <> " + SELLER))
                .isEqualTo(10 * 100 - 30);
        assertThat(TestMembers.balanceOf(jdbcTemplate, SELLER)).isEqualTo(30);
        assertThat(jdbcTemplate.queryForObject("SELECT status FROM dream", String.class))
                .isEqualTo("GIVEN");
    }

    @Test
    @DisplayName("두 회원이 서로의 방울을 동시에 여러 개 데려와도 데드락 없이 모두 성공하고 별빛 합계가 같다")
    void crossPurchaseWithoutDeadlock() throws InterruptedException {
        // given: 회원 1과 2가 각자 방울 10개씩 맡김
        TestMembers.insert(jdbcTemplate, 1L, 1000);
        TestMembers.insert(jdbcTemplate, 2L, 1000);
        long[] bubblesOf1 = new long[10];
        long[] bubblesOf2 = new long[10];
        for (int i = 0; i < 10; i++) {
            bubblesOf1[i] = TestDreams.insertOnSaleBubble(jdbcTemplate, 1L, "회원1의 꿈 " + i);
            bubblesOf2[i] = TestDreams.insertOnSaleBubble(jdbcTemplate, 2L, "회원2의 꿈 " + i);
        }

        // when: 짝수 스레드는 1이 2의 방울을, 홀수 스레드는 2가 1의 방울을 산다
        List<Outcome<PurchaseReceipt>> outcomes = ConcurrentExecutor.runAtOnce(
                20,
                i -> () -> i % 2 == 0
                        ? bubbleService.purchase(1L, bubblesOf2[i / 2], "")
                        : bubbleService.purchase(2L, bubblesOf1[i / 2], ""));

        // then
        assertThat(outcomes).allMatch(Outcome::isSuccess);
        assertThat(TestMembers.balanceOf(jdbcTemplate, 1L)).isEqualTo(1000);
        assertThat(TestMembers.balanceOf(jdbcTemplate, 2L)).isEqualTo(1000);
        assertThat(count("SELECT COUNT(*) FROM starlight_history")).isEqualTo(40);
    }

    @Test
    @DisplayName("데려오기와 진열 취소가 동시에 와도 둘 중 하나만 성공한다")
    void purchaseVersusWithdraw() throws InterruptedException {
        for (int round = 0; round < 5; round++) {
            // given
            long buyer = round + 1L;
            TestMembers.insert(jdbcTemplate, buyer, 100);
            long bubbleId = TestDreams.insertOnSaleBubble(jdbcTemplate, SELLER, "겨루는 꿈 " + round);

            // when
            List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(2, i -> () -> {
                if (i == 0) {
                    return bubbleService.purchase(buyer, bubbleId, "");
                }
                bubbleService.withdraw(SELLER, bubbleId);
                return "withdrawn";
            });

            // then
            assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
            String bubbleStatus =
                    jdbcTemplate.queryForObject("SELECT status FROM bubble WHERE id = ?", String.class, bubbleId);
            String dreamStatus = jdbcTemplate.queryForObject(
                    "SELECT d.status FROM dream d JOIN bubble b ON b.dream_id = d.id WHERE b.id = ?",
                    String.class,
                    bubbleId);
            if (outcomes.getFirst().isSuccess()) {
                assertThat(bubbleStatus).isEqualTo("SOLD");
                assertThat(dreamStatus).isEqualTo("GIVEN");
            } else {
                assertThat(bubbleStatus).isEqualTo("WITHDRAWN");
                assertThat(dreamStatus).isEqualTo("KEPT");
            }
        }
    }

    private int count(String sql) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }
}
