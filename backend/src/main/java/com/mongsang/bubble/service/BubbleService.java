package com.mongsang.bubble.service;

import com.mongsang.bubble.domain.Bubble;
import com.mongsang.bubble.domain.Purchase;
import com.mongsang.bubble.dto.BubblePurchaseResponse;
import com.mongsang.bubble.mapper.BubbleMapper;
import com.mongsang.bubble.mapper.PurchaseMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BubbleService {

    private final BubbleMapper bubbleMapper;
    private final PurchaseMapper purchaseMapper;
    private final WalletService walletService;

    public BubbleService(BubbleMapper bubbleMapper, PurchaseMapper purchaseMapper, WalletService walletService) {
        this.bubbleMapper = bubbleMapper;
        this.purchaseMapper = purchaseMapper;
        this.walletService = walletService;
    }

    /**
     * 꿈 방울을 데려간다(구매).
     *
     * <p>순서: 방울 판매 완료 처리 -> 구매 기록 생성 -> 구매자 별빛 차감 -> 판매자 별빛 지급. 하나라도 실패하면 @Transactional이 전부 되돌린다.
     */
    @Transactional
    public BubblePurchaseResponse purchase(long bubbleId, long buyerId) {
        Bubble bubble =
                bubbleMapper.findById(bubbleId).orElseThrow(() -> new BusinessException(ErrorCode.BUBBLE_NOT_FOUND));
        if (bubble.isSoldBy(buyerId)) {
            throw new BusinessException(ErrorCode.CANNOT_BUY_OWN_BUBBLE);
        }
        if (bubbleMapper.markSoldIfOnSale(bubbleId, buyerId) == 0) {
            throw new BusinessException(ErrorCode.BUBBLE_ALREADY_SOLD);
        }
        Purchase purchase = new Purchase(bubbleId, buyerId, bubble.getSellerId(), bubble.getPrice());
        purchaseMapper.insert(purchase);
        long purchaseId = purchase.getId();
        int buyerBalance = transferStarlight(buyerId, bubble.getSellerId(), bubble.getPrice(), bubbleId);
        return new BubblePurchaseResponse(purchaseId, bubbleId, bubble.getPrice(), buyerBalance);
    }

    /**
     * 구매자에게서 판매자에게 별빛을 옮기고, 구매자의 남은 잔액을 돌려준다.
     *
     * <p>데드락 방지: A가 B의 방울을 사는 동시에 B가 A의 방울을 사면, 두 트랜잭션이 지갑 행을 서로 반대 순서로 잠가 영원히 기다릴 수
     * 있다. 항상 member_id가 작은 지갑부터 바꾸면 잠그는 순서가 같아져서 이 문제가 생기지 않는다.
     */
    private int transferStarlight(long buyerId, long sellerId, int price, long bubbleId) {
        if (buyerId < sellerId) {
            int buyerBalance = walletService.spend(buyerId, price, StarlightReason.BUBBLE_PURCHASE, bubbleId);
            walletService.earn(sellerId, price, StarlightReason.BUBBLE_SALE, bubbleId);
            return buyerBalance;
        }
        walletService.earn(sellerId, price, StarlightReason.BUBBLE_SALE, bubbleId);
        return walletService.spend(buyerId, price, StarlightReason.BUBBLE_PURCHASE, bubbleId);
    }
}
