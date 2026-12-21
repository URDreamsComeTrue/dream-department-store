package com.mongsang.member.oauth;

import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 네이버 로그인. 회원 정보는 /v1/nid/me 의 response.id, response.email, response.nickname.
 *
 * <p>네이버는 이메일을 확인했는지 알려 주지 않아서, 같은 이메일의 기존 회원과 자동으로 잇지 않는다.
 */
@Component
public class NaverOAuth2Client extends AbstractOAuth2Client {

    public NaverOAuth2Client(@Qualifier(OAuth2HttpConfig.REST_CLIENT) RestClient restClient) {
        super(restClient);
    }

    @Override
    public SocialProvider provider() {
        return SocialProvider.NAVER;
    }

    @Override
    protected String authorizeEndpoint() {
        return "https://nid.naver.com/oauth2.0/authorize";
    }

    @Override
    protected String tokenEndpoint() {
        return "https://nid.naver.com/oauth2.0/token";
    }

    @Override
    protected String userInfoEndpoint() {
        return "https://openapi.naver.com/v1/nid/me";
    }

    @Override
    protected String scope() {
        return null;
    }

    @Override
    protected boolean sendsStateToTokenEndpoint() {
        return true;
    }

    @Override
    protected SocialProfile toProfile(Map<String, Object> userInfo) {
        Map<String, Object> response = child(userInfo, "response");
        return new SocialProfile(
                SocialProvider.NAVER, text(response, "id"), text(response, "email"), false, text(response, "nickname"));
    }
}
