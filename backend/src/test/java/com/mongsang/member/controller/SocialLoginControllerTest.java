package com.mongsang.member.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.common.web.LoginSession;
import com.mongsang.member.oauth.OAuth2Properties;
import com.mongsang.member.oauth.OAuth2ProviderClient;
import com.mongsang.member.oauth.SocialProfile;
import com.mongsang.member.oauth.SocialProvider;
import com.mongsang.member.service.SocialLoginService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(SocialLoginController.class)
@Import(SocialLoginControllerTest.Config.class)
class SocialLoginControllerTest {

    private static final String BASE = "http://localhost:5173";
    private static final SocialProfile PROFILE =
            new SocialProfile(SocialProvider.GOOGLE, "g-1", "d@gmail.com", true, "별지기");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SocialLoginService socialLoginService;

    @Autowired
    private OAuth2ProviderClient googleClient;

    @Test
    @DisplayName("start는 state를 세션에 넣고 제공자 로그인 화면으로 보낸다")
    void start() throws Exception {
        given(googleClient.authorizeUrl(eq("google-id"), eq(BASE + "/api/auth/oauth2/google/callback"), anyString()))
                .willReturn("https://accounts.google.com/o/oauth2/v2/auth?x=1");

        MvcResult result = mockMvc.perform(get("/api/auth/oauth2/google/start"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://accounts.google.com/o/oauth2/v2/auth?x=1"))
                .andReturn();
        assertThat(result.getRequest().getSession(false).getAttribute("oauth2State.GOOGLE"))
                .isInstanceOf(String.class);
    }

    @Test
    @DisplayName("설정이 없는 제공자(카카오)는 실패 화면으로, 모르는 제공자는 400")
    void unavailable() throws Exception {
        mockMvc.perform(get("/api/auth/oauth2/kakao/start"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", BASE + "/?socialError=unavailable"));
        mockMvc.perform(get("/api/auth/oauth2/facebook/start")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("state가 세션 값과 다르거나 없으면 제공자를 부르지 않고 실패 화면으로 보낸다")
    void stateMismatch() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("oauth2State.GOOGLE", "expected");

        mockMvc.perform(get("/api/auth/oauth2/google/callback")
                        .session(session)
                        .param("code", "c")
                        .param("state", "forged"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", BASE + "/?socialError=state"));
        mockMvc.perform(get("/api/auth/oauth2/google/callback")
                        .param("code", "c")
                        .param("state", "x"))
                .andExpect(header().string("Location", BASE + "/?socialError=state"));
        verifyNoInteractions(socialLoginService);
    }

    @Test
    @DisplayName("state가 맞으면 회원을 정하고 새 세션으로 로그인한 뒤 화면으로 보낸다. state는 한 번만 쓸 수 있다")
    void callbackSuccess() throws Exception {
        given(googleClient.fetchProfile(
                        new OAuth2Properties.Client("google-id", "google-secret"),
                        BASE + "/api/auth/oauth2/google/callback",
                        "code-1",
                        "state-1"))
                .willReturn(PROFILE);
        given(socialLoginService.loginOrSignup(PROFILE)).willReturn(7L);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("oauth2State.GOOGLE", "state-1");

        MvcResult result = mockMvc.perform(get("/api/auth/oauth2/google/callback")
                        .session(session)
                        .param("code", "code-1")
                        .param("state", "state-1"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", BASE + "/"))
                .andReturn();

        assertThat(session.isInvalid()).isTrue();
        assertThat(result.getRequest().getSession(false).getAttribute(LoginSession.MEMBER_ID))
                .isEqualTo(7L);
    }

    @TestConfiguration
    static class Config {

        /** Controller가 만들어질 때 provider()를 부르므로 미리 정해 둔 가짜 */
        @Bean
        OAuth2ProviderClient googleClient() {
            OAuth2ProviderClient client = Mockito.mock(OAuth2ProviderClient.class);
            given(client.provider()).willReturn(SocialProvider.GOOGLE);
            return client;
        }

        @Bean
        OAuth2Properties oauth2Properties() {
            return new OAuth2Properties(
                    BASE + "/", "/", "/", new OAuth2Properties.Client("google-id", "google-secret"), null, null);
        }
    }
}
