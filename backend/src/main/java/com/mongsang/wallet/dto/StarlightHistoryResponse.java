package com.mongsang.wallet.dto;

import com.mongsang.common.time.SeoulTime;
import com.mongsang.wallet.domain.StarlightHistory;
import com.mongsang.wallet.domain.StarlightReason;
import java.time.OffsetDateTime;

/**
 * 별빛 내역 한 줄.
 *
 * @param amount + 지급, - 차감
 * @param type 이유 코드 (ATTENDANCE, PURCHASE ...)
 * @param reason 화면에 그대로 보여 줄 한 줄 (예: "꿈값 · 인연 방울")
 */
public record StarlightHistoryResponse(long id, OffsetDateTime at, int amount, StarlightReason type, String reason) {

    public static StarlightHistoryResponse from(StarlightHistory history) {
        return new StarlightHistoryResponse(
                history.id(),
                SeoulTime.toOffset(history.createdAt()),
                history.amount(),
                history.reason(),
                history.description());
    }
}
