package com.mongsang.dream.dto;

import com.mongsang.common.time.SeoulTime;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamStatus;
import com.mongsang.dream.domain.Fortune;
import java.time.OffsetDateTime;

/**
 * 보관함의 꿈 한 개.
 *
 * @param tag 기운의 한국어 이름 (예: "합격 응원")
 * @param status KEPT 보관 중, SEALED 진열 중, GIVEN 데려감
 */
public record DreamResponse(
        Long id,
        String content,
        Fortune fortune,
        String tag,
        String mood,
        String reading,
        DreamStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

    public static DreamResponse from(Dream dream) {
        return new DreamResponse(
                dream.getId(),
                dream.getContent(),
                dream.getFortune(),
                dream.getTag() == null ? null : dream.getTag().getLabel(),
                dream.getMood(),
                dream.getReading(),
                dream.getStatus(),
                SeoulTime.toOffset(dream.getCreatedAt()),
                SeoulTime.toOffset(dream.getUpdatedAt()));
    }
}
