package com.mongsang.bubble.service;

import com.mongsang.bubble.domain.AuctionWin;
import com.mongsang.bubble.domain.Bubble;
import com.mongsang.bubble.domain.BubbleListing;
import com.mongsang.bubble.domain.BubbleSlice;
import com.mongsang.bubble.domain.BubbleStatus;
import com.mongsang.bubble.domain.Purchase;
import com.mongsang.bubble.domain.PurchaseReceipt;
import com.mongsang.bubble.mapper.BubbleMapper;
import com.mongsang.bubble.mapper.PurchaseMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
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
 * 꿈 방울 진열장 (F14 맡기기, F15 목록, F16 데려오기, F17 진열 취소).
 *
 * <p>동시성 규칙
 *
 * <ul>
 *   <li>한 방울은 한 사람만: {@code UPDATE bubble SET status='SOLD' ... WHERE status='ON_SALE'}이 0행이면 이미 팔린 것이다.
 *   <li>한 꿈은 동시에 한 번만 진열: 꿈 상태를 {@code KEPT -> SEALED} 조건부 UPDATE로 바꾼다.
 *   <li>구매자 차감과 판매자 지급은 두 지갑을 member_id 작은 순서로 먼저 잠근 뒤 바꿔 데드락을 막는다.
 *   <li>진열 취소와 구매가 동시에 오면 둘 다 {@code status='ON_SALE'} 조건이라 먼저 온 하나만 성공한다.
 * </ul>
 */
@Service
public class BubbleService {

    private static final Logger log = LoggerFactory.getLogger(BubbleService.class);

    private final BubbleMapper bubbleMapper;
    private final PurchaseMapper purchaseMapper;
    private final DreamService dreamService;
    private final WalletService walletService;
    private final Clock clock;

    public BubbleService(
            BubbleMapper bubbleMapper,
            PurchaseMapper purchaseMapper,
            DreamService dreamService,
            WalletService walletService,
            Clock clock) {
        this.bubbleMapper = bubbleMapper;
        this.purchaseMapper = purchaseMapper;
        this.dreamService = dreamService;
        this.walletService = walletService;
        this.clock = clock;
    }

    /**
     * 꿈을 봉인해 진열장에 맡긴다. 오늘의 꿈에서 바로 맡기면 먼저 보관함에 넣는다. 맡길 때는 별빛을 주지 않는다.
     *
     * <p>길몽만 맡길 수 있고(422 B004), 이미 진열 중이거나 데려간 꿈은 다시 맡길 수 없다(409 B003).
     */
    @Transactional
    public Bubble list(long memberId, BubbleListing listing) {
        Dream dream = listing.fromKeptDream()
                ? dreamService.getMine(memberId, listing.dreamId())
                : dreamService
                        .keep(memberId, listing.content(), listing.classificationToken())
                        .dream();
        if (dream.getFortune() != Fortune.GOOD) {
            throw new BusinessException(ErrorCode.ONLY_GOOD_DREAM_LISTABLE);
        }
        dreamService.seal(memberId, dream.getId());

        Bubble bubble = Bubble.list(
                dream.getId(),
                memberId,
                listing.tag(),
                dream.getMood(),
                listing.messageToBuyer(),
                LocalDateTime.now(clock));
        bubbleMapper.insert(bubble);
        return bubble;
    }

    /**
     * 진열장 목록 (최신순). 진열 중인 방울과, 로그인했으면 내가 데려간 방울도 보여 준다.
     *
     * @param memberId 비회원이면 null
     * @param tag null이면 모든 기운
     */
    public BubbleSlice findShowcase(Long memberId, DreamTag tag, int page, int size) {
        long offset = (long) page * size;
        List<Bubble> bubbles = bubbleMapper.findVisible(memberId, tag, size + 1, offset);
        boolean hasNext = bubbles.size() > size;
        return new BubbleSlice(hasNext ? bubbles.subList(0, size) : bubbles, hasNext);
    }

    /**
     * 방울을 데려온다. 한 트랜잭션에서 방울 팔림, 구매 기록, 구매자 차감, 판매자 지급, 꿈 GIVEN을 모두 한다. 하나라도 실패하면 모두
     * 되돌아간다. (예: 별빛이 모자라면 방울도 다시 진열 중으로)
     */
    @Transactional
    public PurchaseReceipt purchase(long buyerId, long bubbleId, String buyerNote) {
        Bubble bubble = bubbleMapper
                .findById(bubbleId)
                .filter(found -> found.getStatus() != BubbleStatus.WITHDRAWN)
                .orElseThrow(() -> new BusinessException(ErrorCode.BUBBLE_NOT_FOUND));
        if (bubble.isSoldBy(buyerId)) {
            throw new BusinessException(ErrorCode.OWN_BUBBLE_NOT_PURCHASABLE);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (bubbleMapper.markSold(bubbleId, buyerId, now) == 0) {
            throw new BusinessException(ErrorCode.BUBBLE_ALREADY_TAKEN);
        }
        long sellerId = bubble.getSellerId();

        Purchase purchase = Purchase.of(bubbleId, buyerId, sellerId, bubble.getPrice(), buyerNote, now);
        purchaseMapper.insert(purchase);

        walletService.lockInOrder(buyerId, sellerId);
        String tagName = bubble.getTag().getLabel();
        int balance = walletService.spend(
                buyerId, bubble.getPrice(), StarlightReason.PURCHASE, "꿈값 · " + tagName + " 방울", purchase.getId());
        walletService.earn(
                sellerId, bubble.getPrice(), StarlightReason.SALE, "꿈값 받음 · " + tagName + " 방울", purchase.getId());
        dreamService.markGiven(bubble.getDreamId());

        log.info("bubble purchased: bubbleId={}, purchaseId={}", bubbleId, purchase.getId());
        return new PurchaseReceipt(purchase.getId(), bubbleId, bubble.getPrice(), balance);
    }

    /**
     * 낙찰된 꿈을 낙찰자의 "데려온 꿈"으로 만든다. 경매 마감 트랜잭션 안에서 부른다. 별빛과 꿈 상태는 부르는 쪽이 바꾼다.
     *
     * <p>팔린 방울과 구매 기록을 함께 만들어서 봉인 열기, 꿈 효과, 별자리, 판매자 소식, 고마운 마음이 진열장에서 데려온 꿈과 똑같이
     * 동작한다. bubble.auction_id가 UNIQUE라 같은 경매로 두 번 만들 수 없다.
     */
    @Transactional
    public void handOverAuctionWin(AuctionWin win) {
        Bubble bubble = Bubble.wonAtAuction(win);
        bubbleMapper.insert(bubble);
        purchaseMapper.insert(Purchase.of(bubble.getId(), win.buyerId(), win.sellerId(), win.price(), "", win.wonAt()));
    }

    /** 아직 아무도 데려가지 않은 내 방울을 내린다. 꿈은 보관함으로 돌아간다 */
    @Transactional
    public void withdraw(long sellerId, long bubbleId) {
        if (bubbleMapper.withdraw(bubbleId, sellerId) == 0) {
            throw withdrawFailure(sellerId, bubbleId);
        }
        Bubble bubble = bubbleMapper.findById(bubbleId).orElseThrow();
        dreamService.unseal(bubble.getDreamId());
    }

    /** 조건부 UPDATE가 0행이었을 때 이유: 없는(또는 남의, 이미 취소한) 방울인지, 그사이 팔린 방울인지 */
    private BusinessException withdrawFailure(long sellerId, long bubbleId) {
        boolean sold = bubbleMapper
                .findById(bubbleId)
                .filter(bubble -> bubble.isSoldBy(sellerId) && bubble.getStatus() == BubbleStatus.SOLD)
                .isPresent();
        return new BusinessException(sold ? ErrorCode.BUBBLE_TAKEN_NOT_WITHDRAWABLE : ErrorCode.BUBBLE_NOT_FOUND);
    }

    /**
     * 탈퇴: 진열 중인 방울을 거두고, 남은 방울과 구매 기록에서 이 회원 연결을 끊는다. 탈퇴 트랜잭션 안에서 꿈을 지우기 전에 부른다.
     *
     * <p>거두기는 "진열 중일 때만" 조건부 UPDATE라서, 같은 순간 누가 데려가는 중이면 그 구매가 끝난 뒤 판매된 방울로 남는다.
     *
     * <p>잠금 순서: 내 방울을 id 작은 순서로 기본 키(id) 조건 UPDATE로 하나씩 잠근 뒤 나머지를 바꾼다. 예전처럼 {@code WHERE
     * seller_id = ? AND status = 'ON_SALE'} 한 번으로 거두면 MySQL이 인덱스 범위와 그 옆 빈틈(gap)까지 잠글 수 있어서, 같은 순간
     * 방울을 'SOLD'로 바꾸던 구매와 서로를 기다리는 데드락이 났다. 구매도 방울 기본 키 한 행만 먼저 잠그므로 이제 둘 중 먼저 온
     * 쪽이 끝날 때까지 다른 쪽이 기다리기만 한다.
     */
    public void detachForWithdrawal(long memberId) {
        for (long bubbleId : bubbleMapper.findIdsBySeller(memberId)) {
            bubbleMapper.withdraw(bubbleId, memberId);
        }
        bubbleMapper.detachSeller(memberId);
        bubbleMapper.detachBuyer(memberId);
        purchaseMapper.detachSeller(memberId);
        purchaseMapper.detachBuyer(memberId);
    }
}
