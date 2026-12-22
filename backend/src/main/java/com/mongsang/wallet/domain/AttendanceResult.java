package com.mongsang.wallet.domain;

/**
 * 출석 결과.
 *
 * @param reward 이번에 받은 별빛
 * @param streak 오늘을 포함한 연속 출석 일수
 * @param balance 받은 뒤 잔액
 */
public record AttendanceResult(int reward, int streak, int balance) {}
