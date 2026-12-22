package com.mongsang.auction.service;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.Bid;
import com.mongsang.auction.domain.BidResult;
import com.mongsang.auction.mapper.AuctionMapper;
import com.mongsang.auction.mapper.BidMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 입찰. 입찰하는 순간 총 입찰가를 지갑에서 빼서 맡아 두고(예치), 밀려난 직전 최고 입찰자에게는 맡긴 금액을 바로 돌려준다.
 *
 * <p>그래서 진행 중인 경매마다 "지금 최고 입찰가"만큼만 맡겨져 있고, 낙찰받고 별빛이 모자라는 일이 없다.
 *
 * <p>동시성 규칙: 경매 행을 {@code FOR UPDATE}로 잠근 뒤 현재가를 보고 판단한다. 같은 경매의 입찰, 마감은 한 줄로 서므로 두 사람이
 * 같은 현재가를 보고 입찰해도 늦은 쪽은 새 현재가로 다시 검사받는다. 잠금 순서는 항상 경매 -> 지갑(작은 회원 id부터)이다.
 */
@Service
public class BidService {

    private static final Logger log = LoggerFactory.getLogger(BidService.class);

    private final AuctionMapper auctionMapper;
    private final BidMapper bidMapper;
    private final WalletService walletService;
    private final Clock clock;

    public BidService(AuctionMapper auctionMapper, BidMapper bidMapper, WalletService walletService, Clock clock) {
        this.auctionMapper = auctionMapper;
        this.bidMapper = bidMapper;
        this.walletService = walletService;
        this.clock = clock;
    }

    /**
     * 입찰한다.
     *
     * @param amount 현재가에 더할 금액이 아니라 총 입찰가
     */
    @Transactional
    public BidResult bid(long memberId, long auctionId, int amount) {
        Auction auction = auctionMapper
                .findByIdForUpdate(auctionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUCTION_NOT_FOUND));
        // 시각은 잠근 뒤에 읽는다. 앞 요청을 기다리는 동안 마감 시각이 지났을 수 있다.
        LocalDateTime now = LocalDateTime.now(clock);
        validate(auction, memberId, amount, now);

        int balance = moveDeposit(auction, memberId, amount);
        auctionMapper.updateHighestBid(auctionId, memberId, amount);
        bidMapper.insert(new Bid(auctionId, memberId, amount, now));

        log.info("bid placed: auctionId={}, amount={}", auctionId, amount);
        return new BidResult(auctionMapper.findById(auctionId).orElseThrow(), balance);
    }

    private static void validate(Auction auction, long memberId, int amount, LocalDateTime now) {
        if (!auction.isOpenAt(now)) {
            throw new BusinessException(ErrorCode.AUCTION_CLOSED);
        }
        if (auction.isSoldBy(memberId)) {
            throw new BusinessException(ErrorCode.OWN_AUCTION_NOT_BIDDABLE);
        }
        if (auction.isLedBy(memberId)) {
            throw new BusinessException(ErrorCode.ALREADY_HIGHEST_BIDDER);
        }
        if (amount < auction.minimumNextBid()) {
            throw new BusinessException(ErrorCode.BID_TOO_LOW);
        }
    }

    /** 내 입찰금을 맡고, 직전 최고 입찰자가 있으면 맡긴 금액을 돌려준다. @return 내 잔액 */
    private int moveDeposit(Auction auction, long memberId, int amount) {
        String bubbleName = auction.getTag().getLabel() + " 꿈방울";
        Long previousBidderId = auction.getHighestBidderId();
        if (previousBidderId == null) {
            return walletService.spend(
                    memberId, amount, StarlightReason.AUCTION_BID, "입찰금 맡김 · " + bubbleName, auction.getId());
        }
        walletService.lockInOrder(memberId, previousBidderId);
        int balance = walletService.spend(
                memberId, amount, StarlightReason.AUCTION_BID, "입찰금 맡김 · " + bubbleName, auction.getId());
        walletService.earn(
                previousBidderId,
                auction.getHighestBid(),
                StarlightReason.AUCTION_REFUND,
                "입찰금 돌려받음 · " + bubbleName,
                auction.getId());
        return balance;
    }
}
