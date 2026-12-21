package com.mongsang.member.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.member.domain.Member;
import com.mongsang.member.domain.MemberProfile;
import com.mongsang.member.domain.MemberSummary;
import com.mongsang.member.domain.VerificationPurpose;
import com.mongsang.member.service.AuthService;
import com.mongsang.member.service.EmailVerificationService;
import com.mongsang.member.service.MemberSummaryService;
import com.mongsang.support.TestLogin;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MemberSummaryService memberSummaryService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private EmailVerificationService emailVerificationService;

    @Test
    @DisplayName("내 정보는 헤더에 필요한 값을 한 번에 주고, 비밀번호 해시나 이메일은 주지 않는다")
    void me() throws Exception {
        Member member = Member.create("dreamer", "d@test.com", "hash", "별지기", LocalDateTime.now());
        ReflectionTestUtils.setField(member, "id", 1L);
        given(memberSummaryService.summarize(1L))
                .willReturn(new MemberSummary(
                        member,
                        130,
                        true,
                        false,
                        MemberProfile.defaults(1L),
                        Optional.empty(),
                        List.of(DreamTag.SUCCESS, DreamTag.WEALTH)));

        mockMvc.perform(get("/api/auth/me").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.loginId").value("dreamer"))
                .andExpect(jsonPath("$.nickname").value("별지기"))
                .andExpect(jsonPath("$.hasPassword").value(true))
                .andExpect(jsonPath("$.balance").value(130))
                .andExpect(jsonPath("$.checkedInToday").value(true))
                .andExpect(jsonPath("$.hasSellerNews").value(false))
                .andExpect(jsonPath("$.profile.avatar").value("girl"))
                .andExpect(jsonPath("$.flask[0]").value("합격 응원"))
                .andExpect(jsonPath("$.flask[1]").value("풍요"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("로그인하지 않았거나 없는 회원이면 401(C003)")
    void loginRequired() throws Exception {
        given(memberSummaryService.summarize(9L)).willThrow(new BusinessException(ErrorCode.LOGIN_REQUIRED));

        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/me").with(TestLogin.member(9L)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("C003"));
    }

    @Test
    @DisplayName("인증번호 요청은 202이고 번호를 응답에 넣지 않는다. 모르는 까닭은 400")
    void emailVerification() throws Exception {
        mockMvc.perform(post("/api/auth/email-verifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"d@test.com\",\"purpose\":\"SIGNUP\"}"))
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));
        verify(emailVerificationService).request("d@test.com", VerificationPurpose.SIGNUP);
        mockMvc.perform(post("/api/auth/email-verifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"d@test.com\",\"purpose\":\"HACK\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("로그인에 실패하면 401(A002)이고 세션을 만들지 않는다")
    void loginFailed() throws Exception {
        given(authService.login("dreamer", "wrong")).willThrow(new BusinessException(ErrorCode.LOGIN_FAILED));

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginIdOrEmail\":\"dreamer\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("A002"))
                .andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    @DisplayName("로그아웃은 로그인한 회원만, 세션을 버리고 204")
    void logout() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/logout").with(TestLogin.member(1L)))
                .andExpect(status().isNoContent())
                .andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
        mockMvc.perform(post("/api/auth/logout")).andExpect(status().isUnauthorized());
    }
}
