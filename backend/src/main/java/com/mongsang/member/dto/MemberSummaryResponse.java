package com.mongsang.member.dto;

import com.mongsang.dream.domain.DreamTag;
import com.mongsang.member.domain.MemberSummary;
import java.util.List;

/**
 * GET /auth/me 응답. 헤더를 그리는 데 필요한 값을 한 번에 준다.
 *
 * @param loginId 소셜 회원은 null
 * @param hasPassword 아이디/비밀번호 회원이면 true (탈퇴할 때 비밀번호를 묻는지)
 * @param flask 꿈병에 쌓인 방울 기운 이름 (오래된 것부터)
 */
public record MemberSummaryResponse(
        long id,
        String loginId,
        String nickname,
        boolean hasPassword,
        int balance,
        boolean checkedInToday,
        boolean hasSellerNews,
        ProfileResponse profile,
        List<String> flask) {

    public static MemberSummaryResponse from(MemberSummary summary) {
        return new MemberSummaryResponse(
                summary.member().getId(),
                summary.member().getLoginId(),
                summary.member().getNickname(),
                summary.member().hasPassword(),
                summary.balance(),
                summary.checkedInToday(),
                summary.hasSellerNews(),
                ProfileResponse.of(summary.profile(), summary.effect()),
                summary.flask().stream().map(DreamTag::getLabel).toList());
    }
}
