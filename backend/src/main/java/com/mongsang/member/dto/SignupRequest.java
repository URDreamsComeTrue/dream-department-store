package com.mongsang.member.dto;

import com.mongsang.member.domain.SignupForm;

/** 회원가입. 형식(아이디, 닉네임, 비밀번호 길이)은 Service가 확인한다 */
public record SignupRequest(String nickname, String loginId, String email, String password, String verificationToken) {

    public SignupForm toForm() {
        return new SignupForm(nickname, loginId, email, password, verificationToken);
    }

    @Override
    public String toString() {
        return "SignupRequest[loginId=" + loginId + "]";
    }
}
