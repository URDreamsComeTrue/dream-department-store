package com.mongsang.member.dto;

/** 비밀번호 재설정. 계정 찾기(RECOVER)로 받은 표와 아이디가 맞아야 한다 */
public record PasswordResetRequest(String loginId, String newPassword, String verificationToken) {

    @Override
    public String toString() {
        return "PasswordResetRequest[loginId=" + loginId + "]";
    }
}
