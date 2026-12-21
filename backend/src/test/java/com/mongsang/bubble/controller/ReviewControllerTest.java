package com.mongsang.bubble.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.bubble.service.ReviewService;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.support.TestLogin;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReviewController.class)
class ReviewControllerTest {

    private static final String URL = "/api/me/purchases/7/review";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewService reviewService;

    @Test
    @DisplayName("보내면 201과 보상 받은 뒤 잔액을 준다")
    void send() throws Exception {
        given(reviewService.send(1L, 7L, List.of("LIKED", "HELPED"), "고마워요")).willReturn(110);

        mockMvc.perform(post(URL)
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reactions\":[\"LIKED\",\"HELPED\"],\"message\":\"고마워요\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(110));
    }

    @Test
    @DisplayName("별이 되지 않은 꿈은 422(R001), 이미 보냈으면 409(R002), 비로그인은 401")
    void failures() throws Exception {
        given(reviewService.send(1L, 7L, List.of("LIKED"), null))
                .willThrow(new BusinessException(ErrorCode.REVIEW_NOT_STAR));
        given(reviewService.send(2L, 7L, List.of("LIKED"), null))
                .willThrow(new BusinessException(ErrorCode.REVIEW_ALREADY_SENT));
        String body = "{\"reactions\":[\"LIKED\"]}";

        mockMvc.perform(post(URL)
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("R001"));
        mockMvc.perform(post(URL)
                        .with(TestLogin.member(2L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("R002"));
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }
}
