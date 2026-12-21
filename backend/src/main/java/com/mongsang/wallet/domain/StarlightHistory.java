package com.mongsang.wallet.domain;

import java.time.LocalDateTime;

/**
 * starlight_history 한 행. 별빛이 움직일 때마다 한 줄씩 쌓는 원장이다. 한 번 쓰면 고치지 않는다.
 *
 * @param amount + 지급, - 차감
 * @param description 화면에 보여 줄 한 줄 (예: "꿈값 · 인연 방울")
 * @param referenceId 관련 purchase/review id. 없으면 null
 */
public record StarlightHistory(
        Long id,
        long memberId,
        int amount,
        StarlightReason reason,
        String description,
        Long referenceId,
        LocalDateTime createdAt) {}
