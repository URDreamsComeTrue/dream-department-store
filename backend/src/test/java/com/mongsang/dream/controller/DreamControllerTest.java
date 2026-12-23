package com.mongsang.dream.controller;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mongsang.auction.service.AuctionService;
import com.mongsang.bubble.domain.BubbleStatus;
import com.mongsang.bubble.domain.ReviewReaction;
import com.mongsang.bubble.domain.SellerNews;
import com.mongsang.bubble.service.SellerNewsService;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamKeepResult;
import com.mongsang.dream.domain.DreamListFilter;
import com.mongsang.dream.domain.DreamSlice;
import com.mongsang.dream.domain.DreamStatus;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import com.mongsang.dream.service.DreamService;
import com.mongsang.member.domain.MemberProfile;
import com.mongsang.member.service.MemberProfileService;
import com.mongsang.support.TestLogin;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** 보관함 API의 HTTP 요청/응답 형식만 검사한다. Service는 가짜(MockitoBean)로 바꾼다. */
@WebMvcTest(DreamController.class)
class DreamControllerTest {

    private static final String URL = "/api/me/dreams";
    private static final Dream DREAM = Dream.keep(
            1L,
            "문이 열리는 꿈을 꿨어요",
            new DreamClassification(Fortune.GOOD, DreamTag.SUCCESS, "설렘", "좋은 꿈이에요.", "m", 85),
            LocalDateTime.of(2026, 12, 21, 9, 0));

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuctionService auctionService;

    @MockitoBean
    private DreamService dreamService;

    @MockitoBean
    private SellerNewsService sellerNewsService;

    @MockitoBean
    private MemberProfileService memberProfileService;

    @BeforeEach
    void setUp() {
        given(memberProfileService.getProfile(1L)).willReturn(MemberProfile.defaults(1L));
    }

    @Test
    @DisplayName("새로 보관하면 201과 꿈을 돌려준다. 기운은 한국어 이름이다")
    void keepCreated() throws Exception {
        given(dreamService.keep(1L, "문이 열리는 꿈을 꿨어요", "token")).willReturn(new DreamKeepResult(DREAM, true));

        mockMvc.perform(post(URL)
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"문이 열리는 꿈을 꿨어요\",\"classificationToken\":\"token\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("문이 열리는 꿈을 꿨어요"))
                .andExpect(jsonPath("$.fortune").value("GOOD"))
                .andExpect(jsonPath("$.tag").value("합격 응원"))
                .andExpect(jsonPath("$.status").value("KEPT"));
    }

    @Test
    @DisplayName("이미 보관한 내용이면 200으로 기존 꿈을 돌려준다")
    void keepExisting() throws Exception {
        given(dreamService.keep(1L, "문이 열리는 꿈을 꿨어요", "token")).willReturn(new DreamKeepResult(DREAM, false));

        mockMvc.perform(post(URL)
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"문이 열리는 꿈을 꿨어요\",\"classificationToken\":\"token\"}"))
                .andExpect(status().isOk());
    }

    private static MemberProfile withSeenAt(MemberProfile p, LocalDateTime seenAt) {
        return new MemberProfile(
                p.memberId(),
                p.avatar(),
                p.hair(),
                p.hairColor(),
                p.skinTone(),
                p.eyeColor(),
                p.outfit(),
                p.outfitDetail(),
                p.accessory(),
                p.guideNpc(),
                p.selectedConstellation(),
                seenAt);
    }

    @Test
    @DisplayName("회원 헤더가 없으면 401(C003)이다")
    void loginRequired() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("C003"));
        verifyNoInteractions(dreamService);
    }

    @Test
    @DisplayName("표가 없거나 꿈이 너무 짧으면 400이다")
    void keepValidation() throws Exception {
        mockMvc.perform(post(URL)
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"문이 열리는 꿈을 꿨어요\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(URL)
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"짧음\",\"classificationToken\":\"token\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(dreamService);
    }

    @Test
    @DisplayName("목록은 필터, 페이지를 받아 꿈 목록과 다음 페이지 여부를 돌려준다")
    void findMyDreams() throws Exception {
        given(dreamService.findMyDreams(1L, DreamListFilter.LISTED, 1, 10))
                .willReturn(new DreamSlice(List.of(DREAM), true));

        mockMvc.perform(get(URL).with(TestLogin.member(1L))
                        .param("filter", "LISTED")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dreams[0].tag").value("합격 응원"))
                .andExpect(jsonPath("$.dreams[0].bubble").doesNotExist())
                .andExpect(jsonPath("$.dreams[0].isNew").value(false))
                .andExpect(jsonPath("$.counts.ALL").value(0))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    @DisplayName("맡긴 꿈 카드에는 방울 요약, 판매자 소식(사연, 고마운 마음), 읽은 뒤 새 소식이면 NEW와 필터별 개수가 붙는다")
    void findMyDreamsWithSellerNews() throws Exception {
        LocalDateTime listedAt = LocalDateTime.of(2026, 12, 21, 9, 0);
        ReflectionTestUtils.setField(DREAM, "id", 10L);
        SellerNews news = new SellerNews(
                10L,
                5L,
                BubbleStatus.SOLD,
                DreamTag.SUCCESS,
                "좋은 날 되세요",
                listedAt,
                false,
                Optional.of(new SellerNews.Taken(
                        listedAt.plusHours(1),
                        30,
                        "면접",
                        Optional.of(new SellerNews.Thanks(
                                List.of(ReviewReaction.LIKED, ReviewReaction.HELPED),
                                "고마워요",
                                listedAt.plusHours(3))))));
        given(memberProfileService.getProfile(1L))
                .willReturn(withSeenAt(MemberProfile.defaults(1L), listedAt.plusHours(2)));
        given(dreamService.findMyDreams(1L, DreamListFilter.ALL, 0, 20))
                .willReturn(new DreamSlice(List.of(DREAM), false));
        given(sellerNewsService.findByDreamIds(1L, List.of(10L))).willReturn(Map.of(10L, news));
        given(dreamService.countMyDreams(1L))
                .willReturn(Map.of(
                        DreamListFilter.ALL,
                        3,
                        DreamListFilter.KEPT,
                        2,
                        DreamListFilter.LISTED,
                        0,
                        DreamListFilter.GIVEN,
                        1));

        mockMvc.perform(get(URL).with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dreams[0].bubble.id").value(5))
                .andExpect(jsonPath("$.dreams[0].bubble.status").value("SOLD"))
                .andExpect(jsonPath("$.dreams[0].bubble.wish").isNotEmpty())
                .andExpect(jsonPath("$.dreams[0].bubble.messageToBuyer").value("좋은 날 되세요"))
                .andExpect(jsonPath("$.dreams[0].news.takenAt").value("2026-12-21T10:00:00+09:00"))
                .andExpect(jsonPath("$.dreams[0].news.price").value(30))
                .andExpect(jsonPath("$.dreams[0].news.buyerNote").value("면접"))
                .andExpect(jsonPath("$.dreams[0].news.review.reactions[0]").value("LIKED"))
                .andExpect(jsonPath("$.dreams[0].news.review.message").value("고마워요"))
                .andExpect(jsonPath("$.dreams[0].isNew").value(true))
                .andExpect(jsonPath("$.counts.ALL").value(3))
                .andExpect(jsonPath("$.counts.KEPT").value(2))
                .andExpect(jsonPath("$.counts.LISTED").value(0))
                .andExpect(jsonPath("$.counts.GIVEN").value(1));
    }

    @ParameterizedTest
    @EnumSource(DreamStatus.class)
    @DisplayName("누가 데려간 꿈(GIVEN)만 꿈 이야기와 풀이를 응답에서 빼고, 기운과 분위기와 적은 날은 남긴다")
    void hideStoryOfGivenDream(DreamStatus dreamStatus) throws Exception {
        // given
        Dream dream = dreamWithStatus(dreamStatus);
        given(dreamService.findMyDreams(1L, DreamListFilter.ALL, 0, 20))
                .willReturn(new DreamSlice(List.of(dream), false));

        // when
        ResultActions result = mockMvc.perform(get(URL).with(TestLogin.member(1L)));

        // then
        boolean given = dreamStatus == DreamStatus.GIVEN;
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.dreams[0].content").value(given ? nullValue() : is("문이 열리는 꿈을 꿨어요")))
                .andExpect(jsonPath("$.dreams[0].reading").value(given ? nullValue() : is("좋은 꿈이에요.")))
                .andExpect(jsonPath("$.dreams[0].tag").value("합격 응원"))
                .andExpect(jsonPath("$.dreams[0].mood").value("설렘"))
                .andExpect(jsonPath("$.dreams[0].createdAt").value("2026-12-21T09:00:00+09:00"));
    }

    @Test
    @DisplayName("데려간 꿈과 같은 내용을 다시 보관하려 해도 기존 꿈의 이야기와 풀이는 돌려주지 않는다")
    void keepExistingGivenDream() throws Exception {
        // given
        given(dreamService.keep(1L, "문이 열리는 꿈을 꿨어요", "token"))
                .willReturn(new DreamKeepResult(dreamWithStatus(DreamStatus.GIVEN), false));

        // when & then
        mockMvc.perform(post(URL)
                        .with(TestLogin.member(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"문이 열리는 꿈을 꿨어요\",\"classificationToken\":\"token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GIVEN"))
                .andExpect(jsonPath("$.content").value(nullValue()))
                .andExpect(jsonPath("$.reading").value(nullValue()));
    }

    /** 상태는 SQL로만 바뀌므로 테스트에서는 필드에 직접 넣는다. 다른 테스트와 섞이지 않게 매번 새로 만든다 */
    private static Dream dreamWithStatus(DreamStatus status) {
        Dream dream = Dream.keep(
                1L,
                "문이 열리는 꿈을 꿨어요",
                new DreamClassification(Fortune.GOOD, DreamTag.SUCCESS, "설렘", "좋은 꿈이에요.", "m", 85),
                LocalDateTime.of(2026, 12, 21, 9, 0));
        ReflectionTestUtils.setField(dream, "id", 20L);
        ReflectionTestUtils.setField(dream, "status", status);
        return dream;
    }

    @Test
    @DisplayName("필터를 생략하면 전체, 첫 페이지, 20개다")
    void findMyDreamsDefaults() throws Exception {
        given(dreamService.findMyDreams(1L, DreamListFilter.ALL, 0, 20)).willReturn(new DreamSlice(List.of(), false));

        mockMvc.perform(get(URL).with(TestLogin.member(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dreams").isEmpty())
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("모르는 필터, 음수 페이지, 너무 큰 size는 400이다")
    void findMyDreamsInvalidParams() throws Exception {
        mockMvc.perform(get(URL).with(TestLogin.member(1L)).param("filter", "SOLD"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(URL).with(TestLogin.member(1L)).param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get(URL).with(TestLogin.member(1L)).param("size", "101"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(dreamService);
    }

    @Test
    @DisplayName("삭제하면 204, 없는 꿈이면 404(D004)다")
    void deleteDream() throws Exception {
        mockMvc.perform(delete(URL + "/10").with(TestLogin.member(1L))).andExpect(status().isNoContent());
        verify(dreamService).delete(1L, 10L);

        willThrow(new BusinessException(ErrorCode.DREAM_NOT_FOUND))
                .given(dreamService)
                .delete(1L, 11L);
        mockMvc.perform(delete(URL + "/11").with(TestLogin.member(1L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("D004"));
    }
}
