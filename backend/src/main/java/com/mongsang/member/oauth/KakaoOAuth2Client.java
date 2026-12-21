package com.mongsang.member.oauth;

import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 카카오 로그인. 회원 정보는 /v2/user/me 의 id, kakao_account.email, kakao_account.is_email_verified,
 * kakao_account.profile.nickname. 받을 정보(이메일, 닉네임)는 카카오 개발자 콘솔의 동의 항목에서 정한다.
 */
@Component
public class KakaoOAuth2Client extends AbstractOAuth2Client {

    public KakaoOAuth2Client(@Qualifier(OAuth2HttpConfig.REST_CLIENT) RestClient restClient) {
        super(restClient);
    }

    @Override
    public SocialProvider provider() {
        return SocialProvider.KAKAO;
    }

    @Override
    protected String authorizeEndpoint() {
        return "https://kauth.kakao.com/oauth/authorize";
    }

    @Override
    protected String tokenEndpoint() {
        return "https://kauth.kakao.com/oauth/token";
    }

    @Override
    protected String userInfoEndpoint() {
        return "https://kapi.kakao.com/v2/user/me";
    }

    @Override
    protected String scope() {
        return null;
    }

    @Override
    protected SocialProfile toProfile(Map<String, Object> userInfo) {
        Map<String, Object> account = child(userInfo, "kakao_account");
        boolean verified = flag(account, "is_email_valid") && flag(account, "is_email_verified");
        return new SocialProfile(
                SocialProvider.KAKAO,
                text(userInfo, "id"),
                text(account, "email"),
                verified,
                text(child(account, "profile"), "nickname"));
    }
}
