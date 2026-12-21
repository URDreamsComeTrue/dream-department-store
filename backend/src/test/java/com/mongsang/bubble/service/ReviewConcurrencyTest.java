package com.mongsang.bubble.service;

import static org.assertj.core.api.Assertions.assertThat;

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

/** 진짜 MySQL에서 고마운 마음을 동시에 여러 번 보내도 보상이 한 번만 나가는지 확인한다. */
@IntegrationTest
class ReviewConcurrencyTest {

    private static final long BUYER = 1L;
    private static final long SELLER = 2L;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private PurchaseService purchaseService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
        TestMembers.insert(jdbcTemplate, BUYER, SELLER);
    }

    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("같은 꿈에 10번 동시에 보내도 고마운 마음은 하나, 보상은 구매자 +10, 판매자 +10 한 번씩")
    void onlyOnce() throws InterruptedException {
        // given
        long purchaseId = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "꿈", true, "STAR");

        // when
        List<Outcome<Integer>> outcomes = ConcurrentExecutor.runAtOnce(
                10, i -> () -> reviewService.send(BUYER, purchaseId, List.of("LIKED"), "고마워요"));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(outcomes)
                .filteredOn(o -> !o.isSuccess())
                .allSatisfy(o -> assertThat(((BusinessException) o.error()).getErrorCode())
                        .isEqualTo(ErrorCode.REVIEW_ALREADY_SENT));
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM review", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM review_reaction", Integer.class))
                .isEqualTo(1);
        assertThat(TestMembers.balanceOf(jdbcTemplate, BUYER)).isEqualTo(10);
        assertThat(TestMembers.balanceOf(jdbcTemplate, SELLER)).isEqualTo(10);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM starlight_history WHERE reason IN ('REVIEW_SENT', 'REVIEW_RECEIVED')",
                        Integer.class))
                .isEqualTo(2);
    }

    @Test
    @DisplayName("효과가 끝나 조회할 때 별이 되는 꿈에, 보내기와 다른 꿈 효과 적용이 겹쳐도 멈추지 않는다")
    void noDeadlockWithEffect() throws InterruptedException {
        // given: 효과 시간이 지난 꿈 하나와 열어 본 새 꿈 하나
        long expired = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "끝난 꿈", true, "APPLIED");
        jdbcTemplate.update("UPDATE purchase SET effect_until = NOW(6) - INTERVAL 1 HOUR WHERE id = ?", expired);
        long fresh = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "새 꿈", true, "KEPT");

        // when
        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(
                2,
                i -> () -> i == 0
                        ? reviewService.send(BUYER, expired, List.of(), "고마워요")
                        : purchaseService.applyEffect(BUYER, fresh));

        // then: 둘 다 성공 (끝난 효과는 먼저 별이 되고, 새 효과가 걸린다)
        assertThat(outcomes).allMatch(Outcome::isSuccess);
        assertThat(TestMembers.balanceOf(jdbcTemplate, BUYER)).isEqualTo(10);
    }
}
