package com.mongsang.wallet.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** star_catcher_play 한 행. 끝까지 한 별빛 잡기 한 판이다. */
public record StarCatcherPlay(
        Long id, long memberId, LocalDate playDate, int caughtStars, int reward, LocalDateTime createdAt) {}
