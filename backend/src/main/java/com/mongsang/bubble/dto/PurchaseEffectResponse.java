package com.mongsang.bubble.dto;

import java.time.OffsetDateTime;

/** 꿈 효과가 끝나는 시각 */
public record PurchaseEffectResponse(OffsetDateTime effectUntil) {}
