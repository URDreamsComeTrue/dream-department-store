package com.mongsang.member.dto;

/** 아이디 찾기. 계정 찾기(RECOVER)로 받은 표를 넣는다 */
public record RecoverIdRequest(String verificationToken) {}
