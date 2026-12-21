package com.mongsang.member.dto;

import com.mongsang.member.domain.ProfileChange;

/** 캐릭터 꾸미기. 보낸 항목만 바뀐다. selectedConstellation에 ""를 보내면 배경을 비운다 */
public record ProfileUpdateRequest(
        String avatar,
        String hair,
        String hairColor,
        String skinTone,
        String eyeColor,
        String outfit,
        String outfitDetail,
        String accessory,
        String guideNpc,
        String selectedConstellation) {

    public ProfileChange toChange() {
        return new ProfileChange(
                avatar,
                hair,
                hairColor,
                skinTone,
                eyeColor,
                outfit,
                outfitDetail,
                accessory,
                guideNpc,
                selectedConstellation);
    }
}
