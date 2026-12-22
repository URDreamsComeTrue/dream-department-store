package com.mongsang.dream.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.dream.domain.DreamKeepResult;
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

/** 진짜 MySQL에서 같은 꿈 보관을 동시에 보내, 한 건만 생기는지 확인한다. */
@IntegrationTest
class DreamKeepConcurrencyTest {

    private static final String CONTENT = "문이 열리는 꿈을 꿨어요";
    private static final DreamClassification GOOD =
            new DreamClassification(Fortune.GOOD, DreamTag.SUCCESS, "설렘", "좋은 꿈이에요.", "fake", 85);

    @Autowired
    private DreamService dreamService;

    @Autowired
    private ClassificationTokenCodec classificationTokenCodec;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /** 보관은 AI를 부르지 않지만, 앱을 띄울 때 진짜 AI 클라이언트가 쓰이지 않도록 가짜로 둔다. */
    @MockitoBean
    private DreamClassifier dreamClassifier;

    @BeforeEach
    void setUp() {
        new DatabaseCleaner(jdbcTemplate).clean();
        TestMembers.insert(jdbcTemplate, 1L);
    }

    @AfterEach
    void tearDown() {
        new DatabaseCleaner(jdbcTemplate).clean();
    }

    @Test
    @DisplayName("같은 회원이 같은 꿈을 동시에 10번 보관해도 1건만 생기고, 모두 같은 꿈을 돌려받는다")
    void keepSameDreamConcurrently() throws InterruptedException {
        // given
        String token = classificationTokenCodec.issue(CONTENT, GOOD);

        // when
        List<Outcome<DreamKeepResult>> outcomes =
                ConcurrentExecutor.runAtOnce(10, i -> () -> dreamService.keep(1L, CONTENT, token));

        // then
        assertThat(outcomes).allMatch(Outcome::isSuccess);
        assertThat(outcomes).filteredOn(o -> o.value().created()).hasSize(1);
        assertThat(outcomes)
                .extracting(o -> o.value().dream().getId())
                .containsOnly(outcomes.getFirst().value().dream().getId());
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM dream", Integer.class))
                .isEqualTo(1);
    }
}
