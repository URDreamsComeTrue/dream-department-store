package com.mongsang.member.dto;

import com.mongsang.bubble.domain.ConstellationStar;
import com.mongsang.common.policy.BubblePolicy;
import com.mongsang.common.time.SeoulTime;
import com.mongsang.member.domain.Constellation;
import java.time.OffsetDateTime;
import java.util.List;

/** 기운 하나의 별자리 */
public record ConstellationResponse(String tag, String name, int needed, List<Star> stars, boolean completed) {

    public static ConstellationResponse from(Constellation constellation) {
        return new ConstellationResponse(
                constellation.tag().getLabel(),
                constellation.name(),
                constellation.needed(),
                constellation.stars().stream().map(Star::from).toList(),
                constellation.completed());
    }

    /** 별 하나 */
    public record Star(long id, String mood, String wish, OffsetDateTime createdAt) {

        static Star from(ConstellationStar star) {
            return new Star(
                    star.id(), star.mood(), BubblePolicy.wishOf(star.tag()), SeoulTime.toOffset(star.createdAt()));
        }
    }
}
