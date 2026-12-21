package com.mongsang.bubble.dto;

import com.mongsang.bubble.domain.PurchaseView;
import java.util.List;

/** 데려온 꿈 목록 (최신순) */
public record PurchaseListResponse(List<PurchaseSummaryResponse> purchases) {

    public static PurchaseListResponse from(List<PurchaseView> views) {
        return new PurchaseListResponse(
                views.stream().map(PurchaseSummaryResponse::from).toList());
    }
}
