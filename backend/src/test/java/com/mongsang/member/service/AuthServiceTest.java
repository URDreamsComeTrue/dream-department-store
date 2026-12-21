package com.mongsang.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

import com.mongsang.common.exception.ErrorCode;
import com.mongsang.member.domain.Member;
import com.mongsang.member.domain.SignupForm;
import com.mongsang.member.domain.VerificationPurpose;
import com.mongsang.member.mapper.MemberMapper;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final String EMAIL = "dreamer@example.com";

    /** 테스트가 느려지지 않도록 가장 가벼운 강도(4)로 */
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    @Mock
    private MemberMapper memberMapper;

    @Mock
    private EmailVerificationService emailVerificationService;

    @Mock
    private WalletService walletService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(memberMapper, emailVerificationService, walletService, passwordEncoder, CLOCK);
    }

    @Test
    @DisplayName("가입: 표를 쓰고, 아이디는 소문자로, 비밀번호는 BCrypt 해시로 저장한 뒤 지갑을 열고 가입 선물 100을 준다")
    void signup() {
        given(emailVerificationService.consume("token", VerificationPurpose.SIGNUP))
                .willReturn(EMAIL);
        willAnswer(invocation -> {
                    Member inserted = invocation.getArgument(0);
                    ReflectionTestUtils.setField(inserted, "id", 7L);
                    return null;
                })
                .given(memberMapper)
                .insert(any(Member.class));

        Member member =
                authService.signup(new SignupForm(" 별지기 ", " Dreamer_1 ", "Dreamer@Example.com", "password1", "token"));

        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(memberMapper).insert(saved.capture());
        assertThat(saved.getValue().getLoginId()).isEqualTo("dreamer_1");
        assertThat(saved.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(saved.getValue().getNickname()).isEqualTo("별지기");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("password1");
        assertThat(passwordEncoder.matches("password1", saved.getValue().getPasswordHash()))
                .isTrue();
        assertThat(member.getId()).isEqualTo(7L);
        verify(walletService).open(7L);
        verify(walletService).earn(7L, 100, StarlightReason.SIGNUP_GIFT, "가입 선물", null);
    }

    @ParameterizedTest
    @CsvSource({
        "별, dreamer, password1",
        "별지기, ab, password1",
        "별지기, dream-er, password1",
        "별지기, dreamer, short",
    })
    @DisplayName("닉네임 2~16자, 아이디 [a-z0-9_]{4,16}, 비밀번호 8자 이상이 아니면 400이고 표를 쓰지 않는다")
    void signupValidation(String nickname, String loginId, String password) {
        assertThatThrownBy(() -> authService.signup(new SignupForm(nickname, loginId, EMAIL, password, "token")))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
        verifyNoInteractions(emailVerificationService, memberMapper, walletService);
    }

    @Test
    @DisplayName("비밀번호가 72바이트를 넘으면 400 (BCrypt가 뒷부분을 버리기 때문)")
    void passwordTooLong() {
        assertThatThrownBy(() -> authService.signup(new SignupForm("별지기", "dreamer", EMAIL, "가".repeat(25), "t")))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("인증한 이메일과 다른 이메일로 가입하면 400(A004), 아이디나 이메일이 겹치면 409(A001)")
    void signupConflicts() {
        given(emailVerificationService.consume("other", VerificationPurpose.SIGNUP))
                .willReturn("other@example.com");
        given(emailVerificationService.consume("token", VerificationPurpose.SIGNUP))
                .willReturn(EMAIL);
        willThrow(new DuplicateKeyException("uk_member_login_id"))
                .given(memberMapper)
                .insert(any(Member.class));

        assertThatThrownBy(() -> authService.signup(new SignupForm("별지기", "dreamer", EMAIL, "password1", "other")))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VERIFICATION_REQUIRED);
        assertThatThrownBy(() -> authService.signup(new SignupForm("별지기", "dreamer", EMAIL, "password1", "token")))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DUPLICATE_ACCOUNT);
        verify(walletService, never()).open(anyLong());
    }

    @Test
    @DisplayName("로그인은 아이디나 이메일(대소문자 무관)과 비밀번호로. 틀리거나 없거나 소셜 회원이면 모두 401(A002)")
    void login() {
        Member member = Member.create("dreamer", EMAIL, passwordEncoder.encode("password1"), "별지기", NOW);
        Member social = Member.create(null, "social@example.com", null, "소셜", NOW);
        given(memberMapper.findByLoginIdOrEmail("dreamer")).willReturn(Optional.of(member));
        given(memberMapper.findByLoginIdOrEmail(EMAIL)).willReturn(Optional.of(member));
        given(memberMapper.findByLoginIdOrEmail("nobody")).willReturn(Optional.empty());
        given(memberMapper.findByLoginIdOrEmail("social@example.com")).willReturn(Optional.of(social));

        assertThat(authService.login(" Dreamer ", "password1")).isSameAs(member);
        assertThat(authService.login("DREAMER@example.com", "password1")).isSameAs(member);
        for (String[] attempt : new String[][] {
            {"dreamer", "wrong-pass"}, {"nobody", "password1"}, {"social@example.com", "password1"}, {"", "x"}
        }) {
            assertThatThrownBy(() -> authService.login(attempt[0], attempt[1]))
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.LOGIN_FAILED);
        }
    }

    @Test
    @DisplayName("아이디 찾기는 표의 이메일로 아이디를 주고, 비밀번호 재설정은 아이디까지 맞아야 바꾼다(아니면 422 A006)")
    void recover() {
        Member member = Member.create("dreamer", EMAIL, "old-hash", "별지기", NOW);
        ReflectionTestUtils.setField(member, "id", 7L);
        given(emailVerificationService.consume(anyString(), eq(VerificationPurpose.RECOVER)))
                .willReturn(EMAIL);
        given(memberMapper.findByEmail(EMAIL)).willReturn(Optional.of(member));
        given(memberMapper.updatePasswordHash(eq(7L), anyString())).willReturn(1);

        assertThat(authService.recoverLoginId("token")).isEqualTo("dreamer");
        authService.resetPassword("DREAMER", "new-password", "token");
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(memberMapper).updatePasswordHash(eq(7L), hash.capture());
        assertThat(passwordEncoder.matches("new-password", hash.getValue())).isTrue();

        assertThatThrownBy(() -> authService.resetPassword("someone", "new-password", "token"))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_EMAIL_MISMATCH);
    }
}
