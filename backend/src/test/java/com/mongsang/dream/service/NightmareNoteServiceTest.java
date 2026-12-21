package com.mongsang.dream.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.domain.NightmareNote;
import com.mongsang.dream.mapper.NightmareNoteMapper;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NightmareNoteServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    @Mock
    private NightmareNoteMapper nightmareNoteMapper;

    @Mock
    private WalletService walletService;

    private NightmareNoteService nightmareNoteService;

    @BeforeEach
    void setUp() {
        nightmareNoteService = new NightmareNoteService(nightmareNoteMapper, walletService, CLOCK);
    }

    @Test
    @DisplayName("쪽지를 접으면 앞뒤 공백을 빼고 저장하며, 회원별 잠금을 먼저 잡고 센다")
    @SuppressWarnings("unchecked")
    void fold() {
        // given
        NightmareNote saved = new NightmareNote(5L, 1L, "쫓기는 꿈", NOW);
        given(nightmareNoteMapper.findLatest(1L, 1)).willReturn(List.of(saved));

        // when
        NightmareNote note = nightmareNoteService.fold(1L, "  쫓기는 꿈  ");

        // then
        assertThat(note).isEqualTo(saved);
        ArgumentCaptor<List<NightmareNote>> captor = ArgumentCaptor.forClass(List.class);
        InOrder order = inOrder(walletService, nightmareNoteMapper);
        order.verify(walletService).lockMine(1L);
        order.verify(nightmareNoteMapper).countByMemberId(1L);
        order.verify(nightmareNoteMapper).insertAll(captor.capture());
        assertThat(captor.getValue()).containsExactly(new NightmareNote(null, 1L, "쫓기는 꿈", NOW));
    }

    @Test
    @DisplayName("공백을 빼고 2자 미만이거나 300자를 넘는 쪽지가 하나라도 있으면 아무것도 넣지 않는다")
    void invalidLength() {
        assertThatThrownBy(() -> nightmareNoteService.foldAll(1L, List.of("괜찮은 쪽지", " 꿈 ")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
        assertThatThrownBy(() -> nightmareNoteService.fold(1L, "가".repeat(301))).isInstanceOf(BusinessException.class);
        verify(nightmareNoteMapper, never()).insertAll(any());
    }

    @Test
    @DisplayName("이미 있는 쪽지와 합쳐 100장을 넘으면 N002")
    void tooMany() {
        given(nightmareNoteMapper.countByMemberId(1L)).willReturn(99);

        assertThatThrownBy(() -> nightmareNoteService.foldAll(1L, List.of("첫 쪽지", "둘째 쪽지")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOTE_TOO_MANY);
        verify(nightmareNoteMapper, never()).insertAll(any());
    }

    @Test
    @DisplayName("빈 목록을 옮기면 아무것도 하지 않는다")
    void importEmpty() {
        assertThat(nightmareNoteService.foldAll(1L, List.of())).isEmpty();
        verify(walletService, never()).lockMine(1L);
    }

    @Test
    @DisplayName("없는 쪽지나 남의 쪽지를 태우면 N001")
    void burnNotFound() {
        given(nightmareNoteMapper.delete(9L, 1L)).willReturn(0);

        assertThatThrownBy(() -> nightmareNoteService.burn(1L, 9L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOTE_NOT_FOUND);
    }
}
