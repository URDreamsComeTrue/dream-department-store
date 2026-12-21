package com.mongsang.member.mapper;

import com.mongsang.member.domain.EmailVerification;
import com.mongsang.member.domain.VerificationPurpose;
import java.time.LocalDateTime;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface EmailVerificationMapper {

    /** 처음 보내는 이메일+까닭이면 행을 만든다. 이미 있으면 UNIQUE(email, purpose)에 걸린다 */
    void insert(
            @Param("email") String email,
            @Param("purpose") VerificationPurpose purpose,
            @Param("codeHash") String codeHash,
            @Param("codeExpiresAt") LocalDateTime codeExpiresAt,
            @Param("now") LocalDateTime now);

    /**
     * 새 인증번호로 바꾼다. 마지막으로 보낸 시각이 resendAfter 이전일 때만 바뀐다 (너무 자주 보내기 방지).
     *
     * @return 바뀐 행 수. 0이면 행이 없거나 아직 기다려야 한다
     */
    int renewCode(
            @Param("email") String email,
            @Param("purpose") VerificationPurpose purpose,
            @Param("codeHash") String codeHash,
            @Param("codeExpiresAt") LocalDateTime codeExpiresAt,
            @Param("now") LocalDateTime now,
            @Param("resendAfter") LocalDateTime resendAfter);

    Optional<EmailVerification> findByEmailAndPurpose(
            @Param("email") String email, @Param("purpose") VerificationPurpose purpose);

    /**
     * 확인 횟수를 하나 늘린다. 인증번호가 살아 있고 횟수가 남았을 때만 늘어서, 동시에 많이 보내도 maxAttempts번까지만 맞혀 볼 수 있다.
     *
     * @return 바뀐 행 수. 0이면 더 맞혀 볼 수 없다
     */
    int countAttempt(@Param("id") long id, @Param("maxAttempts") int maxAttempts, @Param("now") LocalDateTime now);

    /** 맞힌 인증번호를 지우고 표를 발급한다. 같은 번호로 표가 두 번 나가지 않게 인증번호가 그대로일 때만 바뀐다 */
    int issueToken(
            @Param("id") long id,
            @Param("codeHash") String codeHash,
            @Param("tokenHash") String tokenHash,
            @Param("tokenExpiresAt") LocalDateTime tokenExpiresAt);

    /** 표로 아직 유효한 인증을 찾는다 */
    Optional<EmailVerification> findByToken(
            @Param("tokenHash") String tokenHash,
            @Param("purpose") VerificationPurpose purpose,
            @Param("now") LocalDateTime now);

    /** 표를 쓰고 행을 지운다. 동시에 두 번 써도 한 번만 1행이다 */
    int deleteByIdAndToken(@Param("id") long id, @Param("tokenHash") String tokenHash);

    /** 탈퇴: 그 이메일로 진행 중이던 인증을 지운다 */
    int deleteByEmail(@Param("email") String email);
}
