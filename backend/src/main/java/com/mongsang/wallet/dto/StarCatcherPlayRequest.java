package com.mongsang.wallet.dto;

import com.mongsang.common.policy.StarlightPolicy;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** 끝까지 한 별빛 잡기 한 판. 보상은 서버가 min(20, caughtStars)로 계산한다 */
public record StarCatcherPlayRequest(
        @NotNull @Min(0) @Max(StarlightPolicy.STAR_CATCHER_MAX_CAUGHT)
        Integer caughtStars) {}
