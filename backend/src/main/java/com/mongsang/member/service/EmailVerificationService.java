package com.mongsang.member.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.MemberPolicy;
import com.mongsang.member.domain.EmailVerification;
import com.mongsang.member.domain.VerificationPurpose;
import com.mongsang.member.mail.VerificationMailer;
import com.mongsang.member.mapper.EmailVerificationMapper;
import com.mongsang.member.mapper.MemberMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 이메일 인증 (F03, F06, F07).
 *
 * <ol>
 *   <li>인증번호 보내기: 6자리 번호를 메일로 보낸다. 같은 이메일은 1분에 한 번
 *   <li>인증번호 확인: 맞히면 표(verificationToken)를 준다. 틀릴 수 있는 횟수는 5번
 *   <li>표 쓰기: 가입, 아이디 찾기, 비밀번호 재설정이 표를 한 번 쓰고 버린다
 * </ol>
 *
 * <p>인증번호와 표는 SHA-256 해시만 DB에 둔다. 여러 요청이 동시에 와도 규칙이 지켜지도록 모든 변경은 조건부 UPDATE/DELETE 한 문장이다.
 */
@Service
public class EmailVerificationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final int TOKEN_BYTES = 32;

    private final EmailVerificationMapper emailVerificationMapper;
    private final MemberMapper memberMapper;
    private final VerificationMailer verificationMailer;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public EmailVerificationService(
            EmailVerificationMapper emailVerificationMapper,
            MemberMapper memberMapper,
            VerificationMailer verificationMailer,
            Clock clock) {
        this.emailVerificationMapper = emailVerificationMapper;
        this.memberMapper = memberMapper;
        this.verificationMailer = verificationMailer;
        this.clock = clock;
    }

    /** 앞뒤 공백을 빼고 소문자로 바꾼 이메일. 형식이 틀리면 400 */
    public static String normalizeEmail(String email) {
        String normalized = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        if (normalized.length() > MemberPolicy.EMAIL_MAX_LENGTH
                || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return normalized;
    }

    /**
     * 인증번호를 메일로 보낸다. 계정 찾기는 가입된 이메일일 때만 보낸다(없으면 404 A005). 1분 안에 다시 요청하면 429(A007).
     */
    public void request(String rawEmail, VerificationPurpose purpose) {
        String email = normalizeEmail(rawEmail);
        if (purpose == VerificationPurpose.RECOVER
                && memberMapper.findByEmail(email).isEmpty()) {
            throw new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND);
        }
        String code = "%06d".formatted(random.nextInt(1_000_000));
        LocalDateTime now = now();
        LocalDateTime expiresAt = now.plus(MemberPolicy.VERIFICATION_CODE_TTL);
        String codeHash = sha256(code);
        int renewed = emailVerificationMapper.renewCode(
                email, purpose, codeHash, expiresAt, now, now.minus(MemberPolicy.VERIFICATION_RESEND_COOLDOWN));
        if (renewed == 0) {
            try {
                emailVerificationMapper.insert(email, purpose, codeHash, expiresAt, now);
            } catch (DuplicateKeyException e) {
                // 행이 있는데 바뀌지 않았다 = 아직 기다려야 한다 (또는 같은 순간 다른 요청이 먼저 넣었다)
                throw new BusinessException(ErrorCode.VERIFICATION_TOO_SOON);
            }
        }
        verificationMailer.send(email, purpose, code);
    }

    /** 인증번호를 확인하고 표를 준다. 틀렸거나, 시간이 지났거나, 5번을 넘겼으면 400(A003) */
    public String confirm(String rawEmail, VerificationPurpose purpose, String code) {
        String email = normalizeEmail(rawEmail);
        EmailVerification verification = emailVerificationMapper
                .findByEmailAndPurpose(email, purpose)
                .orElseThrow(() -> new BusinessException(ErrorCode.VERIFICATION_CODE_MISMATCH));
        LocalDateTime now = now();
        // 먼저 횟수를 센다. 세는 UPDATE가 조건부라서 동시에 많이 보내도 5번까지만 맞혀 볼 수 있다.
        if (emailVerificationMapper.countAttempt(verification.id(), MemberPolicy.VERIFICATION_MAX_ATTEMPTS, now) == 0) {
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_MISMATCH);
        }
        String submitted = code == null ? "" : code.strip();
        if (verification.codeHash() == null || !sameHash(verification.codeHash(), sha256(submitted))) {
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_MISMATCH);
        }
        String token = newToken();
        int issued = emailVerificationMapper.issueToken(
                verification.id(),
                verification.codeHash(),
                sha256(token),
                now.plus(MemberPolicy.VERIFICATION_TOKEN_TTL));
        if (issued == 0) {
            throw new BusinessException(ErrorCode.VERIFICATION_CODE_MISMATCH);
        }
        return token;
    }

    /**
     * 표를 한 번 쓰고 버린다. 가입처럼 다른 변경과 함께 쓸 때는 부르는 쪽 트랜잭션 안에서 불러서, 가입이 실패하면 표도 되살아나게
     * 한다.
     *
     * @return 인증한 이메일. 표가 없거나, 다른 까닭의 표이거나, 시간이 지났거나, 이미 썼으면 400(A004)
     */
    public String consume(String token, VerificationPurpose purpose) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.VERIFICATION_REQUIRED);
        }
        String tokenHash = sha256(token.strip());
        EmailVerification verification = emailVerificationMapper
                .findByToken(tokenHash, purpose, now())
                .orElseThrow(() -> new BusinessException(ErrorCode.VERIFICATION_REQUIRED));
        if (emailVerificationMapper.deleteByIdAndToken(verification.id(), tokenHash) == 0) {
            throw new BusinessException(ErrorCode.VERIFICATION_REQUIRED);
        }
        return verification.email();
    }

    /** 탈퇴: 그 이메일로 진행 중이던 인증을 지운다 */
    public void deleteAll(String email) {
        if (email != null) {
            emailVerificationMapper.deleteByEmail(email);
        }
    }

    private String newToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    /** 걸리는 시간이 값에 따라 달라지지 않는 비교 (시간을 재서 맞히는 공격 방지) */
    private static boolean sameHash(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.US_ASCII), b.getBytes(StandardCharsets.US_ASCII));
    }
}
