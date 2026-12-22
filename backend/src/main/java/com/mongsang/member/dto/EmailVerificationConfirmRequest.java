package com.mongsang.member.dto;

import com.mongsang.member.domain.VerificationPurpose;
import jakarta.validation.constraints.NotNull;

/** 인증번호 확인 */
public record EmailVerificationConfirmRequest(
        String email, @NotNull VerificationPurpose purpose, String code) {}
