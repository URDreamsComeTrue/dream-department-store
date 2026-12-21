package com.mongsang.member.domain;

import java.util.List;

/**
 * 마이페이지 별자리 탭 전체.
 *
 * @param constellations 기운 6종 (순서 고정)
 * @param selectedConstellation 배경으로 고른 별자리의 기운 이름. 없으면 빈 문자열
 */
public record ConstellationBoard(List<Constellation> constellations, String selectedConstellation) {}
