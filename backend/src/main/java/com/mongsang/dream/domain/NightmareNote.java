package com.mongsang.dream.domain;

import java.time.LocalDateTime;

/** nightmare_note 한 행. 벽난로에 접어 둔 흉몽 쪽지. 불에 던지면 행을 지운다. */
public record NightmareNote(Long id, long memberId, String content, LocalDateTime createdAt) {

    /** 쪽지 내용이 로그에 남지 않도록 내용은 빼고 보여 준다. */
    @Override
    public String toString() {
        return "NightmareNote[id=" + id + ", memberId=" + memberId + "]";
    }
}
