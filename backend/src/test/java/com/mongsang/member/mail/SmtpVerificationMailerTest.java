package com.mongsang.member.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.mongsang.common.exception.ErrorCode;
import com.mongsang.member.domain.VerificationPurpose;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class SmtpVerificationMailerTest {

    @Test
    @DisplayName("SMTP가 있으면 받는 사람, 제목, 번호를 담아 보낸다")
    void send() {
        JavaMailSender sender = mock(JavaMailSender.class);
        SmtpVerificationMailer mailer = new SmtpVerificationMailer(
                provider(sender), new VerificationMailProperties("no-reply@dream.test", false));

        mailer.send("dreamer@example.com", VerificationPurpose.SIGNUP, "123456");

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(message.capture());
        assertThat(message.getValue().getTo()).containsExactly("dreamer@example.com");
        assertThat(message.getValue().getFrom()).isEqualTo("no-reply@dream.test");
        assertThat(message.getValue().getText()).contains("123456").contains("10분");
    }

    @Test
    @DisplayName("SMTP 주소가 비어 있으면 503(A008), 로컬 개발용 log-code를 켜면 로그로 대신한다")
    void noHost() {
        JavaMailSenderImpl empty = new JavaMailSenderImpl();
        empty.setHost("");

        assertThatThrownBy(
                        () -> new SmtpVerificationMailer(provider(empty), new VerificationMailProperties(null, false))
                                .send("dreamer@example.com", VerificationPurpose.SIGNUP, "123456"))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.MAIL_SEND_FAILED);
        assertThatCode(() -> new SmtpVerificationMailer(provider(null), new VerificationMailProperties(null, true))
                        .send("dreamer@example.com", VerificationPurpose.SIGNUP, "123456"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("로그에 남길 때 이메일은 앞 두 글자만 보인다")
    void mask() {
        assertThat(SmtpVerificationMailer.mask("dreamer@example.com")).isEqualTo("dr***@example.com");
        assertThat(SmtpVerificationMailer.mask("a@b.c")).isEqualTo("a***@b.c");
    }

    @SuppressWarnings("unchecked")
    private static ObjectProvider<JavaMailSender> provider(JavaMailSender sender) {
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        org.mockito.BDDMockito.given(provider.getIfAvailable()).willReturn(sender);
        return provider;
    }
}
