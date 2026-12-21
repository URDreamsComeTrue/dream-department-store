package com.mongsang.dream.dto;

import jakarta.validation.constraints.NotNull;

/** 쪽지 한 장. 길이(앞뒤 공백 빼고 2~300자)는 Service가 확인한다 */
public record NightmareNoteCreateRequest(@NotNull String content) {

    @Override
    public String toString() {
        return "NightmareNoteCreateRequest[content=(hidden)]";
    }
}
