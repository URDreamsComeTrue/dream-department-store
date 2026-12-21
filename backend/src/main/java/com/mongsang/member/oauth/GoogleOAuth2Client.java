package com.mongsang.member.oauth;

import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** 구글 로그인. 회원 정보는 OpenID Connect userinfo (sub, email, email_verified, name) */
@Component
public class GoogleOAuth2Client extends AbstractOAuth2Client {

    public GoogleOAuth2Client(@Qualifier(OAuth2HttpConfig.REST_CLIENT) RestClient restClient) {
        super(restClient);
    }

    @Override
    public SocialProvider provider() {
        return SocialProvider.GOOGLE;
    }

    @Override
    protected String authorizeEndpoint() {
        return "https://accounts.google.com/o/oauth2/v2/auth";
    }

    @Override
    protected String tokenEndpoint() {
        return "https://oauth2.googleapis.com/token";
    }

    @Override
    protected String userInfoEndpoint() {
        return "https://openidconnect.googleapis.com/v1/userinfo";
    }

    @Override
    protected String scope() {
        return "openid email profile";
    }

    @Override
    protected SocialProfile toProfile(Map<String, Object> userInfo) {
        return new SocialProfile(
                SocialProvider.GOOGLE,
                text(userInfo, "sub"),
                text(userInfo, "email"),
                flag(userInfo, "email_verified"),
                text(userInfo, "name"));
    }
}
