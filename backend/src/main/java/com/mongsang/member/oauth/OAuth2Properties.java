package com.mongsang.member.oauth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 소셜 로그인 설정. application.yml의 mongsang.oauth2.* 값이 들어온다. client-secret은 환경 변수로만 넣고 커밋하지 않는다.
 *
 * @param baseUrl 브라우저가 보는 서비스 주소 (예: http://localhost:5173). 제공자에 등록하는 돌아올 주소는 baseUrl +
 *     /api/auth/oauth2/{provider}/callback 이다
 * @param successPath 로그인에 성공하면 보낼 화면 경로
 * @param failurePath 실패하면 보낼 화면 경로 (?socialError=코드가 붙는다)
 */
@ConfigurationProperties(prefix = "mongsang.oauth2")
public record OAuth2Properties(
        String baseUrl, String successPath, String failurePath, Client google, Client kakao, Client naver) {

    public OAuth2Properties {
        baseUrl = baseUrl == null ? "" : baseUrl.replaceAll("/+$", "");
        successPath = successPath == null || successPath.isBlank() ? "/" : successPath;
        failurePath = failurePath == null || failurePath.isBlank() ? "/" : failurePath;
        google = google == null ? new Client(null, null) : google;
        kakao = kakao == null ? new Client(null, null) : kakao;
        naver = naver == null ? new Client(null, null) : naver;
    }

    public Client clientOf(SocialProvider provider) {
        return switch (provider) {
            case GOOGLE -> google;
            case KAKAO -> kakao;
            case NAVER -> naver;
        };
    }

    public String callbackUrl(SocialProvider provider) {
        return baseUrl + "/api/auth/oauth2/" + provider.path() + "/callback";
    }

    /** 제공자에 등록한 앱 정보. 비밀 값이 로그에 남지 않도록 toString에서 가린다 */
    public record Client(String clientId, String clientSecret) {

        public boolean isConfigured() {
            return clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank();
        }

        @Override
        public String toString() {
            return "Client[clientId=" + clientId + ", clientSecret=***]";
        }
    }
}
