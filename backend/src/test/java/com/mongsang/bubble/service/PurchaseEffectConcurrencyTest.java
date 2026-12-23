package com.mongsang.bubble.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.mongsang.bubble.domain.StarRelease;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.support.ConcurrentExecutor;
import com.mongsang.support.ConcurrentExecutor.Outcome;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import com.mongsang.support.TestDreams;
import com.mongsang.support.TestMembers;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** 진짜 MySQL에서 꿈 효과와 별 되기를 동시에 보내도 규칙이 지켜지는지 확인한다. */
@IntegrationTest
class PurchaseEffectConcurrencyTest {

    private static final long BUYER = 1L;
    private static final long SELLER = 2L;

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
    @DisplayName("열어 본 꿈 5개를 동시에 적용하면 모두 성공하지만 효과 중인 꿈은 마지막 하나뿐이다")
    void onlyOneEffect() throws InterruptedException {
        // given
        long[] ids = insertPurchases("KEPT");

        // when
        List<Outcome<LocalDateTime>> outcomes =
                ConcurrentExecutor.runAtOnce(5, i -> () -> purchaseService.applyEffect(BUYER, ids[i]));

        // then
        assertThat(outcomes).allMatch(Outcome::isSuccess);
        assertThat(count("status = 'APPLIED'")).isEqualTo(1);
        assertThat(count("status = 'KEPT' AND effect_until IS NOT NULL")).isEqualTo(4);
    }

    @Test
    @DisplayName("같은 꿈을 동시에 10번 적용해도 끝나는 시각은 처음 정한 하나다")
    void sameDreamKeepsFirstDeadline() throws InterruptedException {
        // given
        long id = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "꿈", true, "KEPT");

        // when
        List<Outcome<LocalDateTime>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> purchaseService.applyEffect(BUYER, id));

        // then
        assertThat(outcomes).allMatch(Outcome::isSuccess);
        LocalDateTime saved = purchaseService.getMine(BUYER, id).effectUntil();
        assertThat(outcomes).allSatisfy(o -> assertThat(o.value()).isCloseTo(saved, within(1, ChronoUnit.MILLIS)));
    }

    @Test
    @DisplayName("24시간이 끝난 꿈 5개(적용이 풀린 꿈 포함)를 동시에 조회해도 별은 꿈마다 하나씩 생긴다")
    void manyExpired() throws InterruptedException {
        // given
        long[] ids = insertPurchases("KEPT");
        jdbcTemplate.update("UPDATE purchase SET effect_until = NOW(6) - INTERVAL 1 HOUR");
        jdbcTemplate.update("UPDATE purchase SET status = 'APPLIED' WHERE id = ?", ids[4]);

        // when: 마이페이지처럼 목록과 프로필 효과를 함께 조회
        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(
                10, i -> () -> i % 2 == 0 ? purchaseService.findMine(BUYER) : purchaseService.findActiveEffect(BUYER));

        // then
        assertThat(outcomes).allMatch(Outcome::isSuccess);
        assertThat(count("status = 'STAR'")).isEqualTo(5);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM constellation_star", Integer.class))
                .isEqualTo(5);
    }

    @Test
    @DisplayName("같은 꿈을 동시에 10번 별로 놓아주거나 조회가 겹쳐도 별은 하나만 생긴다")
    void onlyOneStar() throws InterruptedException {
        // given: 효과 시간이 이미 지난 꿈
        long id = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "꿈", true, "APPLIED");
        jdbcTemplate.update("UPDATE purchase SET effect_until = NOW(6) - INTERVAL 1 HOUR WHERE id = ?", id);

        // when: 놓아주기 5번과 목록 조회(자동으로 별이 됨) 5번을 동시에
        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(10, i -> () -> {
            if (i % 2 == 0) {
                StarRelease release = purchaseService.release(BUYER, id);
                return release;
            }
            return purchaseService.findMine(BUYER);
        });

        // then
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM constellation_star", Integer.class))
                .isEqualTo(1);
        assertThat(outcomes)
                .filteredOn(o -> !o.isSuccess())
                .allSatisfy(o -> assertThat(((BusinessException) o.error()).getErrorCode())
                        .isEqualTo(ErrorCode.EFFECT_NOT_ACTIVE));
    }

    private long[] insertPurchases(String status) {
        long[] ids = new long[5];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "꿈 " + i, true, status);
        }
        return ids;
    }

    private Integer count(String condition) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM purchase WHERE " + condition, Integer.class);
    }
}
