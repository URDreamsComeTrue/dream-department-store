package com.mongsang.member.service;

import com.mongsang.auction.service.AuctionService;
import com.mongsang.bubble.service.BubbleService;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.service.DreamService;
import com.mongsang.member.domain.Member;
import com.mongsang.member.mapper.MemberMapper;
import com.mongsang.wallet.service.WalletService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회원 탈퇴 (F39). "내 것은 지우고, 다른 사람에게 건넨 것은 그 사람 것으로 남긴다".
 *
 * <ol>
 *   <li>입찰이 걸린 경매(입찰이 들어온 내 경매, 내가 최고 입찰자인 경매)가 있으면 탈퇴를 막는다. 입찰이 없는 내 경매는 내린다
 *   <li>진열 중인 방울은 거둔다. 남은 방울과 구매 기록에서는 내 연결만 끊는다(NULL). 구매자는 데려간 꿈을 계속 읽고, 판매자는 받은 사연과
 *       고마운 마음을 계속 본다
 *   <li>데려가지 않은 내 꿈(보관 중, 진열 중)은 지운다. 다른 분이 데려간 꿈은 남기고 연결만 끊는다
 *   <li>진행 중이던 이메일 인증을 지운다
 *   <li>회원을 지운다. 지갑, 별빛 내역, 출석, 미니게임, 프로필, 별, 흉몽 쪽지, 분류 기록, 소셜 연결은 FK CASCADE로 함께 지워진다
 * </ol>
 *
 * <p>모두 한 트랜잭션이라 중간에 실패하면 아무것도 바뀌지 않는다. 경매, 방울, 지갑 순서로 건드리는 것은 마감(경매 -> 지갑), 구매(방울 -> 지갑)와 같아서, 누가 내
 * 방울을 데려가는 순간과 겹쳐도 서로 엇갈려 기다리지 않는다.
 */
@Service
public class AccountDeletionService {

    private static final Logger log = LoggerFactory.getLogger(AccountDeletionService.class);

    private final MemberService memberService;
    private final MemberMapper memberMapper;
    private final AuctionService auctionService;
    private final BubbleService bubbleService;
    private final WalletService walletService;
    private final DreamService dreamService;
    private final EmailVerificationService emailVerificationService;
    private final PasswordEncoder passwordEncoder;

    public AccountDeletionService(
            MemberService memberService,
            MemberMapper memberMapper,
            AuctionService auctionService,
            BubbleService bubbleService,
            WalletService walletService,
            DreamService dreamService,
            EmailVerificationService emailVerificationService,
            PasswordEncoder passwordEncoder) {
        this.memberService = memberService;
        this.memberMapper = memberMapper;
        this.auctionService = auctionService;
        this.bubbleService = bubbleService;
        this.walletService = walletService;
        this.dreamService = dreamService;
        this.emailVerificationService = emailVerificationService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 탈퇴한다. 격리 수준이 READ_COMMITTED라서, 지갑 잠금을 기다리는 동안 끝난 내 입찰도 그 뒤 조회에서 보인다. (기본값인 REPEATABLE
     * READ는 트랜잭션 첫 조회 때의 모습만 보여 준다)
     *
     * <p> 아이디/비밀번호 회원은 비밀번호가 맞아야 하고(아니면 422 A009), 소셜 회원은 묻지 않는다. 이미 없는 회원이면 401.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void withdraw(long memberId, String password) {
        Member member = memberService.getMember(memberId);
        if (member.hasPassword()
                && (password == null || !passwordEncoder.matches(password, member.getPasswordHash()))) {
            throw new BusinessException(ErrorCode.WRONG_PASSWORD);
        }
        auctionService.closeForLeave(memberId);
        bubbleService.detachForWithdrawal(memberId);
        walletService.lockMine(memberId);
        auctionService.detachForLeave(memberId);
        dreamService.removeForWithdrawal(memberId);
        emailVerificationService.deleteAll(member.getEmail());
        if (memberMapper.delete(memberId) == 0) {
            // 같은 회원의 탈퇴 요청이 동시에 와서 앞 요청이 먼저 지웠다
            throw new BusinessException(ErrorCode.LOGIN_REQUIRED);
        }
        log.info("member withdrawn: memberId={}", memberId);
    }
}
