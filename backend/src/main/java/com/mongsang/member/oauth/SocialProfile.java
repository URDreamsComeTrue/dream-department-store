package com.mongsang.member.oauth;

/**
 * 제공자가 알려 준 회원 정보.
 *
 * @param providerUserId 제공자 안에서 바뀌지 않는 회원 번호
 * @param email 없을 수 있다(사용자가 제공 동의를 하지 않음)
 * @param emailVerified 제공자가 이메일 주인을 확인했다고 알려 주면 true. true일 때만 같은 이메일의 기존 소셜 회원과 잇는다
 * @param nickname 없을 수 있다
 */
public record SocialProfile(
        SocialProvider provider, String providerUserId, String email, boolean emailVerified, String nickname) {

    /** 이메일이 로그에 남지 않도록 빼고 보여 준다 */
    @Override
    public String toString() {
        return "SocialProfile[provider=" + provider + "]";
    }
}
