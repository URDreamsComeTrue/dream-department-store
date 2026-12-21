package com.mongsang.support;

import com.mongsang.common.web.LoginSession;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Controller 테스트에서 "이 회원으로 로그인한 요청"을 만든다. 로그인 세션에 회원 id를 넣어 둔다.
 *
 * <pre>
 * mockMvc.perform(get("/api/wallets/me").with(TestLogin.member(1L)))
 * </pre>
 *
 * <p>로그인 방식이 바뀌면 LoginSession, LoginMemberArgumentResolver와 이 클래스만 고치면 된다.
 */
public final class TestLogin {

    private TestLogin() {}

    public static RequestPostProcessor member(long memberId) {
        return request -> {
            request.getSession(true).setAttribute(LoginSession.MEMBER_ID, memberId);
            return request;
        };
    }
}
