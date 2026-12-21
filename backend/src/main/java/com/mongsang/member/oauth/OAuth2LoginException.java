package com.mongsang.member.oauth;

/** 제공자와 주고받다가 실패했다. 사용자에게는 "다시 시도해 주세요" 화면으로 보낸다 */
public class OAuth2LoginException extends RuntimeException {

    public OAuth2LoginException(String message) {
        super(message);
    }

    public OAuth2LoginException(String message, Throwable cause) {
        super(message, cause);
    }
}
