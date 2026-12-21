package com.mongsang.bubble.domain;

import java.util.List;

/** 진열장 한 페이지. hasNext면 "더 보기" */
public record BubbleSlice(List<Bubble> bubbles, boolean hasNext) {}
