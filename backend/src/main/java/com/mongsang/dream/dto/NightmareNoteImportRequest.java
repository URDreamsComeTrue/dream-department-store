package com.mongsang.dream.dto;

import com.mongsang.common.policy.DreamPolicy;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 로그인 전에 브라우저에 접어 둔 쪽지들 */
public record NightmareNoteImportRequest(
        @NotNull @Size(max = DreamPolicy.NOTE_MAX_COUNT) List<@NotNull String> contents) {

    @Override
    public String toString() {
        return "NightmareNoteImportRequest[size=" + (contents == null ? 0 : contents.size()) + "]";
    }
}
