package com.mongsang.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.mongsang.common.exception.ErrorCode;
import com.mongsang.member.domain.EmailVerification;
import com.mongsang.member.domain.Member;
import com.mongsang.member.domain.VerificationPurpose;
import com.mongsang.member.mail.VerificationMailer;
import com.mongsang.member.mapper.EmailVerificationMapper;
import com.mongsang.member.mapper.MemberMapper;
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

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final String EMAIL = "dreamer@example.com";

    @Mock
    private EmailVerificationMapper emailVerificationMapper;

    @Mock
    private MemberMapper memberMapper;

    @Mock
    private VerificationMailer verificationMailer;

    private EmailVerificationService service;

    @BeforeEach
    void setUp() {
        service = new EmailVerificationService(emailVerificationMapper, memberMapper, verificationMailer, CLOCK);
    }

    @Test
    @DisplayName("처음 보내면 행을 만들고 6자리 번호를 메일로 보낸다. DB에는 번호 대신 해시만 넣는다")
    void requestFirst() {
        given(emailVerificationMapper.renewCode(anyString(), any(), anyString(), any(), any(), any()))
                .willReturn(0);

        service.request("  Dreamer@Example.com ", VerificationPurpose.SIGNUP);

        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(verificationMailer).send(eq(EMAIL), eq(VerificationPurpose.SIGNUP), code.capture());
        verify(emailVerificationMapper)
                .insert(eq(EMAIL), eq(VerificationPurpose.SIGNUP), hash.capture(), eq(NOW.plusMinutes(10)), eq(NOW));
        assertThat(code.getValue()).matches("\\d{6}");
        assertThat(hash.getValue()).isEqualTo(EmailVerificationService.sha256(code.getValue()));
    }

    @Test
    @DisplayName("1분 안에 다시 요청하면(행이 있는데 바뀌지 않음) 429(A007)이고 메일을 보내지 않는다")
    void requestTooSoon() {
        given(emailVerificationMapper.renewCode(
                        anyString(), any(), anyString(), any(), any(), eq(NOW.minusSeconds(60))))
                .willReturn(0);
        willThrow(new DuplicateKeyException("uk_email_verification"))
                .given(emailVerificationMapper)
                .insert(anyString(), any(), anyString(), any(), any());

        assertThatThrownBy(() -> service.request(EMAIL, VerificationPurpose.SIGNUP))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VERIFICATION_TOO_SOON);
        verifyNoInteractions(verificationMailer);
    }

    @Test
    @DisplayName("계정 찾기는 가입된 이메일에만 보낸다(없으면 404 A005). 이메일 형식이 틀리면 400")
    void requestRecoverAndInvalid() {
        given(memberMapper.findByEmail(EMAIL)).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.request(EMAIL, VerificationPurpose.RECOVER))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        assertThatThrownBy(() -> service.request("not-an-email", VerificationPurpose.SIGNUP))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
        verifyNoInteractions(verificationMailer, emailVerificationMapper);
    }

    @Test
    @DisplayName("계정 찾기는 가입된 이메일이면 보낸다")
    void requestRecover() {
        given(memberMapper.findByEmail(EMAIL))
                .willReturn(Optional.of(Member.create("dreamer", EMAIL, "hash", "별지기", NOW)));
        given(emailVerificationMapper.renewCode(anyString(), any(), anyString(), any(), any(), any()))
                .willReturn(1);

        service.request(EMAIL, VerificationPurpose.RECOVER);

        verify(verificationMailer).send(eq(EMAIL), eq(VerificationPurpose.RECOVER), anyString());
        verify(emailVerificationMapper, never()).insert(anyString(), any(), anyString(), any(), any());
    }

    @Test
    @DisplayName("번호를 맞히면 횟수를 세고 표를 발급한다. 표도 해시만 저장한다")
    void confirm() {
        given(emailVerificationMapper.findByEmailAndPurpose(EMAIL, VerificationPurpose.SIGNUP))
                .willReturn(Optional.of(verification("123456")));
        given(emailVerificationMapper.countAttempt(1L, 5, NOW)).willReturn(1);
        given(emailVerificationMapper.issueToken(eq(1L), anyString(), anyString(), eq(NOW.plusMinutes(30))))
                .willReturn(1);

        String token = service.confirm(EMAIL, VerificationPurpose.SIGNUP, " 123456 ");

        assertThat(token).hasSizeGreaterThanOrEqualTo(40);
        verify(emailVerificationMapper)
                .issueToken(
                        1L,
                        EmailVerificationService.sha256("123456"),
                        EmailVerificationService.sha256(token),
                        NOW.plusMinutes(30));
    }

    @Test
    @DisplayName("틀린 번호, 횟수를 다 쓴 경우, 인증 요청이 없는 경우 모두 400(A003)이고 표를 주지 않는다")
    void confirmFailures() {
        given(emailVerificationMapper.findByEmailAndPurpose(EMAIL, VerificationPurpose.SIGNUP))
                .willReturn(Optional.of(verification("123456")));
        given(emailVerificationMapper.countAttempt(1L, 5, NOW)).willReturn(1, 0);
        given(emailVerificationMapper.findByEmailAndPurpose(EMAIL, VerificationPurpose.RECOVER))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirm(EMAIL, VerificationPurpose.SIGNUP, "000000"))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VERIFICATION_CODE_MISMATCH);
        assertThatThrownBy(() -> service.confirm(EMAIL, VerificationPurpose.SIGNUP, "123456"))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VERIFICATION_CODE_MISMATCH);
        assertThatThrownBy(() -> service.confirm(EMAIL, VerificationPurpose.RECOVER, "123456"))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VERIFICATION_CODE_MISMATCH);
        verify(emailVerificationMapper, never()).issueToken(anyLong(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("표를 쓰면 행을 지우고 이메일을 준다. 없거나 이미 쓴 표는 400(A004)")
    void consume() {
        String hash = EmailVerificationService.sha256("token");
        given(emailVerificationMapper.findByToken(hash, VerificationPurpose.SIGNUP, NOW))
                .willReturn(Optional.of(verification(null)));
        given(emailVerificationMapper.deleteByIdAndToken(1L, hash)).willReturn(1, 0);

        assertThat(service.consume("token", VerificationPurpose.SIGNUP)).isEqualTo(EMAIL);
        assertThatThrownBy(() -> service.consume("token", VerificationPurpose.SIGNUP))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VERIFICATION_REQUIRED);
        assertThatThrownBy(() -> service.consume(" ", VerificationPurpose.SIGNUP))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VERIFICATION_REQUIRED);
        verify(emailVerificationMapper, never()).countAttempt(anyLong(), anyInt(), any());
    }

    private static EmailVerification verification(String code) {
        return new EmailVerification(
                1L,
                EMAIL,
                VerificationPurpose.SIGNUP,
                code == null ? null : EmailVerificationService.sha256(code),
                0,
                NOW.plusMinutes(10),
                null,
                null,
                NOW);
    }
}
