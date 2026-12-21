package com.mongsang.bubble.dto;

import com.mongsang.common.policy.BubblePolicy;
import jakarta.validation.constraints.Size;

/** 데려오기. buyerNote는 "어떤 날을 앞두고 있나요?" 사연 (선택, 60자) */
public record BubblePurchaseRequest(
        @Size(max = BubblePolicy.BUYER_NOTE_MAX_LENGTH) String buyerNote) {}
