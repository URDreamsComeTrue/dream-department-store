package com.mongsang.member.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.dream.classifier.DreamClassifier;
import com.mongsang.member.oauth.SocialProfile;
import com.mongsang.member.oauth.SocialProvider;
import com.mongsang.support.ConcurrentExecutor;
import com.mongsang.support.ConcurrentExecutor.Outcome;
import com.mongsang.support.DatabaseCleaner;
import com.mongsang.support.IntegrationTest;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** 진짜 MySQL에서 같은 사람이 동시에 처음 소셜 로그인해도 회원이 하나만 생기는지 확인한다. */
@IntegrationTest
class SocialLoginConcurrencyTest {

    @Autowired
    private SocialLoginService socialLoginService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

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
    @DisplayName("같은 구글 계정으로 5번 동시에 처음 로그인해도 회원, 지갑, 가입 선물은 하나씩이고 모두 같은 회원이 된다")
    void onlyOneMember() throws InterruptedException {
        SocialProfile profile = new SocialProfile(SocialProvider.GOOGLE, "g-1", "d@gmail.com", true, "별지기");

        List<Outcome<Long>> outcomes =
                ConcurrentExecutor.runAtOnce(5, i -> () -> socialLoginService.loginOrSignup(profile));

        assertThat(outcomes).allMatch(Outcome::isSuccess);
        assertThat(outcomes.stream().map(Outcome::value).distinct()).hasSize(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM member", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM wallet", Integer.class))
                .isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("SELECT balance FROM wallet", Integer.class))
                .isEqualTo(100);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM social_account", Integer.class))
                .isEqualTo(1);
    }
}
