package com.mongsang.dream.dto;

import com.mongsang.common.time.SeoulTime;
import com.mongsang.dream.domain.NightmareNote;
import java.time.OffsetDateTime;

public record NightmareNoteResponse(long id, String content, OffsetDateTime createdAt) {

    public static NightmareNoteResponse from(NightmareNote note) {
        return new NightmareNoteResponse(note.id(), note.content(), SeoulTime.toOffset(note.createdAt()));
    }
}
