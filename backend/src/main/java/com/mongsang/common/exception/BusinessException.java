package com.mongsang.common.exception;

/** 비즈니스 규칙 위반을 나타내는 예외. Service에서 던지고 GlobalExceptionHandler가 응답으로 바꾼다. */
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
