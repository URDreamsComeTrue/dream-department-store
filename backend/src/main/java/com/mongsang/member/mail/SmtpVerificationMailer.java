package com.mongsang.member.mail;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.MemberPolicy;
import com.mongsang.member.domain.VerificationPurpose;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;

/**
 * SMTP로 인증번호 메일을 보낸다. spring.mail.host가 있으면 Spring Boot가 JavaMailSender를 만들어 준다.
 *
 * <p>SMTP 설정이 없으면 보낼 수 없으므로 503이다. 단, 로컬 개발에서 mongsang.mail.log-code=true로 켜면 메일 대신 로그에 인증번호를
 * 남긴다. 이메일 주소는 로그에 그대로 남기지 않는다.
 */
@Component
@EnableConfigurationProperties(VerificationMailProperties.class)
public class SmtpVerificationMailer implements VerificationMailer {

    private static final Logger log = LoggerFactory.getLogger(SmtpVerificationMailer.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final VerificationMailProperties properties;

    public SmtpVerificationMailer(ObjectProvider<JavaMailSender> mailSender, VerificationMailProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public void send(String email, VerificationPurpose purpose, String code) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null || !hasHost(sender)) {
            if (properties.logCode()) {
                log.warn("mail is not configured, verification code for {} ({}): {}", mask(email), purpose, code);
                return;
            }
            log.error("mail is not configured (spring.mail.host is empty)");
            throw new BusinessException(ErrorCode.MAIL_SEND_FAILED);
        }
        SimpleMailMessage message = new SimpleMailMessage();
        if (properties.from() != null && !properties.from().isBlank()) {
            message.setFrom(properties.from());
        }
        message.setTo(email);
        message.setSubject("[꿈백화점] 이메일 인증번호");
        message.setText(body(purpose, code));
        try {
            sender.send(message);
        } catch (MailException e) {
            log.warn(
                    "verification mail failed: purpose={}, cause={}",
                    purpose,
                    e.getClass().getSimpleName());
            throw new BusinessException(ErrorCode.MAIL_SEND_FAILED);
        }
    }

    /** MAIL_HOST 환경 변수가 비어 있으면 Spring이 만든 발송기도 주소가 비어 있다 */
    private static boolean hasHost(JavaMailSender sender) {
        return !(sender instanceof JavaMailSenderImpl impl)
                || (impl.getHost() != null && !impl.getHost().isBlank());
    }

    private static String body(VerificationPurpose purpose, String code) {
        String action = purpose == VerificationPurpose.SIGNUP ? "회원가입" : "계정 찾기";
        return "꿈백화점 " + action + " 인증번호는 " + code + " 입니다.\n"
                + MemberPolicy.VERIFICATION_CODE_TTL.toMinutes() + "분 안에 입력해 주세요.\n"
                + "요청하지 않았다면 이 메일은 무시해 주세요.";
    }

    /** dreamer@example.com -> dr***@example.com */
    static String mask(String email) {
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        return email.substring(0, Math.min(2, at)) + "***" + email.substring(at);
    }
}
