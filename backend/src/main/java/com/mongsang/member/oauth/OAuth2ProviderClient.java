package com.mongsang.member.oauth;

/** 제공자 하나와 이야기하는 곳. 테스트에서는 가짜로 바꿔 끼운다 */
public interface OAuth2ProviderClient {

    SocialProvider provider();

    /** 제공자의 로그인 화면 주소 */
    String authorizeUrl(String clientId, String redirectUri, String state);

    /**
     * 돌아온 code를 access token으로 바꾸고 회원 정보를 읽는다.
     *
     * @throws OAuth2LoginException 제공자가 거절했거나 응답이 이상할 때
     */
    SocialProfile fetchProfile(OAuth2Properties.Client client, String redirectUri, String code, String state);
}
