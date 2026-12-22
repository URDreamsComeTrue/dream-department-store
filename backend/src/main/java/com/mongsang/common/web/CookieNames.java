package com.mongsang.common.web;

/** 서버가 발급하는 쿠키 이름 모음. */
public final class CookieNames {

    /**
     * 비회원을 구분하는 쿠키. 비회원의 "하루 꿈 분류 횟수"를 세는 데 쓴다.
     *
     * <p>값은 서버가 만든 무작위 UUID라서 개인정보가 들어 있지 않다.
     */
    public static final String GUEST_ID = "mongsang_guest";

    private CookieNames() {}
}
