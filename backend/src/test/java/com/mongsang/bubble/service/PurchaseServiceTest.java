package com.mongsang.bubble.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.bubble.domain.ConstellationStar;
import com.mongsang.bubble.domain.PurchaseDetail;
import com.mongsang.bubble.domain.PurchaseStatus;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.bubble.domain.StarRelease;
import com.mongsang.bubble.mapper.ConstellationStarMapper;
import com.mongsang.bubble.mapper.PurchaseMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.service.DreamService;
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

@ExtendWith(MockitoExtension.class)
class PurchaseServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final long BUYER = 1L;

    @Mock
    private PurchaseMapper purchaseMapper;

    @Mock
    private ConstellationStarMapper constellationStarMapper;

    @Mock
    private DreamService dreamService;

    @Mock
    private WalletService walletService;

    private PurchaseService purchaseService;

    @BeforeEach
    void setUp() {
        purchaseService =
                new PurchaseService(purchaseMapper, constellationStarMapper, dreamService, walletService, CLOCK);
    }

    @Test
    @DisplayName("목록을 볼 때 효과 시간이 지난 꿈은 먼저 별로 바꾸고 별자리에 별을 넣는다")
    void settleOnList() {
        // given
        PurchaseView expired = view(7L, PurchaseStatus.APPLIED, NOW.minusHours(25));
        given(purchaseMapper.findExpiredEffectIds(BUYER, NOW)).willReturn(List.of(7L));
        given(purchaseMapper.findViewByIdAndBuyerId(7L, BUYER)).willReturn(Optional.of(expired));
        given(purchaseMapper.markExpiredStar(7L, BUYER, NOW)).willReturn(1);
        given(purchaseMapper.findViewsByBuyerId(BUYER)).willReturn(List.of());

        // when
        purchaseService.findMine(BUYER);

        // then
        verify(constellationStarMapper)
                .insert(new ConstellationStar(null, BUYER, 7L, DreamTag.RELATIONSHIP, "설렘", NOW));
    }

    @Test
    @DisplayName("상세에는 꿈 이야기와 풀이를 붙인다. 남의 구매면 P001")
    void detail() {
        given(purchaseMapper.findViewByIdAndBuyerId(7L, BUYER))
                .willReturn(Optional.of(view(7L, PurchaseStatus.KEPT, null)));
        given(dreamService.findById(10L)).willReturn(Optional.empty());
        given(purchaseMapper.findViewByIdAndBuyerId(8L, BUYER)).willReturn(Optional.empty());

        PurchaseDetail detail = purchaseService.getDetail(BUYER, 7L);

        assertThat(detail.content()).isEqualTo("기록이 남아 있지 않은 꿈이에요.");
        assertThatThrownBy(() -> purchaseService.getDetail(BUYER, 8L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PURCHASE_NOT_FOUND);
    }

    @Test
    @DisplayName("이미 연 봉인을 다시 열어도 오류가 아니고, 남의 구매면 P001")
    void open() {
        given(purchaseMapper.markOpened(7L, BUYER, NOW)).willReturn(0);
        given(purchaseMapper.findViewByIdAndBuyerId(7L, BUYER))
                .willReturn(Optional.of(view(7L, PurchaseStatus.KEPT, null)));
        given(purchaseMapper.markOpened(8L, BUYER, NOW)).willReturn(0);
        given(purchaseMapper.findViewByIdAndBuyerId(8L, BUYER)).willReturn(Optional.empty());

        purchaseService.open(BUYER, 7L);
        assertThatThrownBy(() -> purchaseService.open(BUYER, 8L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PURCHASE_NOT_FOUND);
    }

    @Test
    @DisplayName("효과는 지갑 잠금 후 적용하고 24시간 뒤 끝난다")
    void applyEffect() {
        // given
        given(purchaseMapper.findViewByIdAndBuyerId(7L, BUYER))
                .willReturn(Optional.of(opened(view(7L, PurchaseStatus.KEPT, null))));
        given(purchaseMapper.findActiveEffect(BUYER, NOW)).willReturn(Optional.empty());
        given(purchaseMapper.applyEffect(7L, BUYER, NOW.plusHours(24))).willReturn(1);

        // when
        LocalDateTime until = purchaseService.applyEffect(BUYER, 7L);

        // then
        assertThat(until).isEqualTo(NOW.plusHours(24));
        InOrder order = inOrder(walletService, purchaseMapper);
        order.verify(walletService).lockMine(BUYER);
        order.verify(purchaseMapper).applyEffect(7L, BUYER, NOW.plusHours(24));
    }

    @Test
    @DisplayName("열지 않은 꿈은 P002, 이미 별이 된 꿈은 P003이고 효과 중인 꿈을 풀지 않는다")
    void applyEffectFailures() {
        given(purchaseMapper.findViewByIdAndBuyerId(1L, BUYER))
                .willReturn(Optional.of(view(1L, PurchaseStatus.KEPT, null)));
        given(purchaseMapper.findViewByIdAndBuyerId(2L, BUYER))
                .willReturn(Optional.of(opened(view(2L, PurchaseStatus.STAR, null))));

        assertThatThrownBy(() -> purchaseService.applyEffect(BUYER, 1L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PURCHASE_NOT_OPENED);
        assertThatThrownBy(() -> purchaseService.applyEffect(BUYER, 2L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.EFFECT_ALREADY_USED);
        verify(purchaseMapper, never()).clearEffect(anyLong(), anyLong());
        verify(purchaseMapper, never()).applyEffect(anyLong(), anyLong(), any());
    }

    @Test
    @DisplayName("다른 꿈이 효과 중이면 그 꿈을 풀고 적용한다. 전에 적용했던 꿈이면 남은 시간을 그대로 쓴다")
    void switchEffect() {
        // given: 7번은 3시간 남은 채 풀려 있고, 9번이 효과 중
        given(purchaseMapper.findViewByIdAndBuyerId(7L, BUYER))
                .willReturn(Optional.of(opened(view(7L, PurchaseStatus.KEPT, NOW.plusHours(3)))));
        given(purchaseMapper.findActiveEffect(BUYER, NOW))
                .willReturn(Optional.of(view(9L, PurchaseStatus.APPLIED, NOW.plusHours(20))));
        given(purchaseMapper.applyEffect(7L, BUYER, NOW.plusHours(3))).willReturn(1);

        // when
        LocalDateTime until = purchaseService.applyEffect(BUYER, 7L);

        // then
        assertThat(until).isEqualTo(NOW.plusHours(3));
        InOrder order = inOrder(purchaseMapper);
        order.verify(purchaseMapper).clearEffect(9L, BUYER);
        order.verify(purchaseMapper).applyEffect(7L, BUYER, NOW.plusHours(3));
    }

    @Test
    @DisplayName("이미 효과 중인 꿈을 또 적용하면 끝나는 시각만 돌려주고 아무것도 바꾸지 않는다")
    void applyAgain() {
        given(purchaseMapper.findViewByIdAndBuyerId(7L, BUYER))
                .willReturn(Optional.of(opened(view(7L, PurchaseStatus.APPLIED, NOW.plusHours(3)))));

        assertThat(purchaseService.applyEffect(BUYER, 7L)).isEqualTo(NOW.plusHours(3));
        verify(purchaseMapper, never()).clearEffect(anyLong(), anyLong());
        verify(purchaseMapper, never()).applyEffect(anyLong(), anyLong(), any());
    }

    @Test
    @DisplayName("효과 중인 꿈을 놓아주면 별이 되고, 같은 기운 별 수로 별자리 완성 여부를 알려 준다")
    void release() {
        // given
        given(purchaseMapper.findViewByIdAndBuyerId(7L, BUYER))
                .willReturn(Optional.of(view(7L, PurchaseStatus.APPLIED, NOW.plusHours(1))));
        given(purchaseMapper.markStar(7L, BUYER, NOW)).willReturn(1);
        given(constellationStarMapper.countByMemberIdAndTag(BUYER, DreamTag.RELATIONSHIP))
                .willReturn(8);
        given(constellationStarMapper.findIdByPurchaseId(7L)).willReturn(55L);

        // when
        StarRelease release = purchaseService.release(BUYER, 7L);

        // then
        assertThat(release).isEqualTo(new StarRelease(55L, DreamTag.RELATIONSHIP, 8, 8, true));
    }

    @Test
    @DisplayName("효과 중이 아닌 꿈을 놓아주면 P005이고 별을 만들지 않는다")
    void releaseNotApplied() {
        given(purchaseMapper.findViewByIdAndBuyerId(7L, BUYER))
                .willReturn(Optional.of(view(7L, PurchaseStatus.KEPT, null)));
        given(purchaseMapper.markStar(7L, BUYER, NOW)).willReturn(0);

        assertThatThrownBy(() -> purchaseService.release(BUYER, 7L))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.EFFECT_NOT_ACTIVE);
        verify(constellationStarMapper, never()).insert(any());
    }

    private static PurchaseView view(long id, PurchaseStatus status, LocalDateTime effectUntil) {
        return new PurchaseView(
                id,
                5L,
                10L,
                DreamTag.RELATIONSHIP,
                "설렘",
                "좋은 날",
                "면접",
                status,
                NOW,
                null,
                effectUntil,
                false,
                2L,
                false);
    }

    private static PurchaseView opened(PurchaseView view) {
        return new PurchaseView(
                view.id(),
                view.bubbleId(),
                view.dreamId(),
                view.tag(),
                view.mood(),
                view.messageToBuyer(),
                view.buyerNote(),
                view.status(),
                view.purchasedAt(),
                NOW,
                view.effectUntil(),
                view.reviewed(),
                view.sellerId(),
                view.fromAuction());
    }
}
