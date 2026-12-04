package com.mongsang.common.web;

/**
 * 요청 헤더 이름 모음.
 *
 * <p>로그인 기능이 아직 없어서, 임시로 X-Member-Id 헤더로 "누가 요청했는지"를 받는다. 로그인(세션/JWT)이 정해지면 이 방식을
 * 교체한다.
 */
public final class RequestHeaders {

    public static final String MEMBER_ID = "X-Member-Id";

    private RequestHeaders() {}
}
