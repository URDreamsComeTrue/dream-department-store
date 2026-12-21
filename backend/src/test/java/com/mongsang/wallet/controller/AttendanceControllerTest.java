package com.mongsang.wallet.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.support.TestLogin;
import com.mongsang.wallet.domain.AttendanceMonth;
import com.mongsang.wallet.domain.AttendanceResult;
import com.mongsang.wallet.domain.StarCatcherResult;
import com.mongsang.wallet.service.AttendanceService;
import com.mongsang.wallet.service.StarCatcherService;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** 출석과 별빛 잡기 API의 요청/응답 형식 */
@WebMvcTest({AttendanceController.class, StarCatcherController.class})
class AttendanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AttendanceService attendanceService;

    @MockitoBean
    private StarCatcherService starCatcherService;

    @Test
    @DisplayName("출석하면 201과 보상, 연속 일수, 잔액을 돌려준다")
    void checkIn() throws Exception {
        given(attendanceService.checkIn(1L)).willReturn(new AttendanceResult(30, 3, 130));

        mockMvc.perform(post("/api/attendances").with(TestLogin.member(1L)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reward").value(30))
                .andExpect(jsonPath("$.streak").value(3))
                .andExpect(jsonPath("$.balance").value(130));
    }

    @Test
    @DisplayName("오늘 이미 출석했으면 409(W001)")
    void alreadyCheckedIn() throws Exception {
        given(attendanceService.checkIn(1L)).willThrow(new BusinessException(ErrorCode.ALREADY_CHECKED_IN));

        mockMvc.perform(post("/api/attendances").with(TestLogin.member(1L)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("W001"));
    }

    @Test
    @DisplayName("달력은 month를 받아 날짜 목록을 YYYY-MM-DD로 돌려주고, 형식이 틀리면 400")
    void month() throws Exception {
        YearMonth december = YearMonth.of(2026, 12);
        given(attendanceService.findMonth(1L, december))
                .willReturn(new AttendanceMonth(december, List.of(LocalDate.of(2026, 12, 21)), true, 1));

        mockMvc.perform(get("/api/attendances").param("month", "2026-12").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-12"))
                .andExpect(jsonPath("$.dates[0]").value("2026-12-21"))
                .andExpect(jsonPath("$.checkedInToday").value(true))
                .andExpect(jsonPath("$.streak").value(1));
        mockMvc.perform(get("/api/attendances").param("month", "2026-13").with(TestLogin.member(1L)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("별빛 잡기: 오늘 남은 판 수, 한 판 끝내기, 판 수를 다 쓰면 409(W002)")
    void starCatcher() throws Exception {
        given(starCatcherService.remainingPlaysToday(1L)).willReturn(2);
        given(starCatcherService.finishPlay(1L, 12)).willReturn(new StarCatcherResult(12, 1, 112));
        given(starCatcherService.finishPlay(1L, 5))
                .willThrow(new BusinessException(ErrorCode.STAR_CATCHER_DAILY_LIMIT));

        mockMvc.perform(get("/api/me/star-catcher/today").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.remainingPlays").value(2));
        mockMvc.perform(play("{\"caughtStars\":12}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reward").value(12))
                .andExpect(jsonPath("$.remainingPlays").value(1))
                .andExpect(jsonPath("$.balance").value(112));
        mockMvc.perform(play("{\"caughtStars\":5}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("W002"));
    }

    @Test
    @DisplayName("잡은 수가 없거나 음수면 400, 로그인하지 않으면 401")
    void invalidPlay() throws Exception {
        mockMvc.perform(play("{}")).andExpect(status().isBadRequest());
        mockMvc.perform(play("{\"caughtStars\":-1}")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/me/star-catcher/plays")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caughtStars\":3}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(starCatcherService);
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder play(String body) {
        return post("/api/me/star-catcher/plays")
                .with(TestLogin.member(1L))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }
}
