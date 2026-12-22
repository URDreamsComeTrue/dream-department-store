package com.mongsang.member.oauth;

import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 세 제공자가 같이 쓰는 OAuth 2.0 "인가 코드" 흐름.
 *
 * <ol>
 *   <li>로그인 화면으로 보낸다 (client_id, redirect_uri, state)
 *   <li>돌아온 code를 토큰 주소에 보내 access token을 받는다 (client_secret은 서버끼리만 오간다)
 *   <li>access token으로 회원 정보를 읽는다
 * </ol>
 *
 * <p>제공자마다 다른 것은 주소와 회원 정보 모양뿐이라 그 부분만 하위 클래스가 정한다.
 */
public abstract class AbstractOAuth2Client implements OAuth2ProviderClient {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    protected AbstractOAuth2Client(RestClient restClient) {
        this.restClient = restClient;
    }

    protected abstract String authorizeEndpoint();

    protected abstract String tokenEndpoint();

    protected abstract String userInfoEndpoint();

    /** 로그인 화면에서 받을 정보 범위. 없으면 null */
    protected abstract String scope();

    protected abstract SocialProfile toProfile(Map<String, Object> userInfo);

    /** 토큰을 받을 때도 state를 보내야 하는 제공자(네이버)만 true */
    protected boolean sendsStateToTokenEndpoint() {
        return false;
    }

    @Override
    public String authorizeUrl(String clientId, String redirectUri, String state) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(authorizeEndpoint())
                .queryParam("response_type", "code")
                .queryParam("client_id", clientId)
                .queryParam("redirect_uri", redirectUri)
                .queryParam("state", state);
        if (scope() != null) {
            builder.queryParam("scope", scope());
        }
        return builder.encode().build().toUriString();
    }

    @Override
    public SocialProfile fetchProfile(OAuth2Properties.Client client, String redirectUri, String code, String state) {
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "authorization_code");
            form.add("client_id", client.clientId());
            form.add("client_secret", client.clientSecret());
            form.add("redirect_uri", redirectUri);
            form.add("code", code);
            if (sendsStateToTokenEndpoint()) {
                form.add("state", state);
            }
            Map<String, Object> token = restClient
                    .post()
                    .uri(tokenEndpoint())
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(form)
                    .retrieve()
                    .body(JSON);
            Object accessToken = token == null ? null : token.get("access_token");
            if (!(accessToken instanceof String value) || value.isBlank()) {
                throw new OAuth2LoginException(provider() + " token response has no access_token");
            }
            Map<String, Object> userInfo = restClient
                    .get()
                    .uri(userInfoEndpoint())
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + value)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JSON);
            if (userInfo == null) {
                throw new OAuth2LoginException(provider() + " user info is empty");
            }
            SocialProfile profile = toProfile(userInfo);
            if (profile.providerUserId() == null || profile.providerUserId().isBlank()) {
                throw new OAuth2LoginException(provider() + " user info has no id");
            }
            return profile;
        } catch (RestClientException e) {
            throw new OAuth2LoginException(provider() + " request failed", e);
        }
    }

    /** JSON 객체 안의 객체. 없거나 객체가 아니면 빈 Map */
    @SuppressWarnings("unchecked")
    protected static Map<String, Object> child(Map<String, Object> parent, String key) {
        return parent.get(key) instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    /** JSON 값을 문자열로. 숫자 id도 문자열로 바꾼다. 없으면 null */
    protected static String text(Map<String, Object> parent, String key) {
        Object value = parent.get(key);
        return value == null ? null : String.valueOf(value);
    }

    protected static boolean flag(Map<String, Object> parent, String key) {
        Object value = parent.get(key);
        return value instanceof Boolean b ? b : "true".equalsIgnoreCase(String.valueOf(value));
    }
}
