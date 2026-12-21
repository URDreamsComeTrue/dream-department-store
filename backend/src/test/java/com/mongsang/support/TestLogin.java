package com.mongsang.support;

import com.mongsang.common.web.RequestHeaders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Controller 테스트에서 "이 회원으로 로그인한 요청"을 만든다.
 *
 * <pre>
 * mockMvc.perform(get("/api/wallets/me").with(TestLogin.member(1L)))
 * </pre>
 *
 * <p>로그인 방식이 바뀌면(헤더 -> 세션) LoginMemberArgumentResolver와 이 클래스만 고치면 된다.
 */
public final class TestLogin {

    private TestLogin() {}

    public static RequestPostProcessor member(long memberId) {
        return request -> {
            request.addHeader(RequestHeaders.MEMBER_ID, String.valueOf(memberId));
            return request;
        };
    }
}
