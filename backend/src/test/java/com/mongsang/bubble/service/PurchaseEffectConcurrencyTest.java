package com.mongsang.bubble.service;

import static org.assertj.core.api.Assertions.assertThat;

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
    @DisplayName("열어 본 꿈 5개를 동시에 적용해도 효과는 하나만 걸린다")
    void onlyOneEffect() throws InterruptedException {
        // given
        long[] ids = new long[5];
        for (int i = 0; i < 5; i++) {
            ids[i] = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "꿈 " + i, true, "KEPT");
        }

        // when
        List<Outcome<LocalDateTime>> outcomes =
                ConcurrentExecutor.runAtOnce(5, i -> () -> purchaseService.applyEffect(BUYER, ids[i]));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(outcomes)
                .filteredOn(o -> !o.isSuccess())
                .allSatisfy(o -> assertThat(((BusinessException) o.error()).getErrorCode())
                        .isEqualTo(ErrorCode.OTHER_EFFECT_ACTIVE));
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM purchase WHERE status = 'APPLIED'", Integer.class))
                .isEqualTo(1);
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
}
