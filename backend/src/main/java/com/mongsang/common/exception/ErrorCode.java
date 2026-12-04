package com.mongsang.common.exception;

import org.springframework.http.HttpStatus;

/** 서비스에서 발생하는 비즈니스 오류 목록. 새 오류는 여기에 추가한다. */
public enum ErrorCode {
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "입력값이 올바르지 않습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C002", "서버 내부 오류가 발생했습니다."),

    WALLET_NOT_FOUND(HttpStatus.NOT_FOUND, "W001", "지갑을 찾을 수 없습니다."),
    INSUFFICIENT_STARLIGHT(HttpStatus.CONFLICT, "W002", "별빛이 부족합니다."),
    ALREADY_ATTENDED(HttpStatus.CONFLICT, "W003", "오늘은 이미 출석했습니다."),

    BUBBLE_NOT_FOUND(HttpStatus.NOT_FOUND, "B001", "꿈 방울을 찾을 수 없습니다."),
    BUBBLE_ALREADY_SOLD(HttpStatus.CONFLICT, "B002", "이미 다른 분이 데려간 꿈 방울입니다."),
    CANNOT_BUY_OWN_BUBBLE(HttpStatus.BAD_REQUEST, "B003", "자신이 맡긴 꿈 방울은 데려갈 수 없습니다.");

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
