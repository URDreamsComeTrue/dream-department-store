package com.mongsang.dream.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.web.RequestHeaders;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamKeepResult;
import com.mongsang.dream.domain.DreamListFilter;
import com.mongsang.dream.domain.DreamSlice;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.dream.service.DreamService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** 보관함 API의 HTTP 요청/응답 형식만 검사한다. Service는 가짜(MockitoBean)로 바꾼다. */
@WebMvcTest(DreamController.class)
class DreamControllerTest {

    private static final String URL = "/api/me/dreams";
    private static final String MEMBER = "1";
    private static final Dream DREAM = Dream.keep(
            1L,
            "문이 열리는 꿈을 꿨어요",
            new DreamClassification(Fortune.GOOD, DreamTag.SUCCESS, "설렘", "좋은 꿈이에요.", "m"),
            LocalDateTime.of(2026, 12, 21, 9, 0));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DreamService dreamService;

    @Test
    @DisplayName("새로 보관하면 201과 꿈을 돌려준다. 기운은 한국어 이름이다")
    void keepCreated() throws Exception {
        given(dreamService.keep(1L, "문이 열리는 꿈을 꿨어요", "token")).willReturn(new DreamKeepResult(DREAM, true));

        mockMvc.perform(post(URL)
                        .header(RequestHeaders.MEMBER_ID, MEMBER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"문이 열리는 꿈을 꿨어요\",\"classificationToken\":\"token\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("문이 열리는 꿈을 꿨어요"))
                .andExpect(jsonPath("$.fortune").value("GOOD"))
                .andExpect(jsonPath("$.tag").value("합격 응원"))
                .andExpect(jsonPath("$.status").value("KEPT"));
    }

    @Test
    @DisplayName("이미 보관한 내용이면 200으로 기존 꿈을 돌려준다")
    void keepExisting() throws Exception {
        given(dreamService.keep(1L, "문이 열리는 꿈을 꿨어요", "token")).willReturn(new DreamKeepResult(DREAM, false));

        mockMvc.perform(post(URL)
                        .header(RequestHeaders.MEMBER_ID, MEMBER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"문이 열리는 꿈을 꿨어요\",\"classificationToken\":\"token\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("회원 헤더가 없으면 401(C003)이다")
    void loginRequired() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("C003"));
        verifyNoInteractions(dreamService);
    }

    @Test
    @DisplayName("표가 없거나 꿈이 너무 짧으면 400이다")
    void keepValidation() throws Exception {
        mockMvc.perform(post(URL)
                        .header(RequestHeaders.MEMBER_ID, MEMBER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"문이 열리는 꿈을 꿨어요\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(URL)
                        .header(RequestHeaders.MEMBER_ID, MEMBER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"짧음\",\"classificationToken\":\"token\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(dreamService);
    }

    @Test
    @DisplayName("목록은 필터, 페이지를 받아 꿈 목록과 다음 페이지 여부를 돌려준다")
    void findMyDreams() throws Exception {
        given(dreamService.findMyDreams(1L, DreamListFilter.LISTED, 1, 10))
                .willReturn(new DreamSlice(List.of(DREAM), true));

        mockMvc.perform(get(URL).header(RequestHeaders.MEMBER_ID, MEMBER)
                        .param("filter", "LISTED")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dreams[0].tag").value("합격 응원"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    @DisplayName("필터를 생략하면 전체, 첫 페이지, 20개다")
    void findMyDreamsDefaults() throws Exception {
        given(dreamService.findMyDreams(1L, DreamListFilter.ALL, 0, 20)).willReturn(new DreamSlice(List.of(), false));

        mockMvc.perform(get(URL).header(RequestHeaders.MEMBER_ID, MEMBER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dreams").isEmpty())
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("모르는 필터, 음수 페이지, 너무 큰 size는 400이다")
    void findMyDreamsInvalidParams() throws Exception {
        mockMvc.perform(get(URL).header(RequestHeaders.MEMBER_ID, MEMBER).param("filter", "SOLD"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(URL).header(RequestHeaders.MEMBER_ID, MEMBER).param("page", "-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(URL).header(RequestHeaders.MEMBER_ID, MEMBER).param("size", "101"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(dreamService);
    }

    @Test
    @DisplayName("삭제하면 204, 없는 꿈이면 404(D004)다")
    void deleteDream() throws Exception {
        mockMvc.perform(delete(URL + "/10").header(RequestHeaders.MEMBER_ID, MEMBER))
                .andExpect(status().isNoContent());
        verify(dreamService).delete(1L, 10L);

        willThrow(new BusinessException(ErrorCode.DREAM_NOT_FOUND))
                .given(dreamService)
                .delete(1L, 11L);
        mockMvc.perform(delete(URL + "/11").header(RequestHeaders.MEMBER_ID, MEMBER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("D004"));
    }
}
