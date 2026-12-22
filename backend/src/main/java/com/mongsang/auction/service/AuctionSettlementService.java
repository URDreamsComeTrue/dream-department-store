package com.mongsang.auction.service;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.AuctionStatus;
import com.mongsang.auction.mapper.AuctionMapper;
import com.mongsang.bubble.domain.AuctionWin;
import com.mongsang.bubble.service.BubbleService;
import com.mongsang.common.policy.AuctionPolicy;
import com.mongsang.dream.service.DreamService;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 마감 시각이 지난 경매 정리.
 *
 * <ul>
 *   <li>입찰이 있으면 낙찰: 맡아 둔 입찰금 전액을 판매자에게 주고, 꿈은 낙찰자의 "데려온 꿈"이 된다. 낙찰자의 별빛은 입찰할 때 이미
 *       빠졌으므로 여기서는 건드리지 않는다.
 *   <li>입찰이 없으면 유찰: 꿈이 판매자 보관함으로 돌아간다.
 * </ul>
 *
 * <p>경매 행을 잠근 뒤 아직 OPEN인지 다시 보므로, 서버가 여러 대라 같은 경매를 동시에 정리해도 별빛은 한 번만 지급된다.
 */
@Service
public class AuctionSettlementService {

    private static final Logger log = LoggerFactory.getLogger(AuctionSettlementService.class);

    private final AuctionMapper auctionMapper;
    private final BubbleService bubbleService;
    private final DreamService dreamService;
    private final WalletService walletService;
    private final Clock clock;

    public AuctionSettlementService(
            AuctionMapper auctionMapper,
            BubbleService bubbleService,
            DreamService dreamService,
            WalletService walletService,
            Clock clock) {
        this.auctionMapper = auctionMapper;
        this.bubbleService = bubbleService;
        this.dreamService = dreamService;
        this.walletService = walletService;
        this.clock = clock;
    }

    /** 마감 시각이 지났는데 아직 정리하지 않은 경매 id (먼저 마감된 순) */
    public List<Long> findDueIds() {
        return auctionMapper.findDueIds(LocalDateTime.now(clock), AuctionPolicy.SETTLE_BATCH_SIZE);
    }

    /**
     * 경매 하나를 정리한다. 경매마다 트랜잭션을 따로 써서, 하나가 실패해도 나머지는 정리된다.
     *
     * @return 이번에 정리했으면 true, 이미 정리됐거나 아직 마감 전이면 false
     */
    @Transactional
    public boolean settle(long auctionId) {
        Auction auction = auctionMapper.findByIdForUpdate(auctionId).orElse(null);
        LocalDateTime now = LocalDateTime.now(clock);
        if (auction == null || auction.getStatus() != AuctionStatus.OPEN || auction.isOpenAt(now)) {
            return false;
        }
        if (auction.getHighestBidderId() == null) {
            auctionMapper.close(auctionId, AuctionStatus.UNSOLD);
            dreamService.returnFromAuction(auction.getDreamId());
        } else {
            sell(auction, now);
        }
        log.info("auction settled: auctionId={}, bidCount={}", auctionId, auction.getBidCount());
        return true;
    }

    private void sell(Auction auction, LocalDateTime now) {
        auctionMapper.close(auction.getId(), AuctionStatus.SOLD);
        walletService.earn(
                auction.getSellerId(),
                auction.getHighestBid(),
                StarlightReason.AUCTION_SALE,
                "낙찰금 받음 · " + auction.getTag().getLabel() + " 꿈방울",
                auction.getId());
        dreamService.markWon(auction.getDreamId());
        bubbleService.handOverAuctionWin(new AuctionWin(
                auction.getId(),
                auction.getDreamId(),
                auction.getSellerId(),
                auction.getHighestBidderId(),
                auction.getTag(),
                auction.getMood(),
                auction.getHighestBid(),
                now));
    }
}
