package com.mongsang.wallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.wallet.domain.StarlightHistory;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.mapper.StarlightHistoryMapper;
import com.mongsang.wallet.mapper.WalletMapper;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    @Mock
    private WalletMapper walletMapper;

    @Mock
    private StarlightHistoryMapper starlightHistoryMapper;

    private WalletService walletService;

    @BeforeEach
    void setUp() {
        walletService = new WalletService(walletMapper, starlightHistoryMapper, CLOCK);
    }

    @Test
    @DisplayName("별빛을 주면 잔액을 늘리고 내역을 + 금액으로 남긴 뒤 바뀐 잔액을 돌려준다")
    void earn() {
        // given
        given(walletMapper.increase(1L, 10, NOW)).willReturn(1);
        given(walletMapper.findBalance(1L)).willReturn(Optional.of(110));

        // when
        int balance = walletService.earn(1L, 10, StarlightReason.ATTENDANCE, "출석", null);

        // then
        assertThat(balance).isEqualTo(110);
        ArgumentCaptor<StarlightHistory> captor = ArgumentCaptor.forClass(StarlightHistory.class);
        verify(starlightHistoryMapper).insert(captor.capture());
        assertThat(captor.getValue())
                .isEqualTo(new StarlightHistory(null, 1L, 10, StarlightReason.ATTENDANCE, "출석", null, NOW));
    }

    @Test
    @DisplayName("별빛을 쓰면 내역을 - 금액으로 남긴다")
    void spend() {
        // given
        given(walletMapper.decreaseIfEnough(1L, 30, NOW)).willReturn(1);
        given(walletMapper.findBalance(1L)).willReturn(Optional.of(70));

        // when
        int balance = walletService.spend(1L, 30, StarlightReason.PURCHASE, "꿈값 · 인연 방울", 5L);

        // then
        assertThat(balance).isEqualTo(70);
        ArgumentCaptor<StarlightHistory> captor = ArgumentCaptor.forClass(StarlightHistory.class);
        verify(starlightHistoryMapper).insert(captor.capture());
        assertThat(captor.getValue().amount()).isEqualTo(-30);
        assertThat(captor.getValue().referenceId()).isEqualTo(5L);
    }

    @Test
    @DisplayName("잔액이 모자라면 B002를 던지고 내역을 남기지 않는다")
    void spendInsufficient() {
        // given
        given(walletMapper.decreaseIfEnough(anyLong(), anyInt(), any())).willReturn(0);

        // when, then
        assertThatThrownBy(() -> walletService.spend(1L, 30, StarlightReason.PURCHASE, "꿈값", null))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INSUFFICIENT_STARLIGHT);
        verify(starlightHistoryMapper, never()).insert(any());
    }

    @Test
    @DisplayName("0 이하 금액은 코드 실수로 보고 거절한다")
    void nonPositiveAmount() {
        assertThatThrownBy(() -> walletService.earn(1L, 0, StarlightReason.ATTENDANCE, "출석", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> walletService.spend(1L, -5, StarlightReason.PURCHASE, "꿈값", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("지갑이 없는 회원에게 주려 하면 코드 실수로 본다")
    void earnWithoutWallet() {
        given(walletMapper.increase(anyLong(), anyInt(), any())).willReturn(0);

        assertThatThrownBy(() -> walletService.earn(9L, 10, StarlightReason.ATTENDANCE, "출석", null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("여러 지갑을 잠글 때는 중복을 빼고 member_id 작은 순서로 넘긴다")
    void lockInOrder() {
        given(walletMapper.lockInOrder(List.of(3L, 7L))).willReturn(List.of(3L, 7L));

        walletService.lockInOrder(7L, 3L, 7L);

        verify(walletMapper).lockInOrder(List.of(3L, 7L));
    }

    @Test
    @DisplayName("잠그려는 지갑 중 없는 것이 있으면 코드 실수로 본다")
    void lockInOrderMissingWallet() {
        given(walletMapper.lockInOrder(List.of(3L, 7L))).willReturn(List.of(3L));

        assertThatThrownBy(() -> walletService.lockInOrder(3L, 7L)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("내 지갑을 잠글 때 지갑이 없으면 로그인이 필요하다고 본다")
    void lockMineWithoutWallet() {
        given(walletMapper.lockInOrder(List.of(9L))).willReturn(List.of());

        assertThatThrownBy(() -> walletService.lockMine(9L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.LOGIN_REQUIRED);
    }

    @Test
    @DisplayName("지갑이 없는 회원의 잔액을 물으면 로그인이 필요하다고 본다")
    void balanceOfUnknownMember() {
        given(walletMapper.findBalance(9L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> walletService.getBalance(9L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.LOGIN_REQUIRED);
    }
}
