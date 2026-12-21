package com.mongsang.dream.classifier;

/**
 * AI 분류가 실패했을 때 던진다. (호출 실패, 시간 초과, 키 미설정, 규칙에 맞지 않는 응답)
 *
 * <p>메시지에는 꿈 내용을 넣지 않는다. 로그로 남을 수 있기 때문이다.
 */
public class DreamClassifierException extends RuntimeException {

    public DreamClassifierException(String message) {
        super(message);
    }

    public DreamClassifierException(String message, Throwable cause) {
        super(message, cause);
    }
}
