package com.mongsang.member.domain;

/** 이메일 인증을 하는 까닭. 표(verificationToken)는 받은 까닭에만 쓸 수 있다 */
public enum VerificationPurpose {
    /** 회원가입 */
    SIGNUP,
    /** 아이디 찾기, 비밀번호 재설정 */
    RECOVER
}
