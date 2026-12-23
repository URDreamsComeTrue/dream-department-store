package com.mongsang.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.bubble.domain.ConstellationStar;
import com.mongsang.bubble.service.PurchaseService;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.member.domain.Constellation;
import com.mongsang.member.domain.ConstellationBoard;
import com.mongsang.member.domain.MemberProfile;
import com.mongsang.member.domain.ProfileChange;
import com.mongsang.member.mapper.MemberProfileMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MemberProfileServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-21T00:00:00Z"), ZoneId.of("Asia/Seoul"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final long MEMBER = 1L;

    @Mock
    private MemberProfileMapper memberProfileMapper;

    @Mock
    private PurchaseService purchaseService;

    private MemberProfileService memberProfileService;

    @BeforeEach
    void setUp() {
        memberProfileService = new MemberProfileService(memberProfileMapper, purchaseService, CLOCK);
    }

    @Test
    @DisplayName("아직 꾸미지 않은 회원은 기본 모습을 받는다")
    void defaultsWhenNoRow() {
        given(memberProfileMapper.findByMemberId(MEMBER)).willReturn(Optional.empty());

        MemberProfile profile = memberProfileService.getProfile(MEMBER);

        assertThat(profile).isEqualTo(MemberProfile.defaults(MEMBER));
        assertThat(profile.avatar()).isEqualTo("sleepy");
        assertThat(profile.selectedConstellation()).isEmpty();
    }

    @Test
    @DisplayName("보낸 항목만 바뀌고 나머지는 그대로 저장된다")
    void updateOnlySentFields() {
        given(memberProfileMapper.findByMemberId(MEMBER)).willReturn(Optional.empty());

        MemberProfile updated = memberProfileService.updateProfile(
                MEMBER, new ProfileChange("boy", null, null, null, null, null, null, "crown", "owl", null));

        assertThat(updated.avatar()).isEqualTo("boy");
        assertThat(updated.accessory()).isEqualTo("crown");
        assertThat(updated.guideNpc()).isEqualTo("owl");
        assertThat(updated.hair()).isEqualTo("long");
        verify(memberProfileMapper).upsert(updated, NOW);
    }

    @Test
    @DisplayName("잠꾸러기 캐릭터를 고를 수 있다")
    void updateToSleepyAvatar() {
        MemberProfile girl = new MemberProfile(
                MEMBER, "girl", "long", "brown", "peach", "night", "pink", "gold", "bow", "luna", "", null);
        given(memberProfileMapper.findByMemberId(MEMBER)).willReturn(Optional.of(girl));

        MemberProfile updated = memberProfileService.updateProfile(
                MEMBER, new ProfileChange("sleepy", null, "purple", null, null, "blue", null, "none", null, null));

        assertThat(updated.avatar()).isEqualTo("sleepy");
        verify(memberProfileMapper).upsert(updated, NOW);
    }

    @Test
    @DisplayName("고를 수 없는 꾸미기 값이면 400이고 저장하지 않는다")
    void rejectUnknownChoice() {
        given(memberProfileMapper.findByMemberId(MEMBER)).willReturn(Optional.empty());

        assertThatThrownBy(() -> memberProfileService.updateProfile(
                        MEMBER, new ProfileChange(null, "mohawk", null, null, null, null, null, null, null, null)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
        verify(memberProfileMapper, never()).upsert(any(), any());
    }

    @Test
    @DisplayName("완성하지 않은 별자리를 배경으로 고르면 422(S001)")
    void rejectIncompleteConstellation() {
        given(memberProfileMapper.findByMemberId(MEMBER)).willReturn(Optional.empty());
        given(purchaseService.findMyStars(MEMBER)).willReturn(stars(DreamTag.SUCCESS, 6));

        assertThatThrownBy(() -> memberProfileService.updateProfile(MEMBER, background("합격 응원")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONSTELLATION_NOT_COMPLETED);
        verify(memberProfileMapper, never()).upsert(any(), any());
    }

    @Test
    @DisplayName("완성한 별자리는 배경으로 고를 수 있고, 빈 문자열을 보내면 배경을 비운다")
    void selectAndClearConstellation() {
        given(memberProfileMapper.findByMemberId(MEMBER)).willReturn(Optional.empty());
        given(purchaseService.findMyStars(MEMBER)).willReturn(stars(DreamTag.SUCCESS, 7));

        assertThat(memberProfileService
                        .updateProfile(MEMBER, background(" 합격 응원 "))
                        .selectedConstellation())
                .isEqualTo("합격 응원");
        assertThat(memberProfileService.updateProfile(MEMBER, background("")).selectedConstellation())
                .isEmpty();
    }

    @Test
    @DisplayName("없는 기운 이름을 배경으로 보내면 400")
    void rejectUnknownTag() {
        given(memberProfileMapper.findByMemberId(MEMBER)).willReturn(Optional.empty());

        assertThatThrownBy(() -> memberProfileService.updateProfile(MEMBER, background("없는 기운")))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("별자리 판은 기운 6종을 고정 순서로, 모은 별과 완성 여부를 붙여 준다")
    void constellationBoard() {
        given(memberProfileMapper.findByMemberId(MEMBER)).willReturn(Optional.empty());
        given(purchaseService.findMyStars(MEMBER)).willReturn(stars(DreamTag.WEALTH, 8));

        ConstellationBoard board = memberProfileService.findConstellations(MEMBER);

        assertThat(board.constellations()).extracting(Constellation::tag).containsExactly(DreamTag.values());
        Constellation wealth = board.constellations().get(DreamTag.WEALTH.ordinal());
        assertThat(wealth.name()).isEqualTo("복주머니자리");
        assertThat(wealth.stars()).hasSize(8);
        assertThat(wealth.completed()).isTrue();
        assertThat(board.constellations().get(0).completed()).isFalse();
        assertThat(board.selectedConstellation()).isEmpty();
    }

    @Test
    @DisplayName("판매자 소식을 읽으면 지금 시각을 남긴다")
    void markSellerNewsSeen() {
        memberProfileService.markSellerNewsSeen(MEMBER);

        verify(memberProfileMapper).upsertSellerNewsSeenAt(MemberProfile.defaults(MEMBER), NOW);
    }

    private static ProfileChange background(String tag) {
        return new ProfileChange(null, null, null, null, null, null, null, null, null, tag);
    }

    private static List<ConstellationStar> stars(DreamTag tag, int count) {
        return LongStream.rangeClosed(1, count)
                .mapToObj(id -> new ConstellationStar(id, MEMBER, 100 + id, tag, "설렘", NOW))
                .toList();
    }
}
