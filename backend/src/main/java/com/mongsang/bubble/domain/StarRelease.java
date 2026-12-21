package com.mongsang.bubble.domain;

import com.mongsang.dream.domain.DreamTag;

/**
 * 별로 놓아준 결과.
 *
 * @param starCount 이 기운의 내 별 수 (이번 별 포함)
 * @param needed 별자리 완성에 필요한 별 수
 * @param completed 별자리를 완성했으면 true
 */
public record StarRelease(long starId, DreamTag tag, int starCount, int needed, boolean completed) {}
