package com.mongsang.member.dto;

/** 탈퇴. 아이디/비밀번호 회원만 password가 필요하다 */
public record AccountDeleteRequest(String password) {

    @Override
    public String toString() {
        return "AccountDeleteRequest[]";
    }
}
