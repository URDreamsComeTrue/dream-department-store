package com.mongsang.dream.domain;

/** 상태별 내 꿈 개수 한 줄 (보관함 필터 칩 옆 숫자) */
public record DreamStatusCount(DreamStatus status, int count) {}
