package com.mongsang.member.dto;

import com.mongsang.bubble.domain.ActiveEffect;
import com.mongsang.common.time.SeoulTime;
import java.time.OffsetDateTime;

/** 지금 캐릭터 주변에 나타나는 꿈 효과 */
public record ProfileEffectResponse(long purchaseId, String tag, OffsetDateTime effectUntil) {

    public static ProfileEffectResponse from(ActiveEffect effect) {
        return new ProfileEffectResponse(
                effect.purchaseId(), effect.tag().getLabel(), SeoulTime.toOffset(effect.effectUntil()));
    }
}
