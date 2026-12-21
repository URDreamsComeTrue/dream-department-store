package com.mongsang.member.service;

import com.mongsang.bubble.domain.ActiveEffect;
import com.mongsang.bubble.domain.ConstellationStar;
import com.mongsang.bubble.service.PurchaseService;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.ConstellationPolicy;
import com.mongsang.common.policy.MemberPolicy;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.member.domain.Constellation;
import com.mongsang.member.domain.ConstellationBoard;
import com.mongsang.member.domain.MemberProfile;
import com.mongsang.member.domain.ProfileChange;
import com.mongsang.member.mapper.MemberProfileMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 캐릭터 꾸미기, 안내 NPC, 별자리, 판매자 소식 읽음 (F23, F24, F34, F35) */
@Service
public class MemberProfileService {

    private final MemberProfileMapper memberProfileMapper;
    private final PurchaseService purchaseService;
    private final Clock clock;

    public MemberProfileService(MemberProfileMapper memberProfileMapper, PurchaseService purchaseService, Clock clock) {
        this.memberProfileMapper = memberProfileMapper;
        this.purchaseService = purchaseService;
        this.clock = clock;
    }

    /** 내 프로필. 아직 꾸미지 않았으면 기본값 */
    public MemberProfile getProfile(long memberId) {
        return memberProfileMapper.findByMemberId(memberId).orElseGet(() -> MemberProfile.defaults(memberId));
    }

    /** 지금 캐릭터 주변에 나타나는 꿈 효과 */
    public Optional<ActiveEffect> findActiveEffect(long memberId) {
        return purchaseService.findActiveEffect(memberId);
    }

    /**
     * 프로필을 바꾼다. 보낸 항목만 바뀐다. 고를 수 없는 값이면 400, 완성하지 않은 별자리를 배경으로 고르면 422(S001).
     */
    @Transactional
    public MemberProfile updateProfile(long memberId, ProfileChange change) {
        MemberProfile current = getProfile(memberId);
        String selected = current.selectedConstellation();
        if (change.selectedConstellation() != null) {
            selected = validateConstellation(
                    memberId, change.selectedConstellation().strip());
        }
        MemberProfile next = new MemberProfile(
                memberId,
                pick("avatar", change.avatar(), current.avatar()),
                pick("hair", change.hair(), current.hair()),
                pick("hairColor", change.hairColor(), current.hairColor()),
                pick("skinTone", change.skinTone(), current.skinTone()),
                pick("eyeColor", change.eyeColor(), current.eyeColor()),
                pick("outfit", change.outfit(), current.outfit()),
                pick("outfitDetail", change.outfitDetail(), current.outfitDetail()),
                pick("accessory", change.accessory(), current.accessory()),
                pick("guideNpc", change.guideNpc(), current.guideNpc()),
                selected,
                current.sellerNewsSeenAt());
        memberProfileMapper.upsert(next, LocalDateTime.now(clock));
        return next;
    }

    /** 기운 6종의 별자리와 내가 모은 별 */
    public ConstellationBoard findConstellations(long memberId) {
        List<ConstellationStar> stars = purchaseService.findMyStars(memberId);
        List<Constellation> constellations = Arrays.stream(DreamTag.values())
                .map(tag -> new Constellation(
                        tag,
                        ConstellationPolicy.nameOf(tag),
                        ConstellationPolicy.starsNeeded(tag),
                        stars.stream().filter(star -> star.tag() == tag).toList()))
                .toList();
        return new ConstellationBoard(constellations, getProfile(memberId).selectedConstellation());
    }

    /** 판매자 소식을 읽었다고 남긴다. MY 옆 점과 보관함 카드의 NEW가 사라진다 */
    public void markSellerNewsSeen(long memberId) {
        memberProfileMapper.upsertSellerNewsSeenAt(MemberProfile.defaults(memberId), LocalDateTime.now(clock));
    }

    /** "" 이면 배경을 비우고, 아니면 완성한 별자리인지 확인한다 */
    private String validateConstellation(long memberId, String tagName) {
        if (tagName.isEmpty()) {
            return "";
        }
        DreamTag tag = DreamTag.fromLabel(tagName).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT));
        boolean completed = findConstellations(memberId).constellations().stream()
                .anyMatch(constellation -> constellation.tag() == tag && constellation.completed());
        if (!completed) {
            throw new BusinessException(ErrorCode.CONSTELLATION_NOT_COMPLETED);
        }
        return tag.getLabel();
    }

    private static String pick(String key, String requested, String current) {
        if (requested == null) {
            return current;
        }
        if (!MemberPolicy.isAllowed(key, requested)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return requested;
    }
}
