package com.mongsang.bubble.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.mongsang.bubble.dto.BubblePurchaseResponse;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.support.ConcurrentExecutor;
import com.mongsang.support.ConcurrentExecutor.Outcome;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import com.mongsang.support.TestFixtureInserter;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * "한 방울은 한 사람만" 규칙을 진짜 MySQL과 여러 스레드로 검증한다.
 *
 * <p>이 테스트는 조건부 UPDATE(WHERE status = 'ON_SALE')를 지우면 실패한다. 직접 지워 보고 실패하는 걸 확인해 보면 왜 필요한지
 * 이해하기 쉽다.
 */
@IntegrationTest
class BubblePurchaseConcurrencyTest {

    private static final int PRICE = StarlightPolicy.BUBBLE_PRICE;

    @Autowired
    private BubbleService bubbleService;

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
    @DisplayName("10명이 같은 방울을 동시에 사도 한 명만 성공하고, 별빛은 한 번만 움직인다")
    void onlyOneBuyerWins() throws InterruptedException {
        // given
        long sellerId = fixture.insertMemberWithWallet("seller", 0);
        long bubbleId = fixture.insertBubbleOnSale(sellerId, PRICE);
        List<Long> buyerIds = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            buyerIds.add(fixture.insertMemberWithWallet("buyer" + i, 100));
        }

        // when
        List<Outcome<BubblePurchaseResponse>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> bubbleService.purchase(bubbleId, buyerIds.get(i)));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(outcomes)
                .filteredOn(outcome -> !outcome.isSuccess())
                .allSatisfy(outcome -> assertThat(outcome.error())
                        .isInstanceOf(BusinessException.class)
                        .extracting(e -> ((BusinessException) e).getErrorCode())
                        .isEqualTo(ErrorCode.BUBBLE_ALREADY_SOLD));

        assertThat(fixture.balanceOf(sellerId)).isEqualTo(PRICE);
        Long purchaseId =
                jdbcTemplate.queryForObject("SELECT id FROM purchase WHERE bubble_id = ?", Long.class, bubbleId);
        assertThat(purchaseId)
                .isEqualTo(outcomes.stream()
                        .filter(Outcome::isSuccess)
                        .findFirst()
                        .orElseThrow()
                        .value()
                        .purchaseId());
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM purchase WHERE bubble_id = ?", Integer.class, bubbleId))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM starlight_history WHERE reference_id = ?", Integer.class, bubbleId))
                .isEqualTo(2);
        int totalBuyerBalance = buyerIds.stream().mapToInt(fixture::balanceOf).sum();
        assertThat(totalBuyerBalance).isEqualTo(10 * 100 - PRICE);
    }

    @Test
    @DisplayName("별빛이 부족하면 구매가 취소되고 방울은 다시 판매 중으로 남는다 (트랜잭션 롤백)")
    void rollbackWhenInsufficientStarlight() {
        // given
        long sellerId = fixture.insertMemberWithWallet("seller", 0);
        long buyerId = fixture.insertMemberWithWallet("poor", PRICE - 1);
        long bubbleId = fixture.insertBubbleOnSale(sellerId, PRICE);

        // when
        Throwable thrown = catchThrowable(() -> bubbleService.purchase(bubbleId, buyerId));

        // then
        assertThat(thrown)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INSUFFICIENT_STARLIGHT);
        String status = jdbcTemplate.queryForObject("SELECT status FROM bubble WHERE id = ?", String.class, bubbleId);
        assertThat(status).isEqualTo("ON_SALE");
        assertThat(fixture.balanceOf(sellerId)).isZero();
        assertThat(fixture.balanceOf(buyerId)).isEqualTo(PRICE - 1);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM purchase WHERE bubble_id = ?", Integer.class, bubbleId))
                .isZero();
    }

    @Test
    @DisplayName("A와 B가 서로의 방울을 동시에 사도 데드락 없이 둘 다 성공한다")
    void crossPurchaseWithoutDeadlock() throws InterruptedException {
        // given
        long memberA = fixture.insertMemberWithWallet("memberA", 100);
        long memberB = fixture.insertMemberWithWallet("memberB", 100);
        long bubbleOfA = fixture.insertBubbleOnSale(memberA, PRICE);
        long bubbleOfB = fixture.insertBubbleOnSale(memberB, PRICE);

        // when: A는 B의 방울을, B는 A의 방울을 동시에 산다
        List<Outcome<BubblePurchaseResponse>> outcomes = ConcurrentExecutor.runAtOnce(
                2,
                i -> i == 0
                        ? () -> bubbleService.purchase(bubbleOfB, memberA)
                        : () -> bubbleService.purchase(bubbleOfA, memberB));

        // then
        assertThat(outcomes).allMatch(Outcome::isSuccess);
        assertThat(fixture.balanceOf(memberA)).isEqualTo(100);
        assertThat(fixture.balanceOf(memberB)).isEqualTo(100);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM purchase", Integer.class))
                .isEqualTo(2);
    }
}
