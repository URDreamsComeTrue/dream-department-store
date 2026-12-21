package com.mongsang.bubble.dto;

import java.util.List;

/**
 * 고마운 마음 보내기.
 *
 * @param reactions 반응 코드 (LIKED, HELPED, GOOD_THING, CALMED). 없어도 된다
 * @param message 감사 한마디 (80자까지). 반응도 한마디도 없으면 400이다. 규칙은 Service가 확인한다
 */
public record ReviewSendRequest(List<String> reactions, String message) {}
