package com.mongsang.dream.dto;

import com.mongsang.dream.domain.NightmareNote;
import java.util.List;

/** 내 쪽지 목록 (최신순) */
public record NightmareNoteListResponse(List<NightmareNoteResponse> notes) {

    public static NightmareNoteListResponse from(List<NightmareNote> notes) {
        return new NightmareNoteListResponse(
                notes.stream().map(NightmareNoteResponse::from).toList());
    }
}
