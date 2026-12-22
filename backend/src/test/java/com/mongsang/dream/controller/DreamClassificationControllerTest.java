package com.mongsang.dream.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.web.CookieNames;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.ClassificationOutcome;
import com.mongsang.dream.domain.ClassificationSubject;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.dream.service.DreamClassificationService;
import com.mongsang.dream.service.DreamService;
import com.mongsang.support.TestLogin;
import jakarta.servlet.http.Cookie;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HTTP 요청/응답 형식만 검사한다. Service는 가짜(MockitoBean)로 바꾼다. */
@WebMvcTest(DreamClassificationController.class)
class DreamClassificationControllerTest {

    private static final String URL = "/api/dreams/classifications";
    private static final String GUEST_ID = "3f2b8c1e-4a5d-4e6f-8a9b-0c1d2e3f4a5b";
    private static final DreamClassification GOOD_RESULT =
            new DreamClassification(Fortune.GOOD, DreamTag.SUCCESS, "설렘", "좋은 꿈이에요.", "test-model", 85);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DreamClassificationService dreamClassificationService;

    @MockitoBean
    private DreamService dreamService;

    @Test
    @DisplayName("길몽이면 200과 분류, 한국어 태그 이름, 분위기, 풀이를 돌려준다")
    void classifyGood() throws Exception {
        // given
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willReturn(new ClassificationOutcome(GOOD_RESULT, 2));

        // when, then
        mockMvc.perform(classifyRequest("문이 열리는 꿈을 꿨어요").cookie(new Cookie(CookieNames.GUEST_ID, GUEST_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fortune").value("GOOD"))
                .andExpect(jsonPath("$.tag").value("합격 응원"))
                .andExpect(jsonPath("$.mood").value("설렘"))
                .andExpect(jsonPath("$.reading").value("좋은 꿈이에요."))
                .andExpect(jsonPath("$.keptDreamId").value(nullValue()))
                .andExpect(jsonPath("$.remainingToday").value(2))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
        verify(dreamClassificationService)
                .classify(eq("문이 열리는 꿈을 꿨어요"), eq(ClassificationSubject.guest(GUEST_ID)), anyString());
    }

    @Test
    @DisplayName("흉몽이면 태그와 분위기가 null이다")
    void classifyBad() throws Exception {
        // given
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willReturn(new ClassificationOutcome(
                        new DreamClassification(Fortune.BAD, null, null, "무거운 꿈이었네요.", "m", null), 0));

        // when, then
        mockMvc.perform(classifyRequest("쫓기는 꿈을 꿨어요").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fortune").value("BAD"))
                .andExpect(jsonPath("$.tag").value(nullValue()))
                .andExpect(jsonPath("$.mood").value(nullValue()))
                .andExpect(jsonPath("$.remainingToday").value(0));
    }

    @Test
    @DisplayName("비회원 쿠키가 없으면 새로 발급하고 그 ID로 센다")
    void issueGuestCookie() throws Exception {
        // given
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willReturn(new ClassificationOutcome(GOOD_RESULT, 2));

        // when, then
        mockMvc.perform(classifyRequest("문이 열리는 꿈"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString(CookieNames.GUEST_ID + "=")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")));
    }

    @Test
    @DisplayName("비회원 쿠키 값이 UUID가 아니면 버리고 새로 발급한다")
    void replaceInvalidGuestCookie() throws Exception {
        // given
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willReturn(new ClassificationOutcome(GOOD_RESULT, 2));

        // when, then
        mockMvc.perform(classifyRequest("문이 열리는 꿈").cookie(new Cookie(CookieNames.GUEST_ID, "not-a-uuid")))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE));
        verify(dreamClassificationService, never())
                .classify(anyString(), eq(ClassificationSubject.guest("not-a-uuid")), anyString());
    }

    @Test
    @DisplayName("로그인했으면 회원으로 세고 비회원 쿠키를 발급하지 않는다")
    void memberHeader() throws Exception {
        // given
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willReturn(new ClassificationOutcome(GOOD_RESULT, 2));

        // when, then
        mockMvc.perform(classifyRequest("문이 열리는 꿈").with(TestLogin.member(42L)))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
        verify(dreamClassificationService).classify(anyString(), eq(ClassificationSubject.member(42L)), anyString());
    }

    @Test
    @DisplayName("꿈이 5자보다 짧으면 400이고 Service를 부르지 않는다")
    void tooShort() throws Exception {
        mockMvc.perform(classifyRequest("짧은꿈"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("C001"));
        verify(dreamClassificationService, never()).classify(anyString(), any(), anyString());
    }

    @Test
    @DisplayName("꿈이 600자보다 길면 400이다")
    void tooLong() throws Exception {
        mockMvc.perform(classifyRequest("꿈".repeat(601)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("C001"));
    }

    @Test
    @DisplayName("예전 개발용 X-Member-Id 헤더는 로그인으로 보지 않고 비회원으로 센다")
    void memberHeaderIsIgnored() throws Exception {
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willReturn(new ClassificationOutcome(GOOD_RESULT, 2));

        mockMvc.perform(classifyRequest("문이 열리는 꿈").header("X-Member-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.SET_COOKIE));
        verify(dreamClassificationService, never())
                .classify(anyString(), eq(ClassificationSubject.member(1L)), anyString());
    }

    @Test
    @DisplayName("오늘 이미 분류했으면 429와 D001을 돌려준다")
    void alreadyUsed() throws Exception {
        // given
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willThrow(new BusinessException(ErrorCode.CLASSIFICATION_ALREADY_USED_TODAY));

        // when, then
        mockMvc.perform(classifyRequest("문이 열리는 꿈").with(TestLogin.member(1L)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("D001"));
    }

    @Test
    @DisplayName("AI가 실패하면 503과 D003을 돌려준다")
    void aiUnavailable() throws Exception {
        // given
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willThrow(new BusinessException(ErrorCode.CLASSIFICATION_UNAVAILABLE));

        // when, then
        mockMvc.perform(classifyRequest("문이 열리는 꿈").with(TestLogin.member(1L)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("D003"));
    }

    private static MockHttpServletRequestBuilder classifyRequest(String content) {
        String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"");
        return post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"" + escaped + "\"}");
    }

    @Test
    @DisplayName("회원이 같은 꿈을 이미 보관했으면 keptDreamId를, 길몽이면 보관용 표를 함께 준다")
    void classifyWithKeptDreamAndToken() throws Exception {
        // given
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willReturn(new ClassificationOutcome(GOOD_RESULT, 2));
        given(dreamService.findKeptDreamId(7L, "문이 열리는 꿈을 꿨어요")).willReturn(Optional.of(42L));
        given(dreamService.issueClassificationToken("문이 열리는 꿈을 꿨어요", GOOD_RESULT))
                .willReturn(Optional.of("signed-token"));

        // when, then
        mockMvc.perform(classifyRequest("문이 열리는 꿈을 꿨어요").with(TestLogin.member(7L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keptDreamId").value(42))
                .andExpect(jsonPath("$.classificationToken").value("signed-token"));
    }

    @Test
    @DisplayName("비회원은 보관 여부를 찾지 않는다")
    void guestDoesNotLookUpKeptDream() throws Exception {
        // given
        given(dreamClassificationService.classify(anyString(), any(), anyString()))
                .willReturn(new ClassificationOutcome(GOOD_RESULT, 2));

        // when
        mockMvc.perform(classifyRequest("문이 열리는 꿈을 꿨어요").cookie(new Cookie(CookieNames.GUEST_ID, GUEST_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keptDreamId").value(nullValue()));

        // then
        verify(dreamService, never()).findKeptDreamId(anyLong(), anyString());
    }
}
