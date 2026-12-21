package com.mongsang.bubble.domain;

import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;

/** 지금 캐릭터 주변에 나타나는 꿈 효과 */
public record ActiveEffect(long purchaseId, DreamTag tag, LocalDateTime effectUntil) {}
