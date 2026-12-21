package com.mongsang.member.domain;

import com.mongsang.bubble.domain.ActiveEffect;
import com.mongsang.dream.domain.DreamTag;
import java.util.List;
import java.util.Optional;

/**
 * 헤더와 첫 화면을 그리는 데 필요한 내 정보 한 묶음 (GET /auth/me).
 *
 * @param hasSellerNews 읽지 않은 판매자 소식이 있으면 true (MY 옆 점)
 * @param flask 꿈병에 쌓인 방울 기운 (데려온 순서, 오래된 것부터)
 */
public record MemberSummary(
        Member member,
        int balance,
        boolean checkedInToday,
        boolean hasSellerNews,
        MemberProfile profile,
        Optional<ActiveEffect> effect,
        List<DreamTag> flask) {

    public MemberSummary {
        flask = List.copyOf(flask);
    }
}
