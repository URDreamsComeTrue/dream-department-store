package com.mongsang.member.dto;

/** 인증번호를 맞히면 받는 표. 가입이나 계정 찾기 요청에 그대로 넣는다 */
public record VerificationTokenResponse(String verificationToken) {}
