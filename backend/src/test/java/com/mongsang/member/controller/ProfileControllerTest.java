package com.mongsang.member.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.bubble.domain.ActiveEffect;
import com.mongsang.bubble.domain.ConstellationStar;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.member.domain.Constellation;
import com.mongsang.member.domain.ConstellationBoard;
import com.mongsang.member.domain.MemberProfile;
import com.mongsang.member.domain.ProfileChange;
import com.mongsang.member.service.AccountDeletionService;
import com.mongsang.member.service.MemberProfileService;
import com.mongsang.member.service.MemberService;
import com.mongsang.support.TestLogin;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(ProfileController.class)
class ProfileControllerTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MemberProfileService memberProfileService;

    @MockitoBean
    private MemberService memberService;

    @MockitoBean
    private AccountDeletionService accountDeletionService;

    @Test
    @DisplayName("프로필은 꾸미기 값과 지금 꿈 효과를 준다. 효과가 없으면 effect는 null")
    void findProfile() throws Exception {
        given(memberProfileService.getProfile(1L)).willReturn(MemberProfile.defaults(1L));
        given(memberProfileService.findActiveEffect(1L))
                .willReturn(Optional.of(new ActiveEffect(7L, DreamTag.WEALTH, NOW.plusHours(24))));
        given(memberProfileService.getProfile(2L)).willReturn(MemberProfile.defaults(2L));
        given(memberProfileService.findActiveEffect(2L)).willReturn(Optional.empty());

        mockMvc.perform(get("/api/me/profile").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar").value("sleepy"))
                .andExpect(jsonPath("$.guideNpc").value("luna"))
                .andExpect(jsonPath("$.selectedConstellation").value(""))
                .andExpect(jsonPath("$.effect.purchaseId").value(7))
                .andExpect(jsonPath("$.effect.tag").value("풍요"))
                .andExpect(jsonPath("$.effect.effectUntil").value("2026-12-22T09:00:00+09:00"));
        mockMvc.perform(get("/api/me/profile").with(TestLogin.member(2L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.effect").doesNotExist());
    }

    @Test
    @DisplayName("프로필 바꾸기는 보낸 항목을 넘기고, 완성 안 한 별자리는 422(S001)")
    void updateProfile() throws Exception {
        given(memberProfileService.updateProfile(
                        1L, new ProfileChange("boy", null, null, null, null, null, null, null, null, null)))
                .willReturn(new MemberProfile(
                        1L, "boy", "long", "brown", "peach", "night", "pink", "gold", "bow", "luna", "", null));
        given(memberProfileService.findActiveEffect(1L)).willReturn(Optional.empty());
        given(memberProfileService.updateProfile(eq(2L), any()))
                .willThrow(new BusinessException(ErrorCode.CONSTELLATION_NOT_COMPLETED));

        mockMvc.perform(put("/api/me/profile")
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatar\":\"boy\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avatar").value("boy"));
        mockMvc.perform(put("/api/me/profile")
                        .with(TestLogin.member(2L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"selectedConstellation\":\"합격 응원\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("S001"));
    }

    @Test
    @DisplayName("별자리 탭은 기운마다 이름, 필요한 별, 모은 별(소원 문구 포함), 완성 여부를 준다")
    void constellations() throws Exception {
        ConstellationStar star = new ConstellationStar(3L, 1L, 7L, DreamTag.SUCCESS, "설렘", NOW);
        given(memberProfileService.findConstellations(1L))
                .willReturn(new ConstellationBoard(
                        List.of(new Constellation(DreamTag.SUCCESS, "왕관자리", 7, List.of(star))), "합격 응원"));

        mockMvc.perform(get("/api/me/constellations").with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selectedConstellation").value("합격 응원"))
                .andExpect(jsonPath("$.constellations[0].tag").value("합격 응원"))
                .andExpect(jsonPath("$.constellations[0].name").value("왕관자리"))
                .andExpect(jsonPath("$.constellations[0].needed").value(7))
                .andExpect(jsonPath("$.constellations[0].completed").value(false))
                .andExpect(jsonPath("$.constellations[0].stars[0].id").value(3))
                .andExpect(jsonPath("$.constellations[0].stars[0].wish").isNotEmpty())
                .andExpect(jsonPath("$.constellations[0].stars[0].createdAt").value("2026-12-21T09:00:00+09:00"));
    }

    @Test
    @DisplayName("판매자 소식을 읽으면 204")
    void sellerNewsSeen() throws Exception {
        mockMvc.perform(post("/api/me/seller-news/seen").with(TestLogin.member(1L)))
                .andExpect(status().isNoContent());
        verify(memberProfileService).markSellerNewsSeen(1L);
    }

    @Test
    @DisplayName("닉네임 바꾸기는 바뀐 닉네임을 주고, 비로그인은 401, nickname이 없으면 400")
    void nickname() throws Exception {
        given(memberService.changeNickname(1L, "별지기")).willReturn("별지기");

        mockMvc.perform(patch("/api/me/nickname")
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"별지기\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("별지기"));
        mockMvc.perform(patch("/api/me/nickname")
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/me/nickname")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"별지기\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("탈퇴하면 204이고 세션이 끊긴다. 비밀번호가 틀리면 422(A009)이고 세션은 남는다")
    void withdraw() throws Exception {
        willThrow(new BusinessException(ErrorCode.WRONG_PASSWORD))
                .given(accountDeletionService)
                .withdraw(2L, "wrong");

        MvcResult done = mockMvc.perform(delete("/api/me/account")
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"password1\"}"))
                .andExpect(status().isNoContent())
                .andReturn();
        verify(accountDeletionService).withdraw(1L, "password1");
        assertThat(done.getRequest().getSession(false)).isNull();

        MvcResult failed = mockMvc.perform(delete("/api/me/account")
                        .with(TestLogin.member(2L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"wrong\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("A009"))
                .andReturn();
        assertThat(failed.getRequest().getSession(false)).isNotNull();

        mockMvc.perform(delete("/api/me/account").with(TestLogin.member(3L))).andExpect(status().isNoContent());
        verify(accountDeletionService).withdraw(3L, null);
    }
}
