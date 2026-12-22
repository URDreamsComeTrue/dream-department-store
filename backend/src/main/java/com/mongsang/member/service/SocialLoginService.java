package com.mongsang.member.service;

import com.mongsang.common.policy.MemberPolicy;
import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.member.domain.Member;
import com.mongsang.member.mapper.MemberMapper;
import com.mongsang.member.mapper.SocialAccountMapper;
import com.mongsang.member.oauth.OAuth2LoginException;
import com.mongsang.member.oauth.SocialProfile;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/**
 * 소셜 로그인으로 들어온 사람을 우리 회원으로 정한다 (F08).
 *
 * <ol>
 *   <li>이미 이어진 제공자 회원 번호면 그 회원
 *   <li>제공자가 확인한 이메일이 기존 소셜 회원과 같으면 그 회원에 잇는다 (같은 사람이 구글로도, 카카오로도 들어올 수 있게)
 *   <li>아니면 새 회원을 만든다. 아이디와 비밀번호는 없고, 지갑과 가입 선물 100 별빛은 일반 가입과 같다
 * </ol>
 *
 * <p>아이디/비밀번호 회원에는 이메일이 같아도 잇지 않는다. 가입할 때 본인 메일인지 확인하지 않아서, 남의 이메일로 먼저 가입해 둔 사람의
 * 계정에 진짜 주인이 들어가게 될 수 있기 때문이다.
 *
 * <p>처음 로그인하는 요청 두 개가 동시에 오면 둘 다 3번으로 갈 수 있다. social_account UNIQUE에서 뒤 요청이 실패하면 그
 * 트랜잭션(회원, 지갑)이 통째로 되돌아가고, 앞 요청이 만든 회원을 다시 찾아 쓴다.
 */
@Service
public class SocialLoginService {

    private static final String GUEST_NICKNAME = "꿈손님";

    private final SocialAccountMapper socialAccountMapper;
    private final MemberMapper memberMapper;
    private final WalletService walletService;
    private final TransactionOperations transactionOperations;
    private final Clock clock;

    public SocialLoginService(
            SocialAccountMapper socialAccountMapper,
            MemberMapper memberMapper,
            WalletService walletService,
            TransactionOperations transactionOperations,
            Clock clock) {
        this.socialAccountMapper = socialAccountMapper;
        this.memberMapper = memberMapper;
        this.walletService = walletService;
        this.transactionOperations = transactionOperations;
        this.clock = clock;
    }

    /** @return 로그인할 회원 id */
    public long loginOrSignup(SocialProfile profile) {
        Optional<Long> linked = socialAccountMapper.findMemberId(profile.provider(), profile.providerUserId());
        if (linked.isPresent()) {
            return linked.get();
        }
        try {
            Long memberId = transactionOperations.execute(status -> linkOrCreate(profile));
            if (memberId == null) {
                throw new OAuth2LoginException("member was not created");
            }
            return memberId;
        } catch (DuplicateKeyException e) {
            // 같은 사람이 동시에 처음 로그인했다. 먼저 끝난 쪽이 만든 회원을 쓴다.
            return socialAccountMapper
                    .findMemberId(profile.provider(), profile.providerUserId())
                    .orElseThrow(() -> new OAuth2LoginException("social account conflict", e));
        }
    }

    private long linkOrCreate(SocialProfile profile) {
        LocalDateTime now = LocalDateTime.now(clock);
        String email = normalizeEmail(profile.email());
        Optional<Member> sameEmail = email == null ? Optional.empty() : memberMapper.findByEmail(email);
        if (profile.emailVerified() && sameEmail.isPresent() && !sameEmail.get().hasPassword()) {
            long memberId = sameEmail.get().getId();
            socialAccountMapper.insert(memberId, profile.provider(), profile.providerUserId(), now);
            return memberId;
        }
        // 확인되지 않았거나 이미 다른 회원이 쓰는 이메일은 저장하지 않는다 (남의 계정을 가로채지 못하게)
        String newEmail = profile.emailVerified() && sameEmail.isEmpty() ? email : null;
        Member member = Member.create(null, newEmail, null, nicknameOf(profile.nickname()), now);
        memberMapper.insert(member);
        walletService.open(member.getId());
        walletService.earn(member.getId(), StarlightPolicy.SIGNUP_GIFT, StarlightReason.SIGNUP_GIFT, "가입 선물", null);
        socialAccountMapper.insert(member.getId(), profile.provider(), profile.providerUserId(), now);
        return member.getId();
    }

    private static String normalizeEmail(String email) {
        if (email == null || email.isBlank() || email.length() > MemberPolicy.EMAIL_MAX_LENGTH) {
            return null;
        }
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** 제공자 닉네임을 2~16자로 맞춘다. 없거나 너무 짧으면 "꿈손님1234" 같은 이름 */
    static String nicknameOf(String nickname) {
        String trimmed = nickname == null ? "" : nickname.strip();
        if (trimmed.length() < MemberPolicy.NICKNAME_MIN_LENGTH) {
            return GUEST_NICKNAME + ThreadLocalRandom.current().nextInt(1000, 10000);
        }
        return trimmed.length() > MemberPolicy.NICKNAME_MAX_LENGTH
                ? trimmed.substring(0, MemberPolicy.NICKNAME_MAX_LENGTH)
                : trimmed;
    }
}
