package com.mongsang.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 서비스에서 발생하는 비즈니스 오류 목록. 새 오류는 여기에 추가한다.
 *
 * <p>공통 오류는 C, 도메인 오류는 도메인별 접두어를 쓴다. (예: 지갑 W001, 꿈 방울 B001)
 */
public enum ErrorCode {
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "입력값이 올바르지 않습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C002", "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
