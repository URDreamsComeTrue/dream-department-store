package com.mongsang.bubble.dto;

import com.mongsang.bubble.domain.BubbleStatus;

public record BubbleWithdrawResponse(long bubbleId, BubbleStatus status) {}
