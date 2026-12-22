package com.mongsang.auction.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** @param amount 현재가에 더할 금액이 아니라 총 입찰가 */
public record BidCreateRequest(@NotNull @Positive Integer amount) {}
