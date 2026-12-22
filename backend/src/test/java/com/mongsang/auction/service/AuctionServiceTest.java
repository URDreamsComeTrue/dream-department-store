package com.mongsang.auction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.AuctionListing;
import com.mongsang.auction.domain.AuctionStatus;
import com.mongsang.auction.mapper.AuctionMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamKeepResult;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.dream.service.DreamService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuctionServiceTest {

    private static final long SELLER = 2L;
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 22, 12, 0);

    @Mock
    private AuctionMapper auctionMapper;

    @Mock
    private DreamService dreamService;

    private AuctionService auctionService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.atZone(SEOUL).toInstant(), SEOUL);
        auctionService = new AuctionService(auctionMapper, dreamService, clock);
    }

    @Test
    @DisplayName("보관한 길몽을 올리면 점수로 시작가가 정해지고 48시간 뒤에 마감된다")
    void openKeptDream() {
        // given
        given(dreamService.getMine(SELLER, 10L)).willReturn(dream(10L, Fortune.GOOD, 85));

        // when
        Auction auction = auctionService.open(SELLER, new AuctionListing(10L, null, null));

        // then
        assertThat(auction.getStatus()).isEqualTo(AuctionStatus.OPEN);
        assertThat(auction.getStartPrice()).isEqualTo(80);
        assertThat(auction.currentPrice()).isEqualTo(80);
        assertThat(auction.minimumNextBid()).isEqualTo(80);
        assertThat(auction.getEndsAt()).isEqualTo(NOW.plusHours(48));
        verify(dreamService).putOnAuction(SELLER, 10L);
        verify(auctionMapper).insert(auction);
    }

    @Test
    @DisplayName("오늘의 꿈에서 바로 올리면 먼저 보관함에 넣는다")
    void openTodayDream() {
        given(dreamService.keep(SELLER, "꿈 이야기", "token"))
                .willReturn(new DreamKeepResult(dream(11L, Fortune.GOOD, 60), true));

        Auction auction = auctionService.open(SELLER, new AuctionListing(null, "꿈 이야기", "token"));

        assertThat(auction.getDreamId()).isEqualTo(11L);
        verify(dreamService).putOnAuction(SELLER, 11L);
    }

    @Test
    @DisplayName("잔잔한 꿈은 경매에 올릴 수 없다")
    void onlyGoodDream() {
        given(dreamService.getMine(SELLER, 10L)).willReturn(dream(10L, Fortune.CALM, null));

        assertError(
                () -> auctionService.open(SELLER, new AuctionListing(10L, null, null)),
                ErrorCode.ONLY_GOOD_DREAM_AUCTIONABLE);
        verify(dreamService, never()).putOnAuction(anyLong(), anyLong());
        verifyNoInteractions(auctionMapper);
    }

    @Test
    @DisplayName("이미 진열 중이거나 경매 중인 꿈이면 경매를 만들지 않는다")
    void alreadyListed() {
        given(dreamService.getMine(SELLER, 10L)).willReturn(dream(10L, Fortune.GOOD, 85));
        willThrow(new BusinessException(ErrorCode.DREAM_ALREADY_LISTED))
                .given(dreamService)
                .putOnAuction(SELLER, 10L);

        assertError(
                () -> auctionService.open(SELLER, new AuctionListing(10L, null, null)), ErrorCode.DREAM_ALREADY_LISTED);
        verify(auctionMapper, never()).insert(any());
    }

    @Test
    @DisplayName("입찰이 없는 내 경매를 내리면 꿈이 보관함으로 돌아간다")
    void cancel() {
        given(auctionMapper.cancel(5L, SELLER, NOW)).willReturn(1);
        given(auctionMapper.findById(5L)).willReturn(Optional.of(auction(NOW)));

        auctionService.cancel(SELLER, 5L);

        verify(dreamService).returnFromAuction(10L);
    }

    @Test
    @DisplayName("내리지 못하면 까닭을 알려 준다: 입찰이 들어옴, 마감됨, 남의 경매")
    void cancelFailures() {
        given(auctionMapper.findById(5L)).willReturn(Optional.of(auction(NOW)));
        given(auctionMapper.findById(6L)).willReturn(Optional.of(auction(NOW.minusHours(48))));

        assertError(() -> auctionService.cancel(SELLER, 5L), ErrorCode.AUCTION_HAS_BID);
        assertError(() -> auctionService.cancel(SELLER, 6L), ErrorCode.AUCTION_CLOSED);
        assertError(() -> auctionService.cancel(99L, 5L), ErrorCode.AUCTION_NOT_FOUND);
        verify(dreamService, never()).returnFromAuction(anyLong());
    }

    @Test
    @DisplayName("보관함에 꿈이 없으면 경매를 찾는 SQL을 보내지 않는다")
    void noDreamIds() {
        assertThat(auctionService.findOpenByDreamIds(List.of())).isEmpty();
        verifyNoInteractions(auctionMapper);
    }

    private static void assertError(ThrowingCallable call, ErrorCode expected) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }

    private static Auction auction(LocalDateTime openedAt) {
        return Auction.open(SELLER, dream(10L, Fortune.GOOD, 85), openedAt);
    }

    private static Dream dream(long id, Fortune fortune, Integer score) {
        Dream dream = Dream.keep(
                SELLER,
                "꿈 이야기예요",
                new DreamClassification(fortune, DreamTag.RELATIONSHIP, "설렘", "풀이", "m", score),
                NOW);
        ReflectionTestUtils.setField(dream, "id", id);
        return dream;
    }
}
