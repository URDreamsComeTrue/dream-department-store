package com.mongsang.wallet.controller;

import com.mongsang.common.web.RequestHeaders;
import com.mongsang.wallet.dto.AttendanceResponse;
import com.mongsang.wallet.service.AttendanceService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/api/attendances")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse attend(@RequestHeader(RequestHeaders.MEMBER_ID) long memberId) {
        return attendanceService.attend(memberId);
    }
}
