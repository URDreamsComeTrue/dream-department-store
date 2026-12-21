package com.mongsang.member.service;

import com.mongsang.bubble.service.PurchaseService;
import com.mongsang.bubble.service.SellerNewsService;
import com.mongsang.member.domain.Member;
import com.mongsang.member.domain.MemberProfile;
import com.mongsang.member.domain.MemberSummary;
import com.mongsang.wallet.service.AttendanceService;
import com.mongsang.wallet.service.WalletService;
import org.springframework.stereotype.Service;

/**
 * 헤더에 필요한 내 정보를 여러 도메인에서 모아 한 번에 돌려준다 (닉네임, 별빛, 오늘 출석, 판매자 소식 점, 캐릭터, 꿈병).
 *
 * <p>읽기만 한다. 여러 SELECT 사이에 값이 조금 어긋나도(예: 그사이 별빛이 바뀜) 다음 요청에서 바로 맞춰지므로 트랜잭션을 걸지
 * 않는다.
 */
@Service
public class MemberSummaryService {

    private final MemberService memberService;
    private final MemberProfileService memberProfileService;
    private final WalletService walletService;
    private final AttendanceService attendanceService;
    private final SellerNewsService sellerNewsService;
    private final PurchaseService purchaseService;

    public MemberSummaryService(
            MemberService memberService,
            MemberProfileService memberProfileService,
            WalletService walletService,
            AttendanceService attendanceService,
            SellerNewsService sellerNewsService,
            PurchaseService purchaseService) {
        this.memberService = memberService;
        this.memberProfileService = memberProfileService;
        this.walletService = walletService;
        this.attendanceService = attendanceService;
        this.sellerNewsService = sellerNewsService;
        this.purchaseService = purchaseService;
    }

    /** 없는 회원(탈퇴 등)이면 401(C003) */
    public MemberSummary summarize(long memberId) {
        Member member = memberService.getMember(memberId);
        MemberProfile profile = memberProfileService.getProfile(memberId);
        return new MemberSummary(
                member,
                walletService.getBalance(memberId),
                attendanceService.hasCheckedInToday(memberId),
                sellerNewsService.hasNewsSince(memberId, profile.sellerNewsSeenAt()),
                profile,
                memberProfileService.findActiveEffect(memberId),
                purchaseService.findFlaskTags(memberId));
    }
}
