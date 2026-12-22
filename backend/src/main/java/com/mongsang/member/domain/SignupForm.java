package com.mongsang.member.domain;

/**
 * 회원가입 입력. 형식 검사는 Service가 한다.
 *
 * @param verificationToken 이메일 인증을 마치고 받은 표
 */
public record SignupForm(String nickname, String loginId, String email, String password, String verificationToken) {

    /** 비밀번호와 표가 로그에 남지 않도록 빼고 보여 준다 */
    @Override
    public String toString() {
        return "SignupForm[loginId=" + loginId + "]";
    }
}
