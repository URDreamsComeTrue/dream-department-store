package com.mongsang.wallet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.wallet.domain.StarCatcherResult;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.mapper.StarCatcherPlayMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StarCatcherServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T03:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    @Mock
    private StarCatcherPlayMapper starCatcherPlayMapper;

    @Mock
    private WalletService walletService;

    private StarCatcherService starCatcherService;

    @BeforeEach
    void setUp() {
        starCatcherService = new StarCatcherService(starCatcherPlayMapper, walletService, CLOCK);
    }

    @Test
    @DisplayName("지갑을 먼저 잠근 뒤 세고, 잡은 수가 20을 넘어도 보상은 20이다")
    void finishPlay() {
        // given
        given(starCatcherPlayMapper.countByMemberIdAndDate(1L, TODAY)).willReturn(1);
        given(walletService.earn(1L, 20, StarlightReason.STAR_CATCHER, "별빛 잡기", null))
                .willReturn(120);

        // when
        StarCatcherResult result = starCatcherService.finishPlay(1L, 35);

        // then
        assertThat(result).isEqualTo(new StarCatcherResult(20, 1, 120));
        InOrder order = inOrder(walletService, starCatcherPlayMapper);
        order.verify(walletService).lockMine(1L);
        order.verify(starCatcherPlayMapper).countByMemberIdAndDate(1L, TODAY);
    }

    @Test
    @DisplayName("하나도 못 잡으면 별빛 내역을 남기지 않고 판 수만 쓴다")
    void zeroCaught() {
        given(starCatcherPlayMapper.countByMemberIdAndDate(1L, TODAY)).willReturn(0);
        given(walletService.getBalance(1L)).willReturn(100);

        StarCatcherResult result = starCatcherService.finishPlay(1L, 0);

        assertThat(result).isEqualTo(new StarCatcherResult(0, 2, 100));
        verify(starCatcherPlayMapper).insert(any());
    }

    @Test
    @DisplayName("오늘 3판을 이미 했으면 W002이고 기록하지 않는다")
    void dailyLimit() {
        given(starCatcherPlayMapper.countByMemberIdAndDate(1L, TODAY)).willReturn(3);

        assertThatThrownBy(() -> starCatcherService.finishPlay(1L, 10))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.STAR_CATCHER_DAILY_LIMIT);
        verify(starCatcherPlayMapper, never()).insert(any());
    }

    @Test
    @DisplayName("남은 판 수는 0 밑으로 내려가지 않는다")
    void remaining() {
        given(starCatcherPlayMapper.countByMemberIdAndDate(1L, TODAY)).willReturn(5);

        assertThat(starCatcherService.remainingPlaysToday(1L)).isZero();
    }
}
