package com.mongsang.member.dto;

import com.mongsang.member.domain.VerificationPurpose;
import jakarta.validation.constraints.NotNull;

/** 인증번호 보내기. 이메일 형식은 Service가 확인한다 */
public record EmailVerificationRequest(
        String email, @NotNull VerificationPurpose purpose) {}
