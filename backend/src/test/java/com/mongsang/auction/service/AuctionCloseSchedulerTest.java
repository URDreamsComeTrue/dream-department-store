package com.mongsang.auction.service;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuctionCloseSchedulerTest {

    @Test
    @DisplayName("경매 하나를 정리하다 실패해도 나머지 경매는 정리한다")
    void oneFailureDoesNotStopOthers() {
        AuctionSettlementService settlementService = mock(AuctionSettlementService.class);
        given(settlementService.findDueIds()).willReturn(List.of(1L, 2L));
        given(settlementService.settle(1L)).willThrow(new IllegalStateException("boom"));

        new AuctionCloseScheduler(settlementService).closeDueAuctions();

        verify(settlementService).settle(2L);
    }
}
