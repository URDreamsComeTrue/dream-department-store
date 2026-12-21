package com.mongsang.bubble.domain;

/** review_reaction 한 행. 여러 고마운 마음의 반응을 한 번에 읽을 때 쓴다 */
public record ReviewReactionRow(long reviewId, ReviewReaction reaction) {}
