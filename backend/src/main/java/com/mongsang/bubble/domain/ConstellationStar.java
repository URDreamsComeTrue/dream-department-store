package com.mongsang.bubble.domain;

import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;

/** constellation_star 한 행. 별이 된 데려온 꿈 하나 */
public record ConstellationStar(
        Long id, long memberId, long purchaseId, DreamTag tag, String mood, LocalDateTime createdAt) {}
