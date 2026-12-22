package com.mongsang.auction.domain;

/** 경매 등록 요청. 보관한 꿈이면 dreamId, 오늘의 꿈에서 바로 올리면 content와 classificationToken */
public record AuctionListing(Long dreamId, String content, String classificationToken) {

    public boolean fromKeptDream() {
        return dreamId != null;
    }

    @Override
    public String toString() {
        return "AuctionListing[dreamId=" + dreamId + "]";
    }
}
