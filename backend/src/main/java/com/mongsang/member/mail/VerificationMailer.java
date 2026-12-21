package com.mongsang.member.mail;

import com.mongsang.member.domain.VerificationPurpose;

/**
 * 인증번호 메일을 보낸다. 테스트에서는 가짜로 바꿔 끼운다.
 *
 * <p>보내지 못하면 BusinessException(MAIL_SEND_FAILED, 503)을 던진다.
 */
public interface VerificationMailer {

    void send(String email, VerificationPurpose purpose, String code);
}
