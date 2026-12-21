package com.mongsang.common.web;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * {@link LoginMember}가 붙은 파라미터에 회원 ID를 넣는다. "누가 요청했는지"를 알아내는 코드는 이 클래스 하나에만 둔다.
 *
 * <p>지금은 로그인 기능이 없어서 개발용 X-Member-Id 헤더를 읽는다. 로그인(세션)이 생기면 {@link #findMemberId}만 세션에서
 * 읽도록 바꾸면 된다.
 *
 * <p>헤더가 없거나 숫자가 아니면 "로그인하지 않음"으로 본다. 필수인 곳에서는 401(C003)이 된다.
 */
public class LoginMemberArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        Class<?> type = parameter.getParameterType();
        return parameter.hasParameterAnnotation(LoginMember.class) && (type == long.class || type == Long.class);
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        Long memberId = findMemberId(webRequest);
        LoginMember annotation = parameter.getParameterAnnotation(LoginMember.class);
        boolean required = annotation == null || annotation.required() || parameter.getParameterType() == long.class;
        if (memberId == null && required) {
            throw new BusinessException(ErrorCode.LOGIN_REQUIRED);
        }
        return memberId;
    }

    /** 요청에서 회원 ID를 꺼낸다. 로그인하지 않았으면 null. */
    private static Long findMemberId(NativeWebRequest webRequest) {
        String header = webRequest.getHeader(RequestHeaders.MEMBER_ID);
        if (header == null || header.isBlank()) {
            return null;
        }
        try {
            long memberId = Long.parseLong(header.strip());
            return memberId > 0 ? memberId : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
