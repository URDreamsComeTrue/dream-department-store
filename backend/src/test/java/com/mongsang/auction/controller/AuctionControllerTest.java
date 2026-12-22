package com.mongsang.auction.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.AuctionBoard;
import com.mongsang.auction.domain.AuctionListing;
import com.mongsang.auction.domain.BidResult;
import com.mongsang.auction.service.AuctionService;
import com.mongsang.auction.service.BidService;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.support.TestLogin;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuctionController.class)
class AuctionControllerTest {

    private static final String URL = "/api/auctions";
    private static final long SELLER = 2L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuctionService auctionService;

    @MockitoBean
    private BidService bidService;

    @Test
    @DisplayName("특별관은 비회원도 보고, 꿈 이야기와 풀이는 나오지 않는다")
    void boardForGuest() throws Exception {
        given(auctionService.getBoard()).willReturn(new AuctionBoard(List.of(auction()), List.of()));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.open[0].id").value(5))
                .andExpect(jsonPath("$.open[0].tag").value("인연"))
                .andExpect(jsonPath("$.open[0].grade").value(4))
                .andExpect(jsonPath("$.open[0].currentPrice").value(80))
                .andExpect(jsonPath("$.open[0].minimumNextBid").value(80))
                .andExpect(jsonPath("$.open[0].mine").value(false))
                .andExpect(jsonPath("$.open[0].endsAt").value("2026-12-24T12:00:00+09:00"))
                .andExpect(jsonPath("$.open[0].content").doesNotExist())
                .andExpect(jsonPath("$.open[0].reading").doesNotExist())
                .andExpect(jsonPath("$.ended").isEmpty());
    }

    @Test
    @DisplayName("보관한 꿈을 올리면 201과 내 경매를 돌려준다")
    void open() throws Exception {
        given(auctionService.open(SELLER, new AuctionListing(10L, null, null))).willReturn(auction());

        mockMvc.perform(post(URL)
                        .with(TestLogin.member(SELLER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dreamId\":10}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mine").value(true));
    }

    @Test
    @DisplayName("비회원은 401, 꿈을 고르지 않았거나 두 방식을 섞어 보내면 400")
    void openRejected() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"dreamId\":10}"))
                .andExpect(status().isUnauthorized());
        for (String body : List.of("{}", "{\"dreamId\":10,\"content\":\"꿈\",\"classificationToken\":\"t\"}")) {
            mockMvc.perform(post(URL)
                            .with(TestLogin.member(SELLER))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(auctionService);
    }

    @Test
    @DisplayName("경매를 내리면 204, 입찰이 들어왔으면 409")
    void cancel() throws Exception {
        willThrow(new BusinessException(ErrorCode.AUCTION_HAS_BID))
                .given(auctionService)
                .cancel(SELLER, 6L);

        mockMvc.perform(post(URL + "/5/cancel").with(TestLogin.member(SELLER))).andExpect(status().isNoContent());
        mockMvc.perform(post(URL + "/6/cancel").with(TestLogin.member(SELLER)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("X004"));
        verify(auctionService).cancel(SELLER, 5L);
    }

    @Test
    @DisplayName("입찰하면 201과 잔액을 돌려주고, 금액이 없거나 0 이하면 400, 비회원은 401")
    void bid() throws Exception {
        given(bidService.bid(3L, 5L, 90)).willReturn(new BidResult(auction(), 10));

        mockMvc.perform(post(URL + "/5/bids")
                        .with(TestLogin.member(3L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":90}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.auction.id").value(5))
                .andExpect(jsonPath("$.balance").value(10));
        for (String body : List.of("{}", "{\"amount\":0}", "{\"amount\":-5}")) {
            mockMvc.perform(post(URL + "/5/bids")
                            .with(TestLogin.member(3L))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(post(URL + "/5/bids")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":90}"))
                .andExpect(status().isUnauthorized());
    }

    private static Auction auction() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 22, 12, 0);
        Dream dream = Dream.keep(
                SELLER,
                "꿈 이야기예요",
                new DreamClassification(Fortune.GOOD, DreamTag.RELATIONSHIP, "설렘", "풀이", "m", 85),
                now);
        ReflectionTestUtils.setField(dream, "id", 10L);
        Auction auction = Auction.open(SELLER, dream, now);
        ReflectionTestUtils.setField(auction, "id", 5L);
        return auction;
    }
}
