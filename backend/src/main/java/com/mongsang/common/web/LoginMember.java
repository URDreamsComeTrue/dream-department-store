package com.mongsang.common.web;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Controller 파라미터에 붙이면 "지금 요청한 회원의 ID"를 넣어 준다.
 *
 * <pre>
 * public WalletResponse findMyWallet(&#64;LoginMember long memberId) { ... }
 * public X classify(&#64;LoginMember(required = false) Long memberId) { ... } // 비회원이면 null
 * </pre>
 *
 * <p>회원을 어떻게 알아내는지는 {@link LoginMemberArgumentResolver} 한 곳에만 적혀 있다. 지금은 임시로 X-Member-Id 헤더를
 * 읽고, 로그인 기능이 생기면 그 클래스만 세션을 읽도록 바꾼다. Controller 코드는 바꿀 필요가 없다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface LoginMember {

    /** true(기본)면 로그인하지 않은 요청을 401로 막는다. false면 비회원일 때 null을 넣는다(파라미터 타입은 Long). */
    boolean required() default true;
}
