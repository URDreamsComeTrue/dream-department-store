package com.mongsang.dream.domain;

/**
 * 꿈 보관 결과.
 *
 * @param dream 보관된 꿈
 * @param created 이번에 새로 만들었으면 true, 같은 내용이 이미 있어서 기존 꿈을 돌려줬으면 false
 */
public record DreamKeepResult(Dream dream, boolean created) {}
