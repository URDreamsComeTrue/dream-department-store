package com.mongsang.common.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 로그인 세션을 만들고 지우는 곳. 세션에는 회원 id 하나만 넣는다.
 *
 * <p>세션 id는 HttpOnly 쿠키로만 오가서 브라우저의 JavaScript가 읽을 수 없다. 로그인할 때는 예전 세션을 버리고 새 세션을 만든다.
 * (로그인 전에 남이 심어 둔 세션 id를 로그인 뒤에도 쓰는 "세션 고정" 공격을 막는다)
 */
public final class LoginSession {

    /** 세션 속성 이름. {@link LoginMemberArgumentResolver}가 여기서 회원 id를 읽는다 */
    public static final String MEMBER_ID = "loginMemberId";

    private LoginSession() {}

    /** 로그인: 예전 세션을 버리고 새 세션에 회원 id를 넣는다 */
    public static void login(HttpServletRequest request, long memberId) {
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        request.getSession(true).setAttribute(MEMBER_ID, memberId);
    }

    /** 로그아웃, 탈퇴: 세션을 버린다. 세션이 없으면 아무것도 하지 않는다 */
    public static void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    /** 로그인한 회원 id. 세션이 없거나 로그인하지 않았으면 null */
    public static Long findMemberId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        return session.getAttribute(MEMBER_ID) instanceof Long memberId ? memberId : null;
    }
}
