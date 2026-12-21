package com.mongsang.member.domain;

/**
 * 프로필 바꾸기 요청. null인 항목은 그대로 둔다. selectedConstellation이 빈 문자열이면 배경을 비운다.
 *
 * <p>값이 고를 수 있는 목록에 있는지는 Service가 MemberPolicy로 확인한다.
 */
public record ProfileChange(
        String avatar,
        String hair,
        String hairColor,
        String skinTone,
        String eyeColor,
        String outfit,
        String outfitDetail,
        String accessory,
        String guideNpc,
        String selectedConstellation) {}
