package com.mongsang.bubble.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.bubble.domain.PurchaseDetail;
import com.mongsang.bubble.domain.PurchaseStatus;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.bubble.domain.StarRelease;
import com.mongsang.bubble.service.PurchaseService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PurchaseController.class)
class PurchaseControllerTest {

    private static final String URL = "/api/me/purchases";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PurchaseService purchaseService;

    @Test
    @DisplayName("목록 카드에는 꿈 이야기가 없고, effectUntil은 24시간이 흐르는 꿈(적용이 풀린 꿈 포함)에만 있다")
    void list() throws Exception {
        given(purchaseService.findMine(1L))
                .willReturn(List.of(
                        view(7L, PurchaseStatus.APPLIED, NOW, NOW.plusHours(24)),
                        view(6L, PurchaseStatus.KEPT, null, null),
                        view(5L, PurchaseStatus.KEPT, NOW, NOW.plusHours(3)),
                        view(4L, PurchaseStatus.STAR, NOW, NOW.minusHours(3))));

        mockMvc.perform(get(URL).with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purchases[0].id").value(7))
                .andExpect(jsonPath("$.purchases[0].tag").value("인연"))
                .andExpect(jsonPath("$.purchases[0].wish").value("반가운 소식을 기다리는 당신에게"))
                .andExpect(jsonPath("$.purchases[0].status").value("APPLIED"))
                .andExpect(jsonPath("$.purchases[0].opened").value(true))
                .andExpect(jsonPath("$.purchases[0].effectUntil").value("2026-12-22T09:00:00+09:00"))
                .andExpect(jsonPath("$.purchases[0].content").doesNotExist())
                .andExpect(jsonPath("$.purchases[1].opened").value(false))
                .andExpect(jsonPath("$.purchases[1].effectUntil").doesNotExist())
                .andExpect(jsonPath("$.purchases[2].effectUntil").value("2026-12-21T12:00:00+09:00"))
                .andExpect(jsonPath("$.purchases[3].effectUntil").doesNotExist());
    }

    @Test
    @DisplayName("상세에는 꿈 이야기, 풀이, 맡긴 분의 말, 내 사연이 있다")
    void detail() throws Exception {
        given(purchaseService.getDetail(1L, 7L))
                .willReturn(new PurchaseDetail(view(7L, PurchaseStatus.KEPT, NOW, null), "문이 열리는 꿈", "좋은 풀이"));

        mockMvc.perform(get(URL + "/7").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("문이 열리는 꿈"))
                .andExpect(jsonPath("$.reading").value("좋은 풀이"))
                .andExpect(jsonPath("$.messageToBuyer").value("좋은 날 되세요"))
                .andExpect(jsonPath("$.buyerNote").value("면접"));
    }

    @Test
    @DisplayName("열기는 204, 효과는 끝나는 시각, 별로 놓아주기는 별 수와 완성 여부를 준다")
    void actions() throws Exception {
        given(purchaseService.applyEffect(1L, 7L)).willReturn(NOW.plusHours(24));
        given(purchaseService.release(1L, 7L)).willReturn(new StarRelease(55L, DreamTag.SUCCESS, 7, 7, true));

        mockMvc.perform(post(URL + "/7/open").with(TestLogin.member(1L))).andExpect(status().isNoContent());
        verify(purchaseService).open(1L, 7L);
        mockMvc.perform(post(URL + "/7/effect").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.effectUntil").value("2026-12-22T09:00:00+09:00"));
        mockMvc.perform(post(URL + "/7/release").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.starId").value(55))
                .andExpect(jsonPath("$.tag").value("합격 응원"))
                .andExpect(jsonPath("$.starCount").value(7))
                .andExpect(jsonPath("$.needed").value(7))
                .andExpect(jsonPath("$.completed").value(true));
    }

    @Test
    @DisplayName("규칙 위반은 오류 코드로: 안 연 꿈 422(P002), 이미 별이 된 꿈 409(P003), 남의 구매 404(P001), 비로그인 401")
    void failures() throws Exception {
        given(purchaseService.applyEffect(1L, 7L)).willThrow(new BusinessException(ErrorCode.PURCHASE_NOT_OPENED));
        given(purchaseService.applyEffect(1L, 8L)).willThrow(new BusinessException(ErrorCode.EFFECT_ALREADY_USED));
        willThrow(new BusinessException(ErrorCode.PURCHASE_NOT_FOUND))
                .given(purchaseService)
                .open(1L, 9L);

        mockMvc.perform(post(URL + "/7/effect").with(TestLogin.member(1L)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("P002"));
        mockMvc.perform(post(URL + "/8/effect").with(TestLogin.member(1L)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("P003"));
        mockMvc.perform(post(URL + "/9/open").with(TestLogin.member(1L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("P001"));
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    private static PurchaseView view(long id, PurchaseStatus status, LocalDateTime openedAt, LocalDateTime until) {
        return new PurchaseView(
                id,
                5L,
                10L,
                DreamTag.RELATIONSHIP,
                "설렘",
                "좋은 날 되세요",
                "면접",
                status,
                NOW,
                openedAt,
                until,
                false,
                2L,
                false);
    }
}
