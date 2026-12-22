package com.mongsang.member.dto;

import com.mongsang.member.domain.SignupForm;

/** 회원가입. 형식(닉네임, 아이디, 이메일, 비밀번호)은 Service가 확인한다 */
public record SignupRequest(String nickname, String loginId, String email, String password) {

    public SignupForm toForm() {
        return new SignupForm(nickname, loginId, email, password);
    }

    @Override
    public String toString() {
        return "SignupRequest[loginId=" + loginId + "]";
    }
}
