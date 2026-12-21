package com.mongsang.wallet.dto;

import com.mongsang.wallet.domain.AttendanceResult;

/** 출석 결과. balance로 헤더의 별빛을 바로 갱신한다 */
public record AttendanceCheckInResponse(int reward, int streak, int balance) {

    public static AttendanceCheckInResponse from(AttendanceResult result) {
        return new AttendanceCheckInResponse(result.reward(), result.streak(), result.balance());
    }
}
