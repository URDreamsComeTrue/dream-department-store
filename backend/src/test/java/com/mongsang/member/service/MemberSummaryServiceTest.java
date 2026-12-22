package com.mongsang.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.mongsang.bubble.service.PurchaseService;
import com.mongsang.bubble.service.SellerNewsService;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.member.domain.Member;
import com.mongsang.member.domain.MemberProfile;
import com.mongsang.member.domain.MemberSummary;
import com.mongsang.wallet.service.AttendanceService;
import com.mongsang.wallet.service.WalletService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MemberSummaryServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    @Mock
    private MemberService memberService;

    @Mock
    private MemberProfileService memberProfileService;

    @Mock
    private WalletService walletService;

    @Mock
    private AttendanceService attendanceService;

    @Mock
    private SellerNewsService sellerNewsService;

    @Mock
    private PurchaseService purchaseService;

    private MemberSummaryService memberSummaryService;

    @BeforeEach
    void setUp() {
        memberSummaryService = new MemberSummaryService(
                memberService,
                memberProfileService,
                walletService,
                attendanceService,
                sellerNewsService,
                purchaseService);
    }

    @Test
    @DisplayName("헤더 정보를 모으고, 판매자 소식은 프로필에 남은 읽은 시각 뒤의 것만 본다")
    void summarize() {
        Member member = Member.create("dreamer", "d@test.com", "hash", "별지기", NOW);
        MemberProfile profile = new MemberProfile(
                1L, "girl", "long", "brown", "peach", "night", "pink", "gold", "bow", "luna", "", NOW);
        given(memberService.getMember(1L)).willReturn(member);
        given(memberProfileService.getProfile(1L)).willReturn(profile);
        given(memberProfileService.findActiveEffect(1L)).willReturn(Optional.empty());
        given(walletService.getBalance(1L)).willReturn(130);
        given(attendanceService.hasCheckedInToday(1L)).willReturn(true);
        given(sellerNewsService.hasNewsSince(1L, NOW)).willReturn(true);
        given(purchaseService.findFlaskTags(1L)).willReturn(List.of(DreamTag.SUCCESS, DreamTag.WEALTH));

        MemberSummary summary = memberSummaryService.summarize(1L);

        assertThat(summary.member()).isSameAs(member);
        assertThat(summary.balance()).isEqualTo(130);
        assertThat(summary.checkedInToday()).isTrue();
        assertThat(summary.hasSellerNews()).isTrue();
        assertThat(summary.profile()).isEqualTo(profile);
        assertThat(summary.flask()).containsExactly(DreamTag.SUCCESS, DreamTag.WEALTH);
    }
}
