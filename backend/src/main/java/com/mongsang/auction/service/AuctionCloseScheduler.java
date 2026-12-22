package com.mongsang.auction.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 몇 초마다 마감 시각이 지난 경매를 찾아 정리한다. 앞 작업이 끝난 뒤부터 시간을 재므로(fixedDelay) 작업이 겹치지 않는다.
 *
 * <p>통합 테스트에서는 mongsang.auction.auto-close=false로 끄고 정리 메서드를 직접 부른다.
 */
@Component
@ConditionalOnProperty(name = "mongsang.auction.auto-close", havingValue = "true", matchIfMissing = true)
public class AuctionCloseScheduler {

    private static final Logger log = LoggerFactory.getLogger(AuctionCloseScheduler.class);

    private final AuctionSettlementService auctionSettlementService;

    public AuctionCloseScheduler(AuctionSettlementService auctionSettlementService) {
        this.auctionSettlementService = auctionSettlementService;
    }

    @Scheduled(fixedDelayString = "${mongsang.auction.close-interval:5s}")
    public void closeDueAuctions() {
        for (long auctionId : auctionSettlementService.findDueIds()) {
            try {
                auctionSettlementService.settle(auctionId);
            } catch (RuntimeException e) {
                // 한 경매의 실패가 다른 경매의 마감을 막지 않게 한다. 실패한 경매는 OPEN으로 남아 다음 차례에 다시 시도한다.
                log.error("auction settlement failed: auctionId={}", auctionId, e);
            }
        }
    }
}
