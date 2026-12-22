package com.mongsang.bubble.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.mongsang.bubble.domain.Bubble;
import com.mongsang.bubble.domain.BubbleListing;
import com.mongsang.bubble.domain.BubbleSlice;
import com.mongsang.bubble.domain.Purchase;
import com.mongsang.bubble.domain.PurchaseReceipt;
import com.mongsang.bubble.mapper.BubbleMapper;
import com.mongsang.bubble.mapper.PurchaseMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamKeepResult;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.dream.service.DreamService;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BubbleServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final long SELLER = 2L;
    private static final long BUYER = 1L;

    @Mock
    private BubbleMapper bubbleMapper;

    @Mock
    private PurchaseMapper purchaseMapper;

    @Mock
    private DreamService dreamService;

    @Mock
    private WalletService walletService;

    private BubbleService bubbleService;

    @BeforeEach
    void setUp() {
        bubbleService = new BubbleService(bubbleMapper, purchaseMapper, dreamService, walletService, CLOCK);
    }

    @Test
    @DisplayName("보관한 길몽을 맡기면 꿈을 봉인하고 고른 기운과 꿈의 분위기로 방울을 만든다. 별빛은 주지 않는다")
    void listKeptDream() {
        // given
        Dream dream = dream(10L, Fortune.GOOD);
        given(dreamService.getMine(SELLER, 10L)).willReturn(dream);

        // when
        Bubble bubble = bubbleService.list(SELLER, new BubbleListing(10L, null, null, DreamTag.WEALTH, "좋은 날 되세요"));

        // then
        verify(dreamService).seal(SELLER, 10L);
        verify(bubbleMapper).insert(bubble);
        assertThat(bubble.getTag()).isEqualTo(DreamTag.WEALTH);
        assertThat(bubble.getMood()).isEqualTo("설렘");
        assertThat(bubble.getPrice()).isEqualTo(30);
        assertThat(bubble.getCreatedAt()).isEqualTo(NOW);
        verifyNoInteractions(walletService);
    }

    @Test
    @DisplayName("오늘의 꿈에서 바로 맡기면 분류 표로 먼저 보관한 뒤 맡긴다")
    void listTodayDream() {
        // given
        Dream dream = dream(11L, Fortune.GOOD);
        given(dreamService.keep(SELLER, "오늘 꾼 꿈 이야기", "token")).willReturn(new DreamKeepResult(dream, true));

        // when
        bubbleService.list(SELLER, new BubbleListing(null, "오늘 꾼 꿈 이야기", "token", DreamTag.SUCCESS, ""));

        // then
        verify(dreamService).seal(SELLER, 11L);
    }

    @Test
    @DisplayName("잔잔한 꿈은 맡길 수 없다(B004)")
    void calmDreamCannotBeListed() {
        given(dreamService.getMine(SELLER, 10L)).willReturn(dream(10L, Fortune.CALM));

        assertThatThrownBy(() -> bubbleService.list(SELLER, new BubbleListing(10L, null, null, DreamTag.HEALTH, "")))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.ONLY_GOOD_DREAM_LISTABLE);
        verify(dreamService, never()).seal(anyLong(), anyLong());
        verify(bubbleMapper, never()).insert(any());
    }

    @Test
    @DisplayName("데려오면 방울을 팔림으로 바꾸고, 지갑을 순서대로 잠근 뒤 구매자 -30, 판매자 +30, 꿈은 GIVEN")
    void purchase() {
        // given
        given(bubbleMapper.findById(5L)).willReturn(Optional.of(bubble(5L, SELLER)));
        given(bubbleMapper.markSold(5L, BUYER, NOW)).willReturn(1);
        org.mockito.Mockito.doAnswer(invocation -> {
                    Purchase inserted = invocation.getArgument(0);
                    ReflectionTestUtils.setField(inserted, "id", 100L);
                    return null;
                })
                .when(purchaseMapper)
                .insert(any(Purchase.class));
        given(walletService.spend(BUYER, 30, StarlightReason.PURCHASE, "꿈값 · 인연 방울", 100L))
                .willReturn(70);

        // when
        PurchaseReceipt receipt = bubbleService.purchase(BUYER, 5L, "면접을 앞두고 있어요");

        // then
        assertThat(receipt).isEqualTo(new PurchaseReceipt(100L, 5L, 30, 70));
        InOrder order = inOrder(bubbleMapper, walletService, dreamService);
        order.verify(bubbleMapper).markSold(5L, BUYER, NOW);
        order.verify(walletService).lockInOrder(BUYER, SELLER);
        order.verify(walletService).spend(BUYER, 30, StarlightReason.PURCHASE, "꿈값 · 인연 방울", 100L);
        order.verify(walletService).earn(SELLER, 30, StarlightReason.SALE, "꿈값 받음 · 인연 방울", 100L);
        order.verify(dreamService).markGiven(10L);
    }

    @Test
    @DisplayName("내 방울은 데려올 수 없다(B005)")
    void ownBubble() {
        given(bubbleMapper.findById(5L)).willReturn(Optional.of(bubble(5L, BUYER)));

        assertThatThrownBy(() -> bubbleService.purchase(BUYER, 5L, ""))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.OWN_BUBBLE_NOT_PURCHASABLE);
        verify(bubbleMapper, never()).markSold(anyLong(), anyLong(), any());
    }

    @Test
    @DisplayName("방금 누가 데려갔으면(조건부 UPDATE 0행) B006이고 별빛은 움직이지 않는다")
    void alreadyTaken() {
        given(bubbleMapper.findById(5L)).willReturn(Optional.of(bubble(5L, SELLER)));
        given(bubbleMapper.markSold(eq(5L), eq(BUYER), any())).willReturn(0);

        assertThatThrownBy(() -> bubbleService.purchase(BUYER, 5L, ""))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.BUBBLE_ALREADY_TAKEN);
        verifyNoInteractions(walletService);
    }

    @Test
    @DisplayName("없는 방울은 B001")
    void notFound() {
        given(bubbleMapper.findById(5L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> bubbleService.purchase(BUYER, 5L, ""))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.BUBBLE_NOT_FOUND);
    }

    @Test
    @DisplayName("별빛이 모자라면 B002를 그대로 던져 트랜잭션 전체가 되돌아가게 한다")
    void insufficient() {
        given(bubbleMapper.findById(5L)).willReturn(Optional.of(bubble(5L, SELLER)));
        given(bubbleMapper.markSold(eq(5L), eq(BUYER), any())).willReturn(1);
        willThrow(new BusinessException(ErrorCode.INSUFFICIENT_STARLIGHT))
                .given(walletService)
                .spend(eq(BUYER), eq(30), any(), any(), any());

        assertThatThrownBy(() -> bubbleService.purchase(BUYER, 5L, ""))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INSUFFICIENT_STARLIGHT);
        verify(dreamService, never()).markGiven(anyLong());
    }

    @Test
    @DisplayName("진열 취소하면 꿈을 보관함으로 돌린다. 그사이 팔렸으면 B007, 남의 방울이면 B001")
    void withdraw() {
        // given
        given(bubbleMapper.withdraw(5L, SELLER)).willReturn(1);
        given(bubbleMapper.findById(5L)).willReturn(Optional.of(bubble(5L, SELLER)));

        // when
        bubbleService.withdraw(SELLER, 5L);

        // then
        verify(dreamService).unseal(10L);

        Bubble sold = bubble(6L, SELLER);
        ReflectionTestUtils.setField(sold, "status", com.mongsang.bubble.domain.BubbleStatus.SOLD);
        given(bubbleMapper.withdraw(6L, SELLER)).willReturn(0);
        given(bubbleMapper.findById(6L)).willReturn(Optional.of(sold));
        assertThatThrownBy(() -> bubbleService.withdraw(SELLER, 6L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.BUBBLE_TAKEN_NOT_WITHDRAWABLE);

        given(bubbleMapper.withdraw(6L, BUYER)).willReturn(0);
        assertThatThrownBy(() -> bubbleService.withdraw(BUYER, 6L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.BUBBLE_NOT_FOUND);
    }

    @Test
    @DisplayName("진열장은 한 개 더 읽어 다음 페이지가 있는지 알려 준다")
    void showcase() {
        given(bubbleMapper.findVisible(null, DreamTag.RELATIONSHIP, 3, 4L))
                .willReturn(List.of(bubble(1L, SELLER), bubble(2L, SELLER), bubble(3L, SELLER)));

        BubbleSlice slice = bubbleService.findShowcase(null, DreamTag.RELATIONSHIP, 2, 2);

        assertThat(slice.bubbles()).hasSize(2);
        assertThat(slice.hasNext()).isTrue();
    }

    private static Dream dream(long id, Fortune fortune) {
        DreamTag tag = fortune == Fortune.GOOD ? DreamTag.RELATIONSHIP : DreamTag.HEALTH;
        Dream dream = Dream.keep(SELLER, "꿈 이야기예요", new DreamClassification(fortune, tag, "설렘", "풀이", "m", 85), NOW);
        ReflectionTestUtils.setField(dream, "id", id);
        return dream;
    }

    private static Bubble bubble(long id, long sellerId) {
        Bubble bubble = Bubble.list(10L, sellerId, DreamTag.RELATIONSHIP, "설렘", "", NOW);
        ReflectionTestUtils.setField(bubble, "id", id);
        return bubble;
    }
}
