package com.mongsang.common.web;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * {@link LoginMember}가 붙은 파라미터에 회원 ID를 넣는다. "누가 요청했는지"를 알아내는 코드는 이 클래스 하나에만 둔다.
 *
 * <p>로그인 세션({@link LoginSession})에 든 회원 id를 읽는다. 아이디/비밀번호 로그인과 소셜 로그인이 같은 세션을 쓴다.
 *
 * <p>세션이 없거나 로그인하지 않았으면 "로그인하지 않음"으로 본다. 필수인 곳에서는 401(C003)이 된다.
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
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        return request == null ? null : LoginSession.findMemberId(request);
    }
}
