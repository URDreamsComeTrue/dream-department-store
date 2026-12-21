package com.mongsang.wallet.dto;

import com.mongsang.wallet.domain.StarlightHistory;
import java.util.List;

/** 최근 별빛 내역 (최신순) */
public record StarlightHistoryListResponse(List<StarlightHistoryResponse> history) {

    public static StarlightHistoryListResponse from(List<StarlightHistory> histories) {
        return new StarlightHistoryListResponse(
                histories.stream().map(StarlightHistoryResponse::from).toList());
    }
}
