package com.mongsang.dream.dto;

import com.mongsang.common.policy.DreamPolicy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 꿈 보관 요청.
 *
 * @param content 꿈 이야기 (분류할 때 보낸 내용과 같아야 한다)
 * @param classificationToken 분류 응답으로 받은 표
 */
public record DreamKeepRequest(
        @NotBlank @Size(min = DreamPolicy.CONTENT_MIN_LENGTH, max = DreamPolicy.CONTENT_MAX_LENGTH)
        String content,

        @NotBlank String classificationToken) {

    /** 꿈 내용이 로그에 남지 않도록 감춘다. */
    @Override
    public String toString() {
        return "DreamKeepRequest[content=(" + (content == null ? 0 : content.length()) + " chars)]";
    }
}
