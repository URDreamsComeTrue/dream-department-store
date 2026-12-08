package com.mongsang.bubble.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.bubble.domain.Bubble;
import com.mongsang.bubble.domain.Purchase;
import com.mongsang.bubble.mapper.BubbleMapper;
import com.mongsang.bubble.mapper.PurchaseMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BubbleServiceTest {

    private static final long BUBBLE_ID = 100L;

    @Mock
    private BubbleMapper bubbleMapper;

    @Mock
    private PurchaseMapper purchaseMapper;

    @Mock
    private WalletService walletService;

    private BubbleService bubbleService;

    @BeforeEach
    void setUp() {
        bubbleService = new BubbleService(bubbleMapper, purchaseMapper, walletService);
    }

    @Test
    @DisplayName("자기가 맡긴 방울은 데려갈 수 없다")
    void cannotBuyOwnBubble() {
        givenBubbleOnSale(1L);

        assertThatThrownBy(() -> bubbleService.purchase(BUBBLE_ID, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.CANNOT_BUY_OWN_BUBBLE);
        verify(bubbleMapper, never()).markSoldIfOnSale(anyLong(), anyLong());
        verify(purchaseMapper, never()).insert(any());
    }

    @Test
    @DisplayName("조건부 UPDATE가 0행이면(이미 팔림) 별빛을 움직이지 않는다")
    void alreadySold() {
        givenBubbleOnSale(1L);
        given(bubbleMapper.markSoldIfOnSale(BUBBLE_ID, 2L)).willReturn(0);

        assertThatThrownBy(() -> bubbleService.purchase(BUBBLE_ID, 2L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.BUBBLE_ALREADY_SOLD);
        verify(walletService, never()).spend(anyLong(), anyInt(), any(), any());
        verify(purchaseMapper, never()).insert(any());
    }

    @Test
    @DisplayName("데드락 방지: 구매자 id가 판매자보다 크면 판매자 지갑을 먼저 바꾼다")
    void walletLockOrderWhenBuyerIdIsGreater() {
        long sellerId = 1L;
        long buyerId = 2L;
        givenBubbleOnSale(sellerId);
        given(bubbleMapper.markSoldIfOnSale(BUBBLE_ID, buyerId)).willReturn(1);
        givenPurchaseId(501L);

        var response = bubbleService.purchase(BUBBLE_ID, buyerId);

        assertThat(response.purchaseId()).isEqualTo(501L);
        InOrder order = inOrder(walletService);
        order.verify(walletService).earn(sellerId, 30, StarlightReason.BUBBLE_SALE, BUBBLE_ID);
        order.verify(walletService).spend(buyerId, 30, StarlightReason.BUBBLE_PURCHASE, BUBBLE_ID);
    }

    @Test
    @DisplayName("데드락 방지: 구매자 id가 판매자보다 작으면 구매자 지갑을 먼저 바꾼다")
    void walletLockOrderWhenBuyerIdIsSmaller() {
        long sellerId = 5L;
        long buyerId = 2L;
        givenBubbleOnSale(sellerId);
        given(bubbleMapper.markSoldIfOnSale(BUBBLE_ID, buyerId)).willReturn(1);
        givenPurchaseId(502L);

        bubbleService.purchase(BUBBLE_ID, buyerId);

        InOrder order = inOrder(walletService);
        order.verify(walletService).spend(buyerId, 30, StarlightReason.BUBBLE_PURCHASE, BUBBLE_ID);
        order.verify(walletService).earn(sellerId, 30, StarlightReason.BUBBLE_SALE, BUBBLE_ID);
    }

    private void givenPurchaseId(long purchaseId) {
        given(purchaseMapper.insert(any(Purchase.class))).willAnswer(invocation -> {
            invocation.getArgument(0, Purchase.class).setId(purchaseId);
            return 1;
        });
    }

    private void givenBubbleOnSale(long sellerId) {
        Bubble bubble = mock(Bubble.class);
        given(bubble.isSoldBy(anyLong())).willAnswer(invocation -> invocation.getArgument(0, Long.class) == sellerId);
        lenient().when(bubble.getSellerId()).thenReturn(sellerId);
        lenient().when(bubble.getPrice()).thenReturn(30);
        given(bubbleMapper.findById(BUBBLE_ID)).willReturn(Optional.of(bubble));
    }
}
