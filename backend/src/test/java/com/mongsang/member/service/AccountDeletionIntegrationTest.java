package com.mongsang.member.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.bubble.domain.PurchaseReceipt;
import com.mongsang.bubble.service.BubbleService;
import com.mongsang.common.exception.BusinessException;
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
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** 진짜 MySQL에서 탈퇴가 "내 것은 지우고, 건넨 것은 남기는지"와, 탈퇴와 구매가 겹칠 때를 확인한다. */
@IntegrationTest
class AccountDeletionIntegrationTest {

    private static final long ME = 1L;
    private static final long BUYER = 2L;
    private static final long SELLER = 3L;

    @Autowired
    private AccountDeletionService accountDeletionService;

    @Autowired
    private BubbleService bubbleService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
        TestMembers.insert(jdbcTemplate, ME, 100);
        TestMembers.insert(jdbcTemplate, BUYER, 100);
        TestMembers.insert(jdbcTemplate, SELLER, 100);
    }

    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("내 꿈, 진열 중 방울, 내 기록은 지우고, 다른 분이 데려간 꿈과 내가 데려온 꿈은 연결만 끊어 남긴다")
    void withdraw() {
        // given: 보관 중인 꿈, 진열 중인 방울, BUYER가 데려간 내 꿈(고마운 마음 포함), 내가 SELLER에게서 데려온 꿈(별이 됨)
        long keptDream = TestDreams.insertKept(jdbcTemplate, ME, "보관한 꿈");
        long onSale = TestDreams.insertOnSaleBubble(jdbcTemplate, ME, "진열 중인 꿈");
        long given = TestDreams.insertPurchase(jdbcTemplate, BUYER, ME, "건넨 꿈", true, "STAR");
        jdbcTemplate.update("INSERT INTO review (purchase_id, message, created_at) VALUES (?, '고마워요', NOW(6))", given);
        long taken = TestDreams.insertPurchase(jdbcTemplate, ME, SELLER, "데려온 꿈", true, "STAR");
        jdbcTemplate.update(
                "INSERT INTO constellation_star (member_id, purchase_id, tag, mood, created_at)"
                        + " VALUES (?, ?, '인연', '설렘', NOW(6))",
                ME,
                taken);
        jdbcTemplate.update(
                "INSERT INTO nightmare_note (member_id, content, created_at) VALUES (?, '무서운 꿈', NOW(6))", ME);

        // when
        accountDeletionService.withdraw(ME, null);

        // then: 내 것은 사라짐
        assertThat(count("SELECT COUNT(*) FROM member WHERE id = ?", ME)).isZero();
        assertThat(count("SELECT COUNT(*) FROM wallet WHERE member_id = ?", ME)).isZero();
        assertThat(count("SELECT COUNT(*) FROM dream WHERE id = ?", keptDream)).isZero();
        assertThat(count("SELECT COUNT(*) FROM bubble WHERE id = ?", onSale)).isZero();
        assertThat(count("SELECT COUNT(*) FROM constellation_star WHERE member_id = ?", ME))
                .isZero();
        assertThat(count("SELECT COUNT(*) FROM nightmare_note WHERE member_id = ?", ME))
                .isZero();
        // 건넨 꿈은 구매자에게 남고 판매자 연결만 끊김, 고마운 마음도 남음
        assertThat(count(
                        "SELECT COUNT(*) FROM purchase p JOIN bubble b ON b.id = p.bubble_id JOIN dream d ON d.id ="
                                + " b.dream_id WHERE p.id = ? AND p.buyer_id = ? AND p.seller_id IS NULL"
                                + " AND b.seller_id IS NULL AND d.member_id IS NULL AND d.status = 'GIVEN'",
                        given,
                        BUYER))
                .isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM review WHERE purchase_id = ?", given))
                .isEqualTo(1);
        // 내가 데려온 꿈은 판매자 소식으로 남고 구매자 연결만 끊김
        assertThat(count(
                        "SELECT COUNT(*) FROM purchase WHERE id = ? AND buyer_id IS NULL AND seller_id = ?",
                        taken,
                        SELLER))
                .isEqualTo(1);
        // 다른 회원은 그대로
        assertThat(TestMembers.balanceOf(jdbcTemplate, BUYER)).isEqualTo(100);
    }

    @RepeatedTest(10)
    @DisplayName("탈퇴와 내 방울 구매가 동시에 와도 둘 중 하나만 반영되고, 구매가 실패하면 구매자 별빛은 그대로다")
    void withdrawWhilePurchasing() throws InterruptedException {
        long bubbleId = TestDreams.insertOnSaleBubble(jdbcTemplate, ME, "진열 중인 꿈");

        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(2, i -> () -> {
            if (i == 0) {
                accountDeletionService.withdraw(ME, null);
                return "withdrawn";
            }
            PurchaseReceipt receipt = bubbleService.purchase(BUYER, bubbleId, "면접");
            return receipt;
        });

        assertThat(outcomes.get(0).isSuccess()).isTrue();
        assertThat(count("SELECT COUNT(*) FROM member WHERE id = ?", ME)).isZero();
        if (outcomes.get(1).isSuccess()) {
            assertThat(TestMembers.balanceOf(jdbcTemplate, BUYER)).isEqualTo(70);
            assertThat(count("SELECT COUNT(*) FROM purchase WHERE bubble_id = ? AND seller_id IS NULL", bubbleId))
                    .isEqualTo(1);
        } else {
            assertThat(outcomes.get(1).error()).isInstanceOf(BusinessException.class);
            assertThat(TestMembers.balanceOf(jdbcTemplate, BUYER)).isEqualTo(100);
            assertThat(count("SELECT COUNT(*) FROM purchase")).isZero();
        }
    }

    private int count(String sql, Object... args) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return value == null ? 0 : value;
    }

    @Test
    @DisplayName("같은 회원의 탈퇴가 동시에 두 번 와도 한 번만 처리되고 나머지는 401")
    void doubleWithdraw() throws InterruptedException {
        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(2, i -> () -> {
            accountDeletionService.withdraw(ME, null);
            return "ok";
        });

        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(count("SELECT COUNT(*) FROM member")).isEqualTo(2);
    }
}
