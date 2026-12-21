package com.mongsang.bubble.service;

import com.mongsang.bubble.domain.PurchaseStatus;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.bubble.domain.Review;
import com.mongsang.bubble.domain.ReviewReaction;
import com.mongsang.bubble.mapper.ReviewMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.BubblePolicy;
import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/**
 * 고마운 마음 전하기 (F25). 별이 된 데려온 꿈에 한 번, 반응과 감사 한마디를 보내면 구매자와 판매자가 별빛을 받는다.
 *
 * <p>한 번만 보내지는 것은 review.purchase_id UNIQUE가 보장한다. "보냈는지 먼저 보고 넣기"는 동시에 두 번 누르면 둘 다 통과할
 * 수 있어서, 넣다가 UNIQUE에 걸리면 409로 바꾸고 트랜잭션 전체(보상 포함)를 되돌린다.
 *
 * <p>트랜잭션을 {@link TransactionOperations}로 직접 연다. 판매자 id는 지갑을 잠그기 전에 알아야 하는데, 그 조회를 트랜잭션
 * 안에서 하면 MySQL(REPEATABLE READ)이 그 순간의 스냅숏을 끝까지 보여 줘서, 잠금을 기다리는 사이 다른 요청이 바꾼 상태(예: 효과가
 * 끝나 별이 됨)를 못 본다. 그래서 판매자 id는 트랜잭션 밖에서 읽고, 지갑을 잠근 뒤 트랜잭션 안에서 상태를 다시 읽는다.
 */
@Service
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final PurchaseService purchaseService;
    private final WalletService walletService;
    private final TransactionOperations transactionOperations;
    private final Clock clock;

    public ReviewService(
            ReviewMapper reviewMapper,
            PurchaseService purchaseService,
            WalletService walletService,
            TransactionOperations transactionOperations,
            Clock clock) {
        this.reviewMapper = reviewMapper;
        this.purchaseService = purchaseService;
        this.walletService = walletService;
        this.transactionOperations = transactionOperations;
        this.clock = clock;
    }

    /**
     * 고마운 마음을 보낸다.
     *
     * <p>지갑은 다른 기능처럼 작은 member_id부터 잠근 뒤에 review를 넣는다. 같은 꿈에 두 요청이 동시에 오면 뒤 요청은 지갑 잠금에서
     * 기다렸다가 UNIQUE에 걸려 409가 되므로 보상이 두 번 나가지 않는다. 판매자가 탈퇴했으면 판매자 보상은 건너뛴다.
     *
     * @param reactionCodes 고른 반응 코드 (같은 코드는 한 번으로 친다). 없으면 빈 목록
     * @param message 감사 한마디 (앞뒤 공백을 뺀 0~80자). 반응도 한마디도 없으면 400
     * @return 보상을 받은 뒤 구매자 잔액
     */
    public int send(long buyerId, long purchaseId, List<String> reactionCodes, String message) {
        Set<ReviewReaction> reactions = parseReactions(reactionCodes);
        String trimmed = message == null ? "" : message.strip();
        if (trimmed.length() > BubblePolicy.REVIEW_MESSAGE_MAX_LENGTH || (reactions.isEmpty() && trimmed.isEmpty())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 트랜잭션 밖에서 판매자를 확인한다 (남의 구매면 여기서 404)
        Long sellerAtStart = purchaseService.getMine(buyerId, purchaseId).sellerId();
        Integer balance = transactionOperations.execute(
                status -> sendInTransaction(buyerId, purchaseId, sellerAtStart, reactions, trimmed));
        return balance == null ? 0 : balance;
    }

    /** 지갑 잠금 -> 상태 확인 -> review 넣기 -> 보상. 다른 기능처럼 지갑을 먼저 잠가야 서로 기다리다 멈추지 않는다 */
    private int sendInTransaction(
            long buyerId, long purchaseId, Long sellerAtStart, Set<ReviewReaction> reactions, String message) {
        if (sellerAtStart == null) {
            walletService.lockMine(buyerId);
        } else {
            walletService.lockInOrder(buyerId, sellerAtStart);
        }
        PurchaseView purchase = purchaseService.getMineSettled(buyerId, purchaseId);
        if (purchase.status() != PurchaseStatus.STAR) {
            throw new BusinessException(ErrorCode.REVIEW_NOT_STAR);
        }

        Review review = Review.of(purchaseId, message, LocalDateTime.now(clock));
        try {
            reviewMapper.insert(review);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.REVIEW_ALREADY_SENT);
        }
        if (!reactions.isEmpty()) {
            reviewMapper.insertReactions(review.getId(), reactions);
        }

        int balance = walletService.earn(
                buyerId, StarlightPolicy.REVIEW_REWARD, StarlightReason.REVIEW_SENT, "고마운 마음 전하기", review.getId());
        // 잠근 뒤 다시 읽은 판매자 기준. 그사이 판매자가 탈퇴했으면 건너뛴다
        if (purchase.sellerId() != null && purchase.sellerId().equals(sellerAtStart)) {
            walletService.earn(
                    purchase.sellerId(),
                    StarlightPolicy.REVIEW_REWARD,
                    StarlightReason.REVIEW_RECEIVED,
                    "고마운 마음 받음",
                    review.getId());
        }
        return balance;
    }

    /** 모르는 반응 코드가 있으면 400. 순서는 화면의 반응 순서로 맞춘다 */
    private static Set<ReviewReaction> parseReactions(List<String> codes) {
        Set<ReviewReaction> reactions = EnumSet.noneOf(ReviewReaction.class);
        if (codes == null) {
            return reactions;
        }
        for (String code : codes) {
            ReviewReaction reaction = Arrays.stream(ReviewReaction.values())
                    .filter(value -> value.name().equals(code))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT));
            reactions.add(reaction);
        }
        return reactions;
    }
}
