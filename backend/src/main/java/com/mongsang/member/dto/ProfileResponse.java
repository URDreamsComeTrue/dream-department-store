package com.mongsang.member.dto;

import com.mongsang.bubble.domain.ActiveEffect;
import com.mongsang.member.domain.MemberProfile;
import java.util.Optional;

/**
 * 캐릭터 꾸미기 값, 안내 NPC, 배경 별자리, 지금 꿈 효과.
 *
 * @param effect 효과가 없으면 null
 */
public record ProfileResponse(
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
        ProfileEffectResponse effect) {

    public static ProfileResponse of(MemberProfile profile, Optional<ActiveEffect> effect) {
        return new ProfileResponse(
                profile.avatar(),
                profile.hair(),
                profile.hairColor(),
                profile.skinTone(),
                profile.eyeColor(),
                profile.outfit(),
                profile.outfitDetail(),
                profile.accessory(),
                profile.guideNpc(),
                profile.selectedConstellation(),
                effect.map(ProfileEffectResponse::from).orElse(null));
    }
}
