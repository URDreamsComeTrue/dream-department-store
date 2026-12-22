package com.mongsang.member.domain;

import com.mongsang.common.policy.MemberPolicy;
import java.time.LocalDateTime;

/**
 * member_profile 한 행. 캐릭터 꾸미기, 안내 NPC, 배경 별자리. 행이 없는 회원은 {@link #defaults}로 본다.
 *
 * @param selectedConstellation 배경으로 고른 별자리의 기운 이름. 없으면 빈 문자열
 * @param sellerNewsSeenAt 판매자 소식을 마지막으로 읽은 시각. 읽은 적 없으면 null
 */
public record MemberProfile(
        long memberId,
        String avatar,
        String hair,
        String hairColor,
        String skinTone,
        String eyeColor,
        String outfit,
        String outfitDetail,
        String accessory,
        String guideNpc,
        String selectedConstellation,
        LocalDateTime sellerNewsSeenAt) {

    public static MemberProfile defaults(long memberId) {
        var d = MemberPolicy.DEFAULT_PROFILE;
        return new MemberProfile(
                memberId,
                d.get("avatar"),
                d.get("hair"),
                d.get("hairColor"),
                d.get("skinTone"),
                d.get("eyeColor"),
                d.get("outfit"),
                d.get("outfitDetail"),
                d.get("accessory"),
                d.get("guideNpc"),
                "",
                null);
    }
}
