package com.mongsang.member.oauth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** 제공자 세 곳과 주고받는 요청과 응답 해석을 가짜 서버(MockRestServiceServer)로 확인한다 */
class OAuth2ClientsTest {

    private static final OAuth2Properties.Client CLIENT = new OAuth2Properties.Client("client-id", "client-secret");
    private static final String REDIRECT = "http://localhost:5173/api/auth/oauth2/google/callback";

    private MockRestServiceServer server;
    private RestClient restClient;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
    }

    @Test
    @DisplayName("로그인 화면 주소에는 client_id, 돌아올 주소, state, 범위가 들어간다")
    void authorizeUrl() {
        String url = new GoogleOAuth2Client(restClient).authorizeUrl("client-id", REDIRECT, "state-1");

        assertThat(url)
                .startsWith("https://accounts.google.com/o/oauth2/v2/auth?")
                .contains("response_type=code")
                .contains("client_id=client-id")
                .contains("redirect_uri=http://localhost:5173/api/auth/oauth2/google/callback")
                .contains("state=state-1")
                .contains("scope=openid%20email%20profile");
    }

    @Test
    @DisplayName("구글: code를 토큰으로 바꾸고 userinfo의 sub, email, email_verified, name을 읽는다")
    void google() {
        server.expect(requestTo("https://oauth2.googleapis.com/token"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content()
                        .formDataContains(java.util.Map.of(
                                "grant_type", "authorization_code",
                                "code", "code-1",
                                "client_secret", "client-secret",
                                "redirect_uri", REDIRECT)))
                .andRespond(withSuccess("{\"access_token\":\"at-1\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://openidconnect.googleapis.com/v1/userinfo"))
                .andExpect(header("Authorization", "Bearer at-1"))
                .andRespond(withSuccess(
                        "{\"sub\":\"g-1\",\"email\":\"d@gmail.com\",\"email_verified\":true,\"name\":\"별지기\"}",
                        MediaType.APPLICATION_JSON));

        SocialProfile profile = new GoogleOAuth2Client(restClient).fetchProfile(CLIENT, REDIRECT, "code-1", "s");

        assertThat(profile).isEqualTo(new SocialProfile(SocialProvider.GOOGLE, "g-1", "d@gmail.com", true, "별지기"));
        server.verify();
    }

    @Test
    @DisplayName("카카오: 숫자 id를 문자열로, 이메일은 유효하고 확인됐을 때만 확인된 것으로 본다")
    void kakao() {
        server.expect(requestTo("https://kauth.kakao.com/oauth/token"))
                .andRespond(withSuccess("{\"access_token\":\"at-2\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://kapi.kakao.com/v2/user/me"))
                .andRespond(withSuccess(
                        "{\"id\":123456789,\"kakao_account\":{\"email\":\"k@kakao.com\",\"is_email_valid\":true,"
                                + "\"is_email_verified\":true,\"profile\":{\"nickname\":\"카카오꿈\"}}}",
                        MediaType.APPLICATION_JSON));

        SocialProfile profile = new KakaoOAuth2Client(restClient).fetchProfile(CLIENT, REDIRECT, "code", "s");

        assertThat(profile)
                .isEqualTo(new SocialProfile(SocialProvider.KAKAO, "123456789", "k@kakao.com", true, "카카오꿈"));
    }

    @Test
    @DisplayName("네이버: 토큰 요청에 state도 보내고, response 안의 값을 읽는다. 이메일은 확인된 것으로 보지 않는다")
    void naver() {
        server.expect(requestTo("https://nid.naver.com/oauth2.0/token"))
                .andExpect(content().formDataContains(java.util.Map.of("state", "state-9")))
                .andRespond(withSuccess("{\"access_token\":\"at-3\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://openapi.naver.com/v1/nid/me"))
                .andRespond(withSuccess(
                        "{\"resultcode\":\"00\",\"response\":{\"id\":\"n-1\",\"email\":\"n@naver.com\","
                                + "\"nickname\":\"네이버꿈\"}}",
                        MediaType.APPLICATION_JSON));

        SocialProfile profile = new NaverOAuth2Client(restClient).fetchProfile(CLIENT, REDIRECT, "code", "state-9");

        assertThat(profile).isEqualTo(new SocialProfile(SocialProvider.NAVER, "n-1", "n@naver.com", false, "네이버꿈"));
    }

    @Test
    @DisplayName("제공자가 거절하거나 access_token이 없으면 OAuth2LoginException")
    void failures() {
        server.expect(requestTo("https://oauth2.googleapis.com/token")).andRespond(withStatus(HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> new GoogleOAuth2Client(restClient).fetchProfile(CLIENT, REDIRECT, "bad", "s"))
                .isInstanceOf(OAuth2LoginException.class);

        server.reset();
        server.expect(requestTo("https://oauth2.googleapis.com/token"))
                .andRespond(withSuccess("{\"error\":\"invalid_grant\"}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> new GoogleOAuth2Client(restClient).fetchProfile(CLIENT, REDIRECT, "bad", "s"))
                .isInstanceOf(OAuth2LoginException.class);
    }
}
