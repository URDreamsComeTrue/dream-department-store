package com.mongsang.wallet.domain;

/**
 * 별빛 잡기 한 판 결과.
 *
 * @param reward 이번 판 보상
 * @param remainingPlays 오늘 남은 판 수
 * @param balance 받은 뒤 잔액
 */
public record StarCatcherResult(int reward, int remainingPlays, int balance) {}
