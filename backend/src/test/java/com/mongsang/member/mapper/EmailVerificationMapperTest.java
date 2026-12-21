package com.mongsang.member.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.member.domain.EmailVerification;
import com.mongsang.member.domain.VerificationPurpose;
import com.mongsang.support.MapperTest;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;

@MapperTest
class EmailVerificationMapperTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final String EMAIL = "dreamer@example.com";
    private static final String CODE = "a".repeat(64);
    private static final String TOKEN = "b".repeat(64);

    @Autowired
    private EmailVerificationMapper mapper;

    @Test
    @DisplayName("이메일+까닭마다 한 행이고, 1분이 지나야 새 번호로 바꿀 수 있다")
    void insertAndRenew() {
        mapper.insert(EMAIL, VerificationPurpose.SIGNUP, CODE, NOW.plusMinutes(10), NOW);
        mapper.insert(EMAIL, VerificationPurpose.RECOVER, CODE, NOW.plusMinutes(10), NOW);
        assertThatThrownBy(() -> mapper.insert(EMAIL, VerificationPurpose.SIGNUP, CODE, NOW, NOW))
                .isInstanceOf(DuplicateKeyException.class);

        String newCode = "c".repeat(64);
        LocalDateTime later = NOW.plusSeconds(30);
        assertThat(mapper.renewCode(EMAIL, VerificationPurpose.SIGNUP, newCode, later, later, later.minusSeconds(60)))
                .isZero();
        LocalDateTime enough = NOW.plusSeconds(61);
        assertThat(mapper.renewCode(
                        EMAIL, VerificationPurpose.SIGNUP, newCode, enough, enough, enough.minusSeconds(60)))
                .isEqualTo(1);
        assertThat(mapper.findByEmailAndPurpose(EMAIL, VerificationPurpose.SIGNUP))
                .get()
                .extracting(EmailVerification::codeHash, EmailVerification::attempts)
                .containsExactly(newCode, 0);
    }

    @Test
    @DisplayName("확인 횟수는 5번까지만, 번호가 살아 있을 때만 늘어난다")
    void countAttempt() {
        mapper.insert(EMAIL, VerificationPurpose.SIGNUP, CODE, NOW.plusMinutes(10), NOW);
        long id = mapper.findByEmailAndPurpose(EMAIL, VerificationPurpose.SIGNUP)
                .orElseThrow()
                .id();

        for (int i = 0; i < 5; i++) {
            assertThat(mapper.countAttempt(id, 5, NOW)).isEqualTo(1);
        }
        assertThat(mapper.countAttempt(id, 5, NOW)).isZero();
        assertThat(mapper.countAttempt(id, 10, NOW.plusMinutes(11))).isZero();
    }

    @Test
    @DisplayName("표는 번호가 그대로일 때 한 번만 발급되고, 한 번만 쓸 수 있다")
    void issueAndConsumeToken() {
        mapper.insert(EMAIL, VerificationPurpose.SIGNUP, CODE, NOW.plusMinutes(10), NOW);
        long id = mapper.findByEmailAndPurpose(EMAIL, VerificationPurpose.SIGNUP)
                .orElseThrow()
                .id();

        assertThat(mapper.issueToken(id, CODE, TOKEN, NOW.plusMinutes(30))).isEqualTo(1);
        assertThat(mapper.issueToken(id, CODE, "d".repeat(64), NOW.plusMinutes(30)))
                .isZero();
        assertThat(mapper.findByToken(TOKEN, VerificationPurpose.RECOVER, NOW)).isEmpty();
        assertThat(mapper.findByToken(TOKEN, VerificationPurpose.SIGNUP, NOW.plusMinutes(31)))
                .isEmpty();
        assertThat(mapper.findByToken(TOKEN, VerificationPurpose.SIGNUP, NOW))
                .get()
                .extracting(EmailVerification::email)
                .isEqualTo(EMAIL);

        assertThat(mapper.deleteByIdAndToken(id, TOKEN)).isEqualTo(1);
        assertThat(mapper.deleteByIdAndToken(id, TOKEN)).isZero();
    }
}
