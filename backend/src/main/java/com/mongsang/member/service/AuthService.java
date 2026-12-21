package com.mongsang.member.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.MemberPolicy;
import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.member.domain.Member;
import com.mongsang.member.domain.SignupForm;
import com.mongsang.member.domain.VerificationPurpose;
import com.mongsang.member.mapper.MemberMapper;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회원가입, 로그인, 아이디 찾기, 비밀번호 재설정 (F02~F07).
 *
 * <p>세션을 만들고 지우는 일은 Controller가 {@code LoginSession}으로 한다. 여기서는 "누구인지"만 정한다.
 */
@Service
public class AuthService {

    private final MemberMapper memberMapper;
    private final EmailVerificationService emailVerificationService;
    private final WalletService walletService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    /** 없는 아이디로 로그인할 때도 BCrypt 비교를 한 번 해서, 걸린 시간으로 아이디가 있는지 알아낼 수 없게 한다 */
    private final String dummyHash;

    public AuthService(
            MemberMapper memberMapper,
            EmailVerificationService emailVerificationService,
            WalletService walletService,
            PasswordEncoder passwordEncoder,
            Clock clock) {
        this.memberMapper = memberMapper;
        this.emailVerificationService = emailVerificationService;
        this.walletService = walletService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    /**
     * 가입한다. 한 트랜잭션으로 표 쓰기, 회원 만들기, 지갑 만들기, 가입 선물 100 별빛을 한다. 하나라도 실패하면 모두 되돌려서 표도 다시 쓸
     * 수 있다.
     *
     * <p>아이디, 이메일이 겹치는지는 먼저 SELECT로 보지 않고 UNIQUE에 맡긴다. (동시에 같은 아이디로 가입해도 한 명만 된다)
     */
    @Transactional
    public Member signup(SignupForm form) {
        String nickname = requireNickname(form.nickname());
        String loginId = normalizeLoginId(form.loginId());
        if (!MemberPolicy.LOGIN_ID_PATTERN.matcher(loginId).matches()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        String password = requirePassword(form.password());
        String email = EmailVerificationService.normalizeEmail(form.email());
        String verifiedEmail = emailVerificationService.consume(form.verificationToken(), VerificationPurpose.SIGNUP);
        if (!verifiedEmail.equals(email)) {
            throw new BusinessException(ErrorCode.VERIFICATION_REQUIRED);
        }

        Member member =
                Member.create(loginId, email, passwordEncoder.encode(password), nickname, LocalDateTime.now(clock));
        try {
            memberMapper.insert(member);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.DUPLICATE_ACCOUNT);
        }
        walletService.open(member.getId());
        walletService.earn(member.getId(), StarlightPolicy.SIGNUP_GIFT, StarlightReason.SIGNUP_GIFT, "가입 선물", null);
        return member;
    }

    /** 아이디 또는 이메일과 비밀번호로 로그인한다. 틀리면 어느 쪽이 틀렸는지 알려 주지 않고 401(A002) */
    public Member login(String loginIdOrEmail, String password) {
        String key = loginIdOrEmail == null ? "" : loginIdOrEmail.strip().toLowerCase(Locale.ROOT);
        String raw = password == null ? "" : password;
        Optional<Member> found = key.isEmpty() ? Optional.empty() : memberMapper.findByLoginIdOrEmail(key);
        if (found.isEmpty() || !found.get().hasPassword()) {
            passwordEncoder.matches(raw, dummyHash);
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        if (!passwordEncoder.matches(raw, found.get().getPasswordHash())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        return found.get();
    }

    /** 인증한 이메일의 아이디. 소셜로만 가입해 아이디가 없으면 404(A005) */
    @Transactional
    public String recoverLoginId(String verificationToken) {
        String email = emailVerificationService.consume(verificationToken, VerificationPurpose.RECOVER);
        return memberMapper
                .findByEmail(email)
                .map(Member::getLoginId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_NOT_FOUND));
    }

    /** 인증한 이메일과 아이디가 같은 회원이면 비밀번호를 바꾼다. 아니면 422(A006)이고 표도 되살아난다 */
    @Transactional
    public void resetPassword(String loginId, String newPassword, String verificationToken) {
        String password = requirePassword(newPassword);
        String email = emailVerificationService.consume(verificationToken, VerificationPurpose.RECOVER);
        Member member = memberMapper
                .findByEmail(email)
                .filter(found ->
                        found.getLoginId() != null && found.getLoginId().equals(normalizeLoginId(loginId)))
                .orElseThrow(() -> new BusinessException(ErrorCode.ACCOUNT_EMAIL_MISMATCH));
        if (memberMapper.updatePasswordHash(member.getId(), passwordEncoder.encode(password)) == 0) {
            throw new BusinessException(ErrorCode.ACCOUNT_EMAIL_MISMATCH);
        }
    }

    private static String normalizeLoginId(String loginId) {
        return loginId == null ? "" : loginId.strip().toLowerCase(Locale.ROOT);
    }

    private static String requireNickname(String nickname) {
        String trimmed = nickname == null ? "" : nickname.strip();
        if (trimmed.length() < MemberPolicy.NICKNAME_MIN_LENGTH
                || trimmed.length() > MemberPolicy.NICKNAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return trimmed;
    }

    /** 8자 이상, 72바이트 이하. 앞뒤 공백도 비밀번호의 일부로 본다 */
    private static String requirePassword(String password) {
        if (password == null
                || password.length() < MemberPolicy.PASSWORD_MIN_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > MemberPolicy.PASSWORD_MAX_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return password;
    }
}
