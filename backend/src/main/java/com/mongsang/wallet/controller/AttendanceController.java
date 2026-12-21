package com.mongsang.wallet.controller;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.web.LoginMember;
import com.mongsang.wallet.dto.AttendanceCheckInResponse;
import com.mongsang.wallet.dto.AttendanceMonthResponse;
import com.mongsang.wallet.service.AttendanceService;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 출석 달력과 출석하기 (별빛 수첩) */
@RestController
@RequestMapping("/api/attendances")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    /** month는 "2026-12" 형식. 없으면 이번 달 */
    @GetMapping
    public AttendanceMonthResponse findMonth(@LoginMember long memberId, @RequestParam(required = false) String month) {
        YearMonth target = month == null || month.isBlank() ? attendanceService.currentMonth() : parseMonth(month);
        return AttendanceMonthResponse.from(attendanceService.findMonth(memberId, target));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceCheckInResponse checkIn(@LoginMember long memberId) {
        return AttendanceCheckInResponse.from(attendanceService.checkIn(memberId));
    }

    private static YearMonth parseMonth(String month) {
        try {
            return YearMonth.parse(month.strip());
        } catch (DateTimeParseException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
}
