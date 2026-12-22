package com.mongsang.auction.domain;

/**
 * 입찰 결과.
 *
 * @param auction 내 입찰이 반영된 경매
 * @param balance 입찰금을 맡긴 뒤 내 별빛 잔액
 */
public record BidResult(Auction auction, int balance) {}
