package com.mongsang.auction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.auction.domain.AuctionListing;
import com.mongsang.auction.domain.BidResult;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.bubble.service.BubbleService;
import com.mongsang.bubble.service.PurchaseService;
import com.mongsang.common.config.ClockConfig;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.member.service.AccountDeletionService;
import com.mongsang.support.ConcurrentExecutor;
import com.mongsang.support.ConcurrentExecutor.Outcome;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import com.mongsang.support.TestDreams;
import com.mongsang.support.TestMembers;
import java.time.LocalDateTime;
import java.util.List;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** 진짜 MySQL에서 입찰(예치와 환불), 마감, 내리기, 탈퇴가 겹쳐도 별빛이 어긋나지 않는지 확인한다. */
@IntegrationTest
class AuctionBidIntegrationTest {

    private static final long SELLER = 100L;
    private static final int START_PRICE = 80;

    @Autowired
    private AuctionService auctionService;

    @Autowired
    private BidService bidService;

    @Autowired
    private AuctionSettlementService auctionSettlementService;

    @Autowired
    private AccountDeletionService accountDeletionService;

    @Autowired
    private BubbleService bubbleService;

    @Autowired
    private PurchaseService purchaseService;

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
    @DisplayName("입찰하면 바로 빠지고, 더 높은 입찰이 나오면 전액 돌려받으며, 마감되면 판매자가 낙찰금 전액을 받는다")
    void depositRefundAndSettle() {
        // given
        TestMembers.insert(jdbcTemplate, 1L, 100);
        TestMembers.insert(jdbcTemplate, 2L, 200);
        long auctionId = open("별이 쏟아지는 꿈");

        // when, then: 첫 입찰은 시작가 그대로
        BidResult first = bidService.bid(1L, auctionId, START_PRICE);
        assertThat(first.balance()).isEqualTo(20);
        assertThat(first.auction().getBidCount()).isEqualTo(1);

        BidResult second = bidService.bid(2L, auctionId, 150);
        assertThat(second.balance()).isEqualTo(50);
        assertThat(second.auction().minimumNextBid()).isEqualTo(160);
        assertThat(balance(1L)).isEqualTo(100);

        assertThat(auctionSettlementService.settle(auctionId)).as("마감 전").isFalse();
        endNow(auctionId);
        assertThat(auctionSettlementService.findDueIds()).containsExactly(auctionId);
        assertThat(auctionSettlementService.settle(auctionId)).isTrue();

        assertThat(balance(SELLER)).isEqualTo(150);
        assertThat(balance(2L)).isEqualTo(50);
        assertThat(count("SELECT COUNT(*) FROM bid")).isEqualTo(2);
        assertHistoryMatchesBalances(300);
        assertThat(text("SELECT status FROM dream")).isEqualTo("GIVEN");

        // 낙찰자는 데려온 꿈에서 봉인을 열 수 있고, 진열장 목록에는 나오지 않는다
        List<PurchaseView> purchases = purchaseService.findMine(2L);
        assertThat(purchases).hasSize(1);
        assertThat(purchases.getFirst().fromAuction()).isTrue();
        assertThat(purchaseService.getDetail(2L, purchases.getFirst().id()).content())
                .isEqualTo("별이 쏟아지는 꿈");
        assertThat(bubbleService.findShowcase(2L, null, 0, 10).bubbles()).isEmpty();
        assertThat(auctionService.getBoard().ended()).hasSize(1);
    }

    @Test
    @DisplayName("규칙에 맞지 않는 입찰은 거절되고 별빛과 최고가가 그대로다")
    void rejectedBids() {
        TestMembers.insert(jdbcTemplate, 1L, 100);
        TestMembers.insert(jdbcTemplate, 2L, 89);
        long auctionId = open("거절되는 꿈");

        assertError(() -> bidService.bid(1L, auctionId, START_PRICE - 1), ErrorCode.BID_TOO_LOW);
        assertError(() -> bidService.bid(SELLER, auctionId, 100), ErrorCode.OWN_AUCTION_NOT_BIDDABLE);
        assertError(() -> bidService.bid(1L, 9999L, 100), ErrorCode.AUCTION_NOT_FOUND);
        bidService.bid(1L, auctionId, START_PRICE);
        assertError(() -> bidService.bid(1L, auctionId, 100), ErrorCode.ALREADY_HIGHEST_BIDDER);
        assertError(() -> bidService.bid(2L, auctionId, 89), ErrorCode.BID_TOO_LOW);
        assertError(() -> bidService.bid(2L, auctionId, 90), ErrorCode.INSUFFICIENT_STARLIGHT);
        assertError(() -> auctionService.cancel(SELLER, auctionId), ErrorCode.AUCTION_HAS_BID);
        endNow(auctionId);
        assertError(() -> bidService.bid(2L, auctionId, 90), ErrorCode.AUCTION_CLOSED);

        assertThat(balance(1L)).isEqualTo(20);
        assertThat(balance(2L)).isEqualTo(89);
        assertThat(count("SELECT highest_bid FROM auction")).isEqualTo(START_PRICE);
    }

    @Test
    @DisplayName("입찰이 없으면 유찰되어 꿈이 보관함으로 돌아가고 다시 올릴 수 있다")
    void unsold() {
        long auctionId = open("유찰되는 꿈");
        endNow(auctionId);

        auctionSettlementService.settle(auctionId);

        assertThat(text("SELECT status FROM auction")).isEqualTo("UNSOLD");
        assertThat(text("SELECT status FROM dream")).isEqualTo("KEPT");
        long dreamId = count("SELECT id FROM dream");
        assertThat(auctionService
                        .open(SELLER, new AuctionListing(dreamId, null, null))
                        .getId())
                .isNotEqualTo(auctionId);
    }

    @Test
    @DisplayName("10명이 같은 금액으로 동시에 입찰하면 1명만 성공하고 그 1명의 별빛만 맡겨진다")
    void sameAmountAtOnce() throws InterruptedException {
        long auctionId = open("모두가 원하는 꿈");
        for (long member = 1; member <= 10; member++) {
            TestMembers.insert(jdbcTemplate, member, 100);
        }

        List<Outcome<BidResult>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> bidService.bid(i + 1L, auctionId, START_PRICE));

        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertOnlyErrors(outcomes, ErrorCode.BID_TOO_LOW);
        assertThat(count("SELECT SUM(balance) FROM wallet")).isEqualTo(1000 - START_PRICE);
    }

    @RepeatedTest(10)
    @DisplayName("여러 명이 두 경매에 서로 엇갈려 입찰해도 데드락 없이, 지갑 합계 + 맡긴 입찰금이 처음과 같다")
    void crossBidding() throws InterruptedException {
        long[] auctions = {open("엇갈린 꿈 1"), open("엇갈린 꿈 2")};
        for (long member = 1; member <= 4; member++) {
            TestMembers.insert(jdbcTemplate, member, 1000);
        }

        List<Outcome<BidResult>> outcomes = ConcurrentExecutor.runAtOnce(
                16, i -> () -> bidService.bid(i % 4 + 1L, auctions[(i / 4 + i) % 2], START_PRICE + i * 10));

        assertOnlyErrors(outcomes, ErrorCode.BID_TOO_LOW, ErrorCode.ALREADY_HIGHEST_BIDDER);
        assertThat(
                        count(
                                "SELECT (SELECT SUM(balance) FROM wallet) + (SELECT SUM(COALESCE(highest_bid, 0)) FROM auction)"))
                .isEqualTo(4000);
        assertThat(count("SELECT SUM(bid_count) FROM auction")).isEqualTo(count("SELECT COUNT(*) FROM bid"));
    }

    @Test
    @DisplayName("같은 경매를 동시에 여러 번 정리해도 낙찰금은 한 번만 지급된다")
    void settleOnce() throws InterruptedException {
        TestMembers.insert(jdbcTemplate, 1L, 100);
        long auctionId = open("한 번만 정리되는 꿈");
        bidService.bid(1L, auctionId, 100);
        endNow(auctionId);

        List<Outcome<Boolean>> outcomes =
                ConcurrentExecutor.runAtOnce(5, i -> () -> auctionSettlementService.settle(auctionId));

        assertThat(outcomes).allMatch(Outcome::isSuccess);
        assertThat(outcomes).filteredOn(Outcome::value).hasSize(1);
        assertThat(balance(SELLER)).isEqualTo(100);
        assertThat(count("SELECT COUNT(*) FROM purchase")).isEqualTo(1);
    }

    @RepeatedTest(10)
    @DisplayName("입찰과 내리기가 동시에 오면 하나만 성공한다")
    void bidVersusCancel() throws InterruptedException {
        TestMembers.insert(jdbcTemplate, 1L, 100);
        long auctionId = open("겨루는 꿈");

        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(2, i -> () -> {
            if (i == 0) {
                return bidService.bid(1L, auctionId, START_PRICE);
            }
            auctionService.cancel(SELLER, auctionId);
            return "canceled";
        });

        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertOnlyErrors(outcomes, ErrorCode.AUCTION_CLOSED, ErrorCode.AUCTION_HAS_BID);
        boolean bidWon = outcomes.getFirst().isSuccess();
        assertThat(balance(1L)).isEqualTo(bidWon ? 20 : 100);
        assertThat(text("SELECT status FROM dream")).isEqualTo(bidWon ? "AUCTIONED" : "KEPT");
    }

    @Test
    @DisplayName("입찰이 걸린 경매가 있으면 판매자도 최고 입찰자도 탈퇴할 수 없고, 밀려난 사람은 탈퇴할 수 있다")
    void leaveBlockedWhileBidding() {
        TestMembers.insert(jdbcTemplate, 1L, 100);
        TestMembers.insert(jdbcTemplate, 2L, 100);
        long auctionId = open("탈퇴를 막는 꿈");
        bidService.bid(1L, auctionId, START_PRICE);
        bidService.bid(2L, auctionId, 90);

        assertError(() -> accountDeletionService.withdraw(SELLER, null), ErrorCode.AUCTION_IN_PROGRESS);
        assertError(() -> accountDeletionService.withdraw(2L, null), ErrorCode.AUCTION_IN_PROGRESS);
        accountDeletionService.withdraw(1L, null);

        endNow(auctionId);
        auctionSettlementService.settle(auctionId);
        accountDeletionService.withdraw(SELLER, null);

        // 판매자가 떠나도 낙찰자는 꿈을 계속 읽는다
        long purchaseId = purchaseService.findMine(2L).getFirst().id();
        assertThat(purchaseService.getDetail(2L, purchaseId).content()).isEqualTo("탈퇴를 막는 꿈");
        accountDeletionService.withdraw(2L, null);
        assertThat(count("SELECT COUNT(*) FROM member")).isZero();
    }

    @Test
    @DisplayName("입찰이 없는 경매만 있으면 탈퇴하면서 경매와 꿈이 함께 지워진다")
    void leaveWithoutBids() {
        open("함께 지워지는 꿈");

        accountDeletionService.withdraw(SELLER, null);

        assertThat(count("SELECT COUNT(*) FROM auction")).isZero();
        assertThat(count("SELECT COUNT(*) FROM dream")).isZero();
    }

    @RepeatedTest(10)
    @DisplayName("탈퇴와 그 회원의 입찰이 동시에 와도 탈퇴한 회원이 최고 입찰자로 남지 않는다")
    void leaveVersusOwnBid() throws InterruptedException {
        TestMembers.insert(jdbcTemplate, 1L, 100);
        long auctionId = open("떠나는 사람이 노린 꿈");

        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(2, i -> () -> {
            if (i == 0) {
                accountDeletionService.withdraw(1L, null);
                return "left";
            }
            return bidService.bid(1L, auctionId, START_PRICE);
        });

        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        boolean left = outcomes.getFirst().isSuccess();
        assertThat(count("SELECT COUNT(*) FROM member WHERE id = 1")).isEqualTo(left ? 0 : 1);
        assertThat(count("SELECT bid_count FROM auction")).isEqualTo(left ? 0 : 1);
    }

    @RepeatedTest(10)
    @DisplayName("판매자 탈퇴와 다른 회원의 입찰이 동시에 오면 하나만 성공하고 맡긴 별빛이 사라지지 않는다")
    void sellerLeaveVersusBid() throws InterruptedException {
        TestMembers.insert(jdbcTemplate, 1L, 100);
        long auctionId = open("판매자가 떠나는 꿈");

        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(2, i -> () -> {
            if (i == 0) {
                accountDeletionService.withdraw(SELLER, null);
                return "left";
            }
            return bidService.bid(1L, auctionId, START_PRICE);
        });

        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertOnlyErrors(
                outcomes, ErrorCode.AUCTION_IN_PROGRESS, ErrorCode.AUCTION_CLOSED, ErrorCode.AUCTION_NOT_FOUND);
        assertThat(balance(1L)).isEqualTo(outcomes.getFirst().isSuccess() ? 100 : 20);
    }

    @RepeatedTest(10)
    @DisplayName("판매자 탈퇴와 마감이 동시에 와도 데드락이 없고, 낙찰자는 꿈을 받는다")
    void sellerLeaveVersusSettle() throws InterruptedException {
        TestMembers.insert(jdbcTemplate, 1L, 100);
        long auctionId = open("마감되는 꿈");
        bidService.bid(1L, auctionId, START_PRICE);
        endNow(auctionId);

        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(2, i -> () -> {
            if (i == 0) {
                accountDeletionService.withdraw(SELLER, null);
                return "left";
            }
            return auctionSettlementService.settle(auctionId);
        });

        assertThat(outcomes.get(1).isSuccess()).isTrue();
        assertOnlyErrors(outcomes, ErrorCode.AUCTION_IN_PROGRESS);
        assertThat(purchaseService.findMine(1L)).hasSize(1);
    }

    private long open(String content) {
        long dreamId = TestDreams.insertKept(jdbcTemplate, SELLER, content);
        return auctionService
                .open(SELLER, new AuctionListing(dreamId, null, null))
                .getId();
    }

    /** 마감 시각을 방금 전으로 옮긴다 */
    private void endNow(long auctionId) {
        jdbcTemplate.update(
                "UPDATE auction SET ends_at = ? WHERE id = ?",
                LocalDateTime.now(ClockConfig.SERVICE_ZONE).minusSeconds(1),
                auctionId);
    }

    /** 처음 준 별빛 합계 + 내역 합계 = 지금 지갑 합계 */
    private void assertHistoryMatchesBalances(int initialTotal) {
        assertThat(count("SELECT SUM(balance) FROM wallet"))
                .isEqualTo(initialTotal + count("SELECT SUM(amount) FROM starlight_history"));
    }

    private static void assertError(ThrowingCallable call, ErrorCode expected) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }

    private static void assertOnlyErrors(List<? extends Outcome<?>> outcomes, ErrorCode... allowed) {
        for (Outcome<?> outcome : outcomes) {
            if (!outcome.isSuccess()) {
                assertThat(outcome.error()).isInstanceOf(BusinessException.class);
                assertThat(((BusinessException) outcome.error()).getErrorCode()).isIn((Object[]) allowed);
            }
        }
    }

    private int balance(long memberId) {
        return TestMembers.balanceOf(jdbcTemplate, memberId);
    }

    private int count(String sql) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }

    private String text(String sql) {
        return jdbcTemplate.queryForObject(sql, String.class);
    }
}
