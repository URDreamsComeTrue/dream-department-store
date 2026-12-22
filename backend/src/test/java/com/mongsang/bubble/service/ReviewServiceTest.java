package com.mongsang.bubble.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.mongsang.bubble.domain.PurchaseStatus;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.bubble.domain.Review;
import com.mongsang.bubble.domain.ReviewReaction;
import com.mongsang.bubble.mapper.ReviewMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionOperations;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final long BUYER = 1L;
    private static final long SELLER = 2L;
    private static final long PURCHASE = 7L;

    @Mock
    private ReviewMapper reviewMapper;

    @Mock
    private PurchaseService purchaseService;

    @Mock
    private WalletService walletService;

    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(
                reviewMapper, purchaseService, walletService, TransactionOperations.withoutTransaction(), CLOCK);
    }

    @Test
    @DisplayName("별이 된 꿈에 보내면 판매자를 확인하고 지갑 둘을 잠근 뒤 상태를 다시 읽고, review와 반응을 넣고, 구매자와 판매자가 10씩 받는다")
    void send() {
        givenPurchase(PurchaseStatus.STAR, SELLER);
        willInsertReviewWithId(30L);
        given(walletService.earn(eq(BUYER), eq(10), eq(StarlightReason.REVIEW_SENT), anyString(), eq(30L)))
                .willReturn(110);

        int balance = reviewService.send(BUYER, PURCHASE, List.of("HELPED", "LIKED", "HELPED"), "  고마워요 ");

        assertThat(balance).isEqualTo(110);
        InOrder order = inOrder(walletService, purchaseService, reviewMapper);
        order.verify(purchaseService).getMine(BUYER, PURCHASE);
        order.verify(walletService).lockInOrder(BUYER, SELLER);
        order.verify(purchaseService).getMineSettled(BUYER, PURCHASE);
        order.verify(reviewMapper).insert(any(Review.class));
        order.verify(reviewMapper).insertReactions(30L, Set.of(ReviewReaction.LIKED, ReviewReaction.HELPED));
        verify(walletService).earn(eq(SELLER), eq(10), eq(StarlightReason.REVIEW_RECEIVED), anyString(), eq(30L));
    }

    @Test
    @DisplayName("반응 없이 한마디만 보내도 되고, 판매자가 탈퇴했으면 내 지갑만 잠그고 판매자 보상은 건너뛴다")
    void sendWithoutSeller() {
        givenPurchase(PurchaseStatus.STAR, null);
        willInsertReviewWithId(31L);

        reviewService.send(BUYER, PURCHASE, null, "고마워요");

        verify(walletService).lockMine(BUYER);
        verify(walletService, never()).lockInOrder(any(long[].class));
        verify(reviewMapper, never()).insertReactions(anyLong(), any());
        verify(walletService).earn(eq(BUYER), anyInt(), eq(StarlightReason.REVIEW_SENT), anyString(), eq(31L));
        verify(walletService, never()).earn(eq(SELLER), anyInt(), any(), anyString(), any());
    }

    @Test
    @DisplayName("아직 별이 되지 않은 꿈이면 422(R001)이고 아무것도 넣지 않는다")
    void notStar() {
        givenPurchase(PurchaseStatus.APPLIED, SELLER);

        assertThatThrownBy(() -> reviewService.send(BUYER, PURCHASE, List.of("LIKED"), ""))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.REVIEW_NOT_STAR);
        verifyNoInteractions(reviewMapper);
        verify(walletService, never()).earn(anyLong(), anyInt(), any(), anyString(), any());
    }

    @Test
    @DisplayName("이미 보냈으면(UNIQUE 충돌) 409(R002)이고 보상을 주지 않는다")
    void alreadySent() {
        givenPurchase(PurchaseStatus.STAR, SELLER);
        willThrow(new DuplicateKeyException("uk_review_purchase"))
                .given(reviewMapper)
                .insert(any(Review.class));

        assertThatThrownBy(() -> reviewService.send(BUYER, PURCHASE, List.of("LIKED"), ""))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.REVIEW_ALREADY_SENT);
        verify(walletService, never()).earn(anyLong(), anyInt(), any(), anyString(), any());
    }

    @Test
    @DisplayName("모르는 반응, 반응도 한마디도 없음, 81자 한마디는 400이고 구매를 읽지도 않는다")
    void invalidInput() {
        List<Runnable> calls = Arrays.asList(
                () -> reviewService.send(BUYER, PURCHASE, List.of("LOVE"), ""),
                () -> reviewService.send(BUYER, PURCHASE, List.of(), "   "),
                () -> reviewService.send(BUYER, PURCHASE, null, "가".repeat(81)));

        for (Runnable call : calls) {
            assertThatThrownBy(call::run)
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.INVALID_INPUT);
        }
        verifyNoInteractions(purchaseService, walletService, reviewMapper);
    }

    private void givenPurchase(PurchaseStatus status, Long sellerId) {
        PurchaseView view = new PurchaseView(
                PURCHASE,
                5L,
                10L,
                DreamTag.RELATIONSHIP,
                "설렘",
                "좋은 날",
                "면접",
                status,
                NOW,
                NOW,
                null,
                false,
                sellerId,
                false);
        given(purchaseService.getMine(BUYER, PURCHASE)).willReturn(view);
        given(purchaseService.getMineSettled(BUYER, PURCHASE)).willReturn(view);
    }

    private void willInsertReviewWithId(long id) {
        org.mockito.BDDMockito.willAnswer(invocation -> {
                    Review review = invocation.getArgument(0);
                    ReflectionTestUtils.setField(review, "id", id);
                    return null;
                })
                .given(reviewMapper)
                .insert(any(Review.class));
    }
}
