package com.mongsang.member.oauth;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** 소셜 로그인 제공자. 주소에는 소문자(google, kakao, naver)로 쓴다 */
public enum SocialProvider {
    GOOGLE,
    KAKAO,
    NAVER;

    /** 주소의 provider 부분. 모르는 이름이면 빈 값 */
    public static Optional<SocialProvider> fromPath(String path) {
        if (path == null) {
            return Optional.empty();
        }
        String upper = path.strip().toUpperCase(Locale.ROOT);
        return Arrays.stream(values()).filter(p -> p.name().equals(upper)).findFirst();
    }

    public String path() {
        return name().toLowerCase(Locale.ROOT);
    }
}
