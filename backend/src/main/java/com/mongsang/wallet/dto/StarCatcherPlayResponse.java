package com.mongsang.wallet.dto;

import com.mongsang.wallet.domain.StarCatcherResult;

public record StarCatcherPlayResponse(int reward, int remainingPlays, int balance) {

    public static StarCatcherPlayResponse from(StarCatcherResult result) {
        return new StarCatcherPlayResponse(result.reward(), result.remainingPlays(), result.balance());
    }
}
