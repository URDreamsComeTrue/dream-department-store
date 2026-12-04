package com.mongsang.wallet.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.web.RequestHeaders;
import com.mongsang.wallet.dto.AttendanceResponse;
import com.mongsang.wallet.service.AttendanceService;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** HTTP 요청/응답 형식만 검사한다. Service는 가짜(MockitoBean)로 바꾼다. */
@WebMvcTest(AttendanceController.class)
class AttendanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AttendanceService attendanceService;

    @Test
    @DisplayName("출석 성공 시 201과 받은 별빛, 잔액을 돌려준다")
    void attendSuccess() throws Exception {
        given(attendanceService.attend(1L)).willReturn(new AttendanceResponse(LocalDate.of(2026, 12, 4), 10, 40));

        mockMvc.perform(post("/api/attendances").header(RequestHeaders.MEMBER_ID, 1L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.attendDate").value("2026-12-04"))
                .andExpect(jsonPath("$.reward").value(10))
                .andExpect(jsonPath("$.balance").value(40));
    }

    @Test
    @DisplayName("이미 출석했으면 409와 오류 코드를 돌려준다")
    void attendTwice() throws Exception {
        given(attendanceService.attend(1L)).willThrow(new BusinessException(ErrorCode.ALREADY_ATTENDED));

        mockMvc.perform(post("/api/attendances").header(RequestHeaders.MEMBER_ID, 1L))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("W003"));
    }
}
