package com.mongsang.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.mongsang.member.domain.Member;
import com.mongsang.member.mapper.MemberMapper;
import com.mongsang.member.mapper.SocialAccountMapper;
import com.mongsang.member.oauth.SocialProfile;
import com.mongsang.member.oauth.SocialProvider;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionOperations;

@ExtendWith(MockitoExtension.class)
class SocialLoginServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    @Mock
    private SocialAccountMapper socialAccountMapper;

    @Mock
    private MemberMapper memberMapper;

    @Mock
    private WalletService walletService;

    private SocialLoginService service;

    @BeforeEach
    void setUp() {
        service = new SocialLoginService(
                socialAccountMapper, memberMapper, walletService, TransactionOperations.withoutTransaction(), CLOCK);
    }

    @Test
    @DisplayName("이미 이어진 제공자 회원이면 그 회원으로 로그인하고 아무것도 만들지 않는다")
    void linked() {
        given(socialAccountMapper.findMemberId(SocialProvider.GOOGLE, "g-1")).willReturn(Optional.of(7L));

        assertThat(service.loginOrSignup(profile(true, "d@gmail.com"))).isEqualTo(7L);
        verifyNoInteractions(memberMapper, walletService);
    }

    @Test
    @DisplayName("확인된 이메일이 기존 소셜 회원과 같으면 그 회원에 잇는다")
    void linkByVerifiedEmail() {
        Member existing = member(3L, null, null);
        given(socialAccountMapper.findMemberId(SocialProvider.GOOGLE, "g-1")).willReturn(Optional.empty());
        given(memberMapper.findByEmail("d@gmail.com")).willReturn(Optional.of(existing));

        assertThat(service.loginOrSignup(profile(true, "D@gmail.com"))).isEqualTo(3L);
        verify(socialAccountMapper).insert(3L, SocialProvider.GOOGLE, "g-1", NOW);
        verify(memberMapper, never()).insert(any());
    }

    @Test
    @DisplayName("처음이면 아이디, 비밀번호 없는 회원을 만들고 지갑과 가입 선물 100을 준다")
    void createNew() {
        given(socialAccountMapper.findMemberId(SocialProvider.GOOGLE, "g-1")).willReturn(Optional.empty());
        given(memberMapper.findByEmail("d@gmail.com")).willReturn(Optional.empty());
        willAnswer(invocation -> {
                    Member inserted = invocation.getArgument(0);
                    ReflectionTestUtils.setField(inserted, "id", 9L);
                    return null;
                })
                .given(memberMapper)
                .insert(any(Member.class));

        assertThat(service.loginOrSignup(profile(true, "d@gmail.com"))).isEqualTo(9L);

        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(memberMapper).insert(saved.capture());
        assertThat(saved.getValue().getLoginId()).isNull();
        assertThat(saved.getValue().hasPassword()).isFalse();
        assertThat(saved.getValue().getEmail()).isEqualTo("d@gmail.com");
        assertThat(saved.getValue().getNickname()).isEqualTo("별지기");
        verify(walletService).open(9L);
        verify(walletService).earn(9L, 100, StarlightReason.SIGNUP_GIFT, "가입 선물", null);
        verify(socialAccountMapper).insert(9L, SocialProvider.GOOGLE, "g-1", NOW);
    }

    @Test
    @DisplayName("확인되지 않은 이메일은 기존 회원과 같아도 잇지 않고, 새 회원에도 저장하지 않는다")
    void unverifiedEmail() {
        given(socialAccountMapper.findMemberId(SocialProvider.GOOGLE, "g-1")).willReturn(Optional.empty());
        given(memberMapper.findByEmail("d@gmail.com")).willReturn(Optional.of(member(3L, null, null)));
        willAnswer(invocation -> {
                    Member inserted = invocation.getArgument(0);
                    ReflectionTestUtils.setField(inserted, "id", 9L);
                    return null;
                })
                .given(memberMapper)
                .insert(any(Member.class));

        assertThat(service.loginOrSignup(profile(false, "d@gmail.com"))).isEqualTo(9L);
        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(memberMapper).insert(saved.capture());
        assertThat(saved.getValue().getEmail()).isNull();
        verify(socialAccountMapper, never()).insert(eq(3L), any(), anyString(), any());
    }

    @Test
    @DisplayName("아이디/비밀번호 회원과 이메일이 같으면 잇지 않고 이메일 없는 새 회원을 만든다 (남의 이메일로 먼저 가입해 둔 계정에 들어가지 않게)")
    void passwordMemberIsNotLinked() {
        given(socialAccountMapper.findMemberId(SocialProvider.GOOGLE, "g-1")).willReturn(Optional.empty());
        given(memberMapper.findByEmail("d@gmail.com")).willReturn(Optional.of(member(3L, "dreamer", "hash")));
        willAnswer(invocation -> {
                    Member inserted = invocation.getArgument(0);
                    ReflectionTestUtils.setField(inserted, "id", 9L);
                    return null;
                })
                .given(memberMapper)
                .insert(any(Member.class));

        assertThat(service.loginOrSignup(profile(true, "d@gmail.com"))).isEqualTo(9L);
        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(memberMapper).insert(saved.capture());
        assertThat(saved.getValue().getEmail()).isNull();
        verify(socialAccountMapper).insert(9L, SocialProvider.GOOGLE, "g-1", NOW);
    }

    @Test
    @DisplayName("동시에 처음 로그인해서 UNIQUE에 걸리면, 먼저 만들어진 회원을 다시 찾아 쓴다")
    void concurrentFirstLogin() {
        given(socialAccountMapper.findMemberId(SocialProvider.GOOGLE, "g-1"))
                .willReturn(Optional.empty(), Optional.of(5L));
        given(memberMapper.findByEmail("d@gmail.com")).willReturn(Optional.empty());
        willAnswer(invocation -> {
                    Member inserted = invocation.getArgument(0);
                    ReflectionTestUtils.setField(inserted, "id", 9L);
                    return null;
                })
                .given(memberMapper)
                .insert(any(Member.class));
        willThrow(new DuplicateKeyException("uk_social_account_provider_user"))
                .given(socialAccountMapper)
                .insert(anyLong(), any(), anyString(), any());

        assertThat(service.loginOrSignup(profile(true, "d@gmail.com"))).isEqualTo(5L);
    }

    @Test
    @DisplayName("닉네임은 2~16자로 맞추고, 없으면 꿈손님 이름을 붙인다")
    void nickname() {
        assertThat(SocialLoginService.nicknameOf(" 별지기 ")).isEqualTo("별지기");
        assertThat(SocialLoginService.nicknameOf("가".repeat(20))).hasSize(16);
        assertThat(SocialLoginService.nicknameOf(null)).matches("꿈손님\\d{4}");
        assertThat(SocialLoginService.nicknameOf("별")).startsWith("꿈손님");
    }

    private static SocialProfile profile(boolean verified, String email) {
        return new SocialProfile(SocialProvider.GOOGLE, "g-1", email, verified, "별지기");
    }

    private static Member member(long id, String loginId, String passwordHash) {
        Member member = Member.create(loginId, "d@gmail.com", passwordHash, "별지기", NOW);
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
}
