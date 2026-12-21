package com.mongsang.member.dto;

/** 로그인. 아이디나 이메일 어느 쪽이든 된다 */
public record LoginRequest(String loginIdOrEmail, String password) {

    @Override
    public String toString() {
        return "LoginRequest[]";
    }
}
