package com.mongsang.member.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.auction.service.AuctionService;
import com.mongsang.bubble.service.BubbleService;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.service.DreamService;
import com.mongsang.member.domain.Member;
import com.mongsang.member.mapper.MemberMapper;
import com.mongsang.wallet.service.WalletService;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AccountDeletionServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Mock
    private MemberService memberService;

    @Mock
    private MemberMapper memberMapper;

    @Mock
    private AuctionService auctionService;

    @Mock
    private WalletService walletService;

    @Mock
    private BubbleService bubbleService;

    @Mock
    private DreamService dreamService;

    @Mock
    private EmailVerificationService emailVerificationService;

    private AccountDeletionService service;

    @BeforeEach
    void setUp() {
        service = new AccountDeletionService(
                memberService,
                memberMapper,
                auctionService,
                bubbleService,
                walletService,
                dreamService,
                emailVerificationService,
                passwordEncoder);
    }

    @Test
    @DisplayName("비밀번호가 맞으면 경매 -> 방울 -> 지갑 잠금 -> 꿈 -> 인증 -> 회원 순서로 정리한다")
    void withdraw() {
        given(memberService.getMember(1L))
                .willReturn(Member.create("dreamer", "d@test.com", passwordEncoder.encode("password1"), "별지기", NOW));
        given(memberMapper.delete(1L)).willReturn(1);

        service.withdraw(1L, "password1");

        InOrder order = inOrder(
                auctionService, walletService, bubbleService, dreamService, emailVerificationService, memberMapper);
        order.verify(auctionService).closeForLeave(1L);
        order.verify(bubbleService).detachForWithdrawal(1L);
        order.verify(walletService).lockMine(1L);
        order.verify(auctionService).detachForLeave(1L);
        order.verify(dreamService).removeForWithdrawal(1L);
        order.verify(emailVerificationService).deleteAll("d@test.com");
        order.verify(memberMapper).delete(1L);
    }

    @Test
    @DisplayName("비밀번호가 틀리거나 없으면 422(A009)이고 아무것도 지우지 않는다")
    void wrongPassword() {
        given(memberService.getMember(1L))
                .willReturn(Member.create("dreamer", "d@test.com", passwordEncoder.encode("password1"), "별지기", NOW));

        assertThatThrownBy(() -> service.withdraw(1L, "wrong"))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.WRONG_PASSWORD);
        assertThatThrownBy(() -> service.withdraw(1L, null))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.WRONG_PASSWORD);
        verify(bubbleService, never()).detachForWithdrawal(anyLong());
        verify(memberMapper, never()).delete(anyLong());
    }

    @Test
    @DisplayName("소셜 회원은 비밀번호를 묻지 않는다")
    void socialMember() {
        given(memberService.getMember(2L)).willReturn(Member.create(null, null, null, "소셜", NOW));
        given(memberMapper.delete(2L)).willReturn(1);

        service.withdraw(2L, null);

        verify(memberMapper).delete(2L);
    }
}
