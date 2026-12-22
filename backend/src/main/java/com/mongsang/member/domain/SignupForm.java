package com.mongsang.member.domain;

/**
 * 회원가입 입력. 형식 검사는 Service가 한다.
 */
public record SignupForm(String nickname, String loginId, String email, String password) {

    /** 비밀번호가 로그에 남지 않도록 빼고 보여 준다 */
    @Override
    public String toString() {
        return "SignupForm[loginId=" + loginId + "]";
    }
}
