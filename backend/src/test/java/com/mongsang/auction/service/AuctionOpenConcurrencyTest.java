package com.mongsang.auction.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.auction.domain.AuctionListing;
import com.mongsang.bubble.domain.BubbleListing;
import com.mongsang.bubble.service.BubbleService;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.dream.domain.DreamTag;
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

/** 진짜 MySQL에서 같은 꿈을 경매와 진열장에 동시에 올려도 한 곳에만 올라가는지 확인한다. */
@IntegrationTest
class AuctionOpenConcurrencyTest {

    private static final long SELLER = 1L;

    @Autowired
    private AuctionService auctionService;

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
    @DisplayName("같은 꿈을 경매와 진열장에 동시에 여러 번 올려도 한 번만 성공한다")
    void oneDreamInOnePlace() throws InterruptedException {
        // given
        long dreamId = TestDreams.insertKept(jdbcTemplate, SELLER, "겨루는 꿈");

        // when
        List<Outcome<Object>> outcomes = ConcurrentExecutor.runAtOnce(
                10,
                i -> () -> i % 2 == 0
                        ? auctionService.open(SELLER, new AuctionListing(dreamId, null, null))
                        : bubbleService.list(
                                SELLER, new BubbleListing(dreamId, null, null, DreamTag.RELATIONSHIP, "")));

        // then
        assertThat(outcomes).filteredOn(Outcome::isSuccess).hasSize(1);
        assertThat(outcomes)
                .filteredOn(outcome -> !outcome.isSuccess())
                .allSatisfy(outcome -> assertThat(((BusinessException) outcome.error()).getErrorCode())
                        .isEqualTo(ErrorCode.DREAM_ALREADY_LISTED));
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT (SELECT COUNT(*) FROM auction) + (SELECT COUNT(*) FROM bubble)", Integer.class))
                .isEqualTo(1);
    }
}
