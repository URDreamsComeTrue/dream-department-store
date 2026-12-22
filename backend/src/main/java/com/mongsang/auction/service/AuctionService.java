package com.mongsang.auction.service;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.AuctionBoard;
import com.mongsang.auction.domain.AuctionListing;
import com.mongsang.auction.mapper.AuctionMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.AuctionPolicy;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.dream.service.DreamService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 특별관 경매 등록, 조회, 내리기, 탈퇴할 때 정리. (입찰은 {@link BidService}, 마감은 {@link AuctionSettlementService})
 *
 * <p>동시성 규칙
 *
 * <ul>
 *   <li>한 꿈은 진열장과 특별관을 통틀어 한 곳에만: 꿈 상태를 {@code KEPT -> AUCTIONED} 조건부 UPDATE로 바꾼다.
 *   <li>입찰이 들어온 경매는 내릴 수 없다: 내리기는 {@code bid_count = 0} 조건부 UPDATE라 입찰과 겹쳐도 하나만 성공한다.
 *   <li>이미 있는 경매를 바꿀 때는 경매 행을 먼저, 꿈 행을 나중에 바꾼다. (모두 같은 순서라 데드락이 없다)
 * </ul>
 */
@Service
public class AuctionService {

    private static final Logger log = LoggerFactory.getLogger(AuctionService.class);

    private final AuctionMapper auctionMapper;
    private final DreamService dreamService;
    private final Clock clock;

    public AuctionService(AuctionMapper auctionMapper, DreamService dreamService, Clock clock) {
        this.auctionMapper = auctionMapper;
        this.dreamService = dreamService;
        this.clock = clock;
    }

    /**
     * 길몽을 경매에 올린다. 오늘의 꿈에서 바로 올리면 먼저 보관함에 넣는다.
     *
     * <p>길몽만 올릴 수 있고(422 X002), 이미 진열 중이거나 경매 중이거나 데려간 꿈은 올릴 수 없다(409 B003).
     */
    @Transactional
    public Auction open(long memberId, AuctionListing listing) {
        Dream dream = listing.fromKeptDream()
                ? dreamService.getMine(memberId, listing.dreamId())
                : dreamService
                        .keep(memberId, listing.content(), listing.classificationToken())
                        .dream();
        if (dream.getFortune() != Fortune.GOOD) {
            throw new BusinessException(ErrorCode.ONLY_GOOD_DREAM_AUCTIONABLE);
        }
        dreamService.putOnAuction(memberId, dream.getId());

        Auction auction = Auction.open(memberId, dream, now());
        auctionMapper.insert(auction);
        log.info("auction opened: auctionId={}, endsAt={}", auction.getId(), auction.getEndsAt());
        return auction;
    }

    /** 특별관 화면: 진행 중인 경매와 최근 마감된 경매. 비회원도 볼 수 있다 */
    public AuctionBoard getBoard() {
        return new AuctionBoard(
                auctionMapper.findOpen(now(), AuctionPolicy.OPEN_LIST_SIZE),
                auctionMapper.findEnded(AuctionPolicy.ENDED_LIST_SIZE));
    }

    /** 내 꿈 보관함 카드에 붙일 진행 중 경매. 꿈 id -> 경매 */
    public Map<Long, Auction> findOpenByDreamIds(List<Long> dreamIds) {
        if (dreamIds.isEmpty()) {
            return Map.of();
        }
        return auctionMapper.findOpenByDreamIds(dreamIds).stream()
                .collect(Collectors.toMap(Auction::getDreamId, Function.identity()));
    }

    /** 입찰이 없는 내 경매를 내린다. 꿈은 보관함으로 돌아간다 */
    @Transactional
    public void cancel(long memberId, long auctionId) {
        if (auctionMapper.cancel(auctionId, memberId, now()) == 0) {
            throw cancelFailure(memberId, auctionId);
        }
        Auction auction = auctionMapper.findById(auctionId).orElseThrow();
        dreamService.returnFromAuction(auction.getDreamId());
    }

    /** 조건부 UPDATE가 0행이었을 때 이유: 없는(또는 남의) 경매인지, 이미 끝났는지, 입찰이 들어왔는지 */
    private BusinessException cancelFailure(long memberId, long auctionId) {
        Auction auction = auctionMapper
                .findById(auctionId)
                .filter(found -> found.isSoldBy(memberId))
                .orElseThrow(() -> new BusinessException(ErrorCode.AUCTION_NOT_FOUND));
        return new BusinessException(auction.isOpenAt(now()) ? ErrorCode.AUCTION_HAS_BID : ErrorCode.AUCTION_CLOSED);
    }

    /**
     * 탈퇴 1단계: 입찰이 없는 내 경매는 내린다. 입찰이 들어온 내 경매가 있거나 내가 최고 입찰자면 탈퇴할 수 없다(409 X008).
     *
     * <p>탈퇴 트랜잭션에서 다른 것보다 먼저 부른다. 마감(경매 -> 지갑)과 같은 순서로 잠가야 데드락이 없다.
     */
    public void closeForLeave(long memberId) {
        requireNotLeading(memberId);
        for (long auctionId : auctionMapper.findOpenIdsBySeller(memberId)) {
            if (auctionMapper.cancelWithoutBid(auctionId) == 0) {
                throw new BusinessException(ErrorCode.AUCTION_IN_PROGRESS);
            }
        }
    }

    /**
     * 탈퇴 2단계: 내 지갑을 잠근 뒤 부른다. 입찰도 내 지갑을 잠가야 끝나므로, 여기서 다시 보면 1단계 뒤에 끼어든 내 입찰까지 잡힌다.
     *
     * <p>끝난 경매에서는 내 연결만 끊는다. 남은 내 꿈의 경매 기록은 꿈과 함께 지워진다.
     */
    public void detachForLeave(long memberId) {
        requireNotLeading(memberId);
        auctionMapper.detachSeller(memberId);
        auctionMapper.detachBidder(memberId);
    }

    private void requireNotLeading(long memberId) {
        if (auctionMapper.existsOpenLedBy(memberId)) {
            throw new BusinessException(ErrorCode.AUCTION_IN_PROGRESS);
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
