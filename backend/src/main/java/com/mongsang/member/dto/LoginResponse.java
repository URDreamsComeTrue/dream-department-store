package com.mongsang.member.dto;

/** 가입, 로그인 응답. member는 GET /auth/me와 같은 모양이다 */
public record LoginResponse(MemberSummaryResponse member) {}
