package com.mongsang.auction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.Bid;
import com.mongsang.auction.mapper.AuctionMapper;
import com.mongsang.auction.mapper.BidMapper;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
class BidServiceTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 22, 12, 0);

    @Mock
    private AuctionMapper auctionMapper;

    @Mock
    private BidMapper bidMapper;

    @Mock
    private WalletService walletService;

    private BidService bidService;

    @BeforeEach
    void setUp() {
        bidService = new BidService(
                auctionMapper,
                bidMapper,
                walletService,
                Clock.fixed(NOW.atZone(SEOUL).toInstant(), SEOUL));
    }

    @Test
    @DisplayName("더 높게 입찰하면 두 지갑을 잠근 뒤 내 입찰금을 맡고 직전 입찰자에게 전액 돌려준다")
    void outbid() {
        Auction auction = auction(NOW);
        ReflectionTestUtils.setField(auction, "highestBid", 80);
        ReflectionTestUtils.setField(auction, "highestBidderId", 1L);
        given(auctionMapper.findByIdForUpdate(5L)).willReturn(Optional.of(auction));
        given(auctionMapper.findById(5L)).willReturn(Optional.of(auction));
        given(walletService.spend(eq(2L), eq(90), eq(StarlightReason.AUCTION_BID), anyString(), eq(5L)))
                .willReturn(10);

        assertThat(bidService.bid(2L, 5L, 90).balance()).isEqualTo(10);

        InOrder order = inOrder(walletService);
        order.verify(walletService).lockInOrder(2L, 1L);
        order.verify(walletService).spend(eq(2L), eq(90), any(), anyString(), eq(5L));
        order.verify(walletService).earn(eq(1L), eq(80), eq(StarlightReason.AUCTION_REFUND), anyString(), eq(5L));
        verify(auctionMapper).updateHighestBid(5L, 2L, 90);
        verify(bidMapper).insert(new Bid(5L, 2L, 90, NOW));
    }

    @Test
    @DisplayName("마감 시각 정각부터는 입찰을 받지 않는다")
    void closedAtDeadline() {
        given(auctionMapper.findByIdForUpdate(5L)).willReturn(Optional.of(auction(NOW.minusHours(48))));

        assertThatThrownBy(() -> bidService.bid(2L, 5L, 100))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AUCTION_CLOSED));
        verifyNoInteractions(walletService, bidMapper);
        verify(auctionMapper, never()).updateHighestBid(anyLong(), anyLong(), anyInt());
    }

    private static Auction auction(LocalDateTime openedAt) {
        Dream dream = Dream.keep(
                9L,
                "꿈 이야기예요",
                new DreamClassification(Fortune.GOOD, DreamTag.RELATIONSHIP, "설렘", "풀이", "m", 85),
                openedAt);
        ReflectionTestUtils.setField(dream, "id", 10L);
        Auction auction = Auction.open(9L, dream, openedAt);
        ReflectionTestUtils.setField(auction, "id", 5L);
        return auction;
    }
}
