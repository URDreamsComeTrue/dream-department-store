package com.mongsang.wallet.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.support.TestLogin;
import com.mongsang.wallet.domain.StarlightHistory;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.service.WalletService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WalletController.class)
class WalletControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WalletService walletService;

    @Test
    @DisplayName("내 잔액을 돌려준다")
    void myWallet() throws Exception {
        given(walletService.getBalance(1L)).willReturn(120);

        mockMvc.perform(get("/api/wallets/me").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(120));
    }

    @Test
    @DisplayName("로그인하지 않으면 401(C003)이다")
    void loginRequired() throws Exception {
        mockMvc.perform(get("/api/wallets/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("C003"));
        mockMvc.perform(get("/api/me/starlight-history")).andExpect(status().isUnauthorized());
        verifyNoInteractions(walletService);
    }

    @Test
    @DisplayName("별빛 내역은 기본 30개, 시각은 +09:00이 붙고 reason은 화면 문구다")
    void history() throws Exception {
        given(walletService.findRecentHistory(1L, 30))
                .willReturn(List.of(new StarlightHistory(
                        5L,
                        1L,
                        -30,
                        StarlightReason.PURCHASE,
                        "꿈값 · 인연 방울",
                        3L,
                        LocalDateTime.of(2026, 12, 21, 9, 0))));

        mockMvc.perform(get("/api/me/starlight-history").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history[0].id").value(5))
                .andExpect(jsonPath("$.history[0].amount").value(-30))
                .andExpect(jsonPath("$.history[0].type").value("PURCHASE"))
                .andExpect(jsonPath("$.history[0].reason").value("꿈값 · 인연 방울"))
                .andExpect(jsonPath("$.history[0].at").value("2026-12-21T09:00:00+09:00"));
    }

    @Test
    @DisplayName("size가 1~100 밖이면 400이다")
    void historySizeOutOfRange() throws Exception {
        mockMvc.perform(get("/api/me/starlight-history").param("size", "0").with(TestLogin.member(1L)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/me/starlight-history").param("size", "101").with(TestLogin.member(1L)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(walletService);
    }
}
