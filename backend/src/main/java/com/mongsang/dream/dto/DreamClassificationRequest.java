package com.mongsang.dream.dto;

import com.mongsang.common.policy.DreamPolicy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 오늘의 꿈 분류 요청. 꿈 이야기는 5~600자. */
public record DreamClassificationRequest(
        @NotBlank @Size(min = DreamPolicy.CONTENT_MIN_LENGTH, max = DreamPolicy.CONTENT_MAX_LENGTH)
        String content) {

    /** 이 값은 로그에 남지 않도록 toString에서 꿈 내용을 감춘다. */
    @Override
    public String toString() {
        return "DreamClassificationRequest[content=(" + (content == null ? 0 : content.length()) + " chars)]";
    }
}
