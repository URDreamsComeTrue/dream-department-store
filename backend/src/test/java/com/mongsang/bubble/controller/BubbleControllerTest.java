package com.mongsang.bubble.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.bubble.domain.Bubble;
import com.mongsang.bubble.domain.BubbleListing;
import com.mongsang.bubble.domain.BubbleSlice;
import com.mongsang.bubble.domain.PurchaseReceipt;
import com.mongsang.bubble.service.BubbleService;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.domain.DreamTag;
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

@WebMvcTest(BubbleController.class)
class BubbleControllerTest {

    private static final String URL = "/api/bubbles";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BubbleService bubbleService;

    @Test
    @DisplayName("진열장 목록은 비회원도 보고, 꿈 이야기 없이 기운, 분위기, 소원 문구만 준다")
    void showcaseForGuest() throws Exception {
        given(bubbleService.findShowcase(null, null, 0, 20))
                .willReturn(new BubbleSlice(List.of(bubble(5L, 2L)), false));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bubbles[0].id").value(5))
                .andExpect(jsonPath("$.bubbles[0].tag").value("인연"))
                .andExpect(jsonPath("$.bubbles[0].mood").value("설렘"))
                .andExpect(jsonPath("$.bubbles[0].wish").value("반가운 소식을 기다리는 당신에게"))
                .andExpect(jsonPath("$.bubbles[0].price").value(30))
                .andExpect(jsonPath("$.bubbles[0].mine").value(false))
                .andExpect(jsonPath("$.bubbles[0].content").doesNotExist())
                .andExpect(jsonPath("$.bubbles[0].messageToBuyer").doesNotExist())
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("로그인하면 내가 맡긴 방울에 mine이 붙고, 기운 필터 \"전체\"는 거르지 않는다. 모르는 기운은 400")
    void showcaseForMember() throws Exception {
        given(bubbleService.findShowcase(2L, null, 0, 20)).willReturn(new BubbleSlice(List.of(bubble(5L, 2L)), false));
        given(bubbleService.findShowcase(2L, DreamTag.RELATIONSHIP, 0, 20))
                .willReturn(new BubbleSlice(List.of(), false));

        mockMvc.perform(get(URL).param("tag", "전체").with(TestLogin.member(2L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bubbles[0].mine").value(true));
        mockMvc.perform(get(URL).param("tag", "인연").with(TestLogin.member(2L))).andExpect(status().isOk());
        mockMvc.perform(get(URL).param("tag", "행운")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("보관한 꿈을 맡기면 201과 방울을 돌려준다")
    void list() throws Exception {
        given(bubbleService.list(2L, new BubbleListing(10L, null, null, DreamTag.RELATIONSHIP, "좋은 날 되세요")))
                .willReturn(bubble(5L, 2L));

        mockMvc.perform(post(URL)
                        .with(TestLogin.member(2L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dreamId\":10,\"tag\":\"인연\",\"messageToBuyer\":\" 좋은 날 되세요 \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.mine").value(true));
    }

    @Test
    @DisplayName("dreamId와 content를 둘 다 보내거나 둘 다 없으면, 남길 말이 80자를 넘으면 400")
    void invalidList() throws Exception {
        String[] bodies = {
            "{\"tag\":\"인연\"}",
            "{\"dreamId\":10,\"content\":\"꿈 이야기예요\",\"classificationToken\":\"t\",\"tag\":\"인연\"}",
            "{\"content\":\"꿈 이야기예요\",\"tag\":\"인연\"}",
            "{\"dreamId\":10,\"tag\":\"인연\",\"messageToBuyer\":\"" + "가".repeat(81) + "\"}",
            "{\"dreamId\":10}"
        };
        for (String body : bodies) {
            mockMvc.perform(post(URL)
                            .with(TestLogin.member(2L))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(bubbleService);
    }

    @Test
    @DisplayName("데려오면 201과 구매 ID, 잔액을 돌려준다. 사연은 없어도 된다")
    void purchase() throws Exception {
        given(bubbleService.purchase(1L, 5L, "면접")).willReturn(new PurchaseReceipt(100L, 5L, 30, 70));
        given(bubbleService.purchase(1L, 6L, "")).willReturn(new PurchaseReceipt(101L, 6L, 30, 40));

        mockMvc.perform(post(URL + "/5/purchase")
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"buyerNote\":\"면접\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.purchaseId").value(100))
                .andExpect(jsonPath("$.balance").value(70));
        mockMvc.perform(post(URL + "/6/purchase").with(TestLogin.member(1L)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.purchaseId").value(101));
    }

    @Test
    @DisplayName("이미 팔렸으면 409(B006), 별빛이 모자라면 422(B002), 비로그인은 401")
    void purchaseFailures() throws Exception {
        given(bubbleService.purchase(eq(1L), eq(5L), any()))
                .willThrow(new BusinessException(ErrorCode.BUBBLE_ALREADY_TAKEN));
        given(bubbleService.purchase(eq(1L), eq(6L), any()))
                .willThrow(new BusinessException(ErrorCode.INSUFFICIENT_STARLIGHT));

        mockMvc.perform(post(URL + "/5/purchase").with(TestLogin.member(1L)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("B006"));
        mockMvc.perform(post(URL + "/6/purchase").with(TestLogin.member(1L)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("B002"));
        mockMvc.perform(post(URL + "/6/purchase")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("진열 취소는 200과 WITHDRAWN, 그사이 팔렸으면 409(B007)")
    void withdraw() throws Exception {
        willThrow(new BusinessException(ErrorCode.BUBBLE_TAKEN_NOT_WITHDRAWABLE))
                .given(bubbleService)
                .withdraw(2L, 6L);

        mockMvc.perform(post(URL + "/5/withdraw").with(TestLogin.member(2L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bubbleId").value(5))
                .andExpect(jsonPath("$.status").value("WITHDRAWN"));
        verify(bubbleService).withdraw(2L, 5L);
        mockMvc.perform(post(URL + "/6/withdraw").with(TestLogin.member(2L)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("B007"));
    }

    @Test
    @DisplayName("페이지 범위가 틀리면 400")
    void invalidPage() throws Exception {
        mockMvc.perform(get(URL).param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get(URL).param("size", "101")).andExpect(status().isBadRequest());
        org.mockito.Mockito.verify(bubbleService, org.mockito.Mockito.never())
                .findShowcase(any(), any(), anyInt(), anyInt());
        verify(bubbleService, org.mockito.Mockito.never()).withdraw(anyLong(), anyLong());
    }

    private static Bubble bubble(long id, long sellerId) {
        Bubble bubble = Bubble.list(
                10L, sellerId, DreamTag.RELATIONSHIP, "설렘", "좋은 날 되세요", LocalDateTime.of(2026, 12, 21, 9, 0));
        ReflectionTestUtils.setField(bubble, "id", id);
        return bubble;
    }
}
