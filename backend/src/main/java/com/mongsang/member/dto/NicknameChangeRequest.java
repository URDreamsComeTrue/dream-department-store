package com.mongsang.member.dto;

import jakarta.validation.constraints.NotNull;

/** 닉네임 바꾸기. 길이(앞뒤 공백 빼고 2~16자)는 Service가 확인한다 */
public record NicknameChangeRequest(@NotNull String nickname) {}
