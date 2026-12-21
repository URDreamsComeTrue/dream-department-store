package com.mongsang.member.controller;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.web.LoginSession;
import com.mongsang.member.oauth.OAuth2LoginException;
import com.mongsang.member.oauth.OAuth2Properties;
import com.mongsang.member.oauth.OAuth2ProviderClient;
import com.mongsang.member.oauth.SocialProfile;
import com.mongsang.member.oauth.SocialProvider;
import com.mongsang.member.service.SocialLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * 소셜 로그인(구글, 카카오, 네이버). 화면은 버튼을 누르면 브라우저를 /start 로 이동시키기만 하면 된다.
 *
 * <ol>
 *   <li>/start: 무작위 state를 세션에 넣고 제공자 로그인 화면으로 보낸다
 *   <li>/callback: 제공자가 code와 state를 들고 돌려보낸다. state가 세션 값과 같아야만 진행한다 (다른 사이트가 만든 로그인
 *       요청을 끼워 넣는 CSRF 방지). 성공하면 세션을 새로 만들고 화면으로 보낸다
 * </ol>
 *
 * <p>실패하면 JSON 대신 실패 화면(failurePath?socialError=코드)으로 보낸다. 브라우저 이동 중이라 화면이 오류를 보여 줘야 하기 때문이다.
 */
@RestController
@RequestMapping("/api/auth/oauth2")
public class SocialLoginController {

    private static final Logger log = LoggerFactory.getLogger(SocialLoginController.class);
    private static final String STATE_ATTRIBUTE = "oauth2State.";
    private static final int STATE_BYTES = 32;

    private final Map<SocialProvider, OAuth2ProviderClient> clients = new EnumMap<>(SocialProvider.class);
    private final OAuth2Properties properties;
    private final SocialLoginService socialLoginService;
    private final SecureRandom random = new SecureRandom();

    public SocialLoginController(
            List<OAuth2ProviderClient> clients, OAuth2Properties properties, SocialLoginService socialLoginService) {
        clients.forEach(client -> this.clients.put(client.provider(), client));
        this.properties = properties;
        this.socialLoginService = socialLoginService;
    }

    @GetMapping("/{provider}/start")
    public ResponseEntity<Void> start(@PathVariable String provider, HttpServletRequest request) {
        SocialProvider socialProvider = parse(provider);
        OAuth2Properties.Client client = properties.clientOf(socialProvider);
        if (!client.isConfigured() || !clients.containsKey(socialProvider)) {
            return redirectToFailure("unavailable");
        }
        String state = newState();
        request.getSession(true).setAttribute(STATE_ATTRIBUTE + socialProvider.name(), state);
        String url = clients.get(socialProvider)
                .authorizeUrl(client.clientId(), properties.callbackUrl(socialProvider), state);
        return redirect(url);
    }

    @GetMapping("/{provider}/callback")
    public ResponseEntity<Void> callback(
            @PathVariable String provider,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error,
            HttpServletRequest request) {
        SocialProvider socialProvider = parse(provider);
        String expectedState = takeState(request, socialProvider);
        if (error != null) {
            // 사용자가 제공자 화면에서 "취소"를 눌렀다
            return redirectToFailure("cancelled");
        }
        if (code == null || state == null || expectedState == null || !same(expectedState, state)) {
            return redirectToFailure("state");
        }
        OAuth2Properties.Client client = properties.clientOf(socialProvider);
        if (!client.isConfigured() || !clients.containsKey(socialProvider)) {
            return redirectToFailure("unavailable");
        }
        try {
            SocialProfile profile = clients.get(socialProvider)
                    .fetchProfile(client, properties.callbackUrl(socialProvider), code, state);
            long memberId = socialLoginService.loginOrSignup(profile);
            LoginSession.login(request, memberId);
            return redirect(properties.baseUrl() + properties.successPath());
        } catch (OAuth2LoginException e) {
            log.warn("social login failed: provider={}, reason={}", socialProvider, e.getMessage());
            return redirectToFailure("failed");
        }
    }

    private static SocialProvider parse(String provider) {
        return SocialProvider.fromPath(provider).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT));
    }

    /** 세션의 state를 꺼내고 바로 지운다 (한 번만 쓰도록) */
    private static String takeState(HttpServletRequest request, SocialProvider provider) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(STATE_ATTRIBUTE + provider.name());
        session.removeAttribute(STATE_ATTRIBUTE + provider.name());
        return value instanceof String s ? s : null;
    }

    private String newState() {
        byte[] bytes = new byte[STATE_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static boolean same(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private ResponseEntity<Void> redirectToFailure(String reason) {
        String url = UriComponentsBuilder.fromUriString(properties.baseUrl() + properties.failurePath())
                .queryParam("socialError", reason)
                .build()
                .toUriString();
        return redirect(url);
    }

    private static ResponseEntity<Void> redirect(String url) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .header(HttpHeaders.LOCATION, URI.create(url).toString())
                .build();
    }
}
