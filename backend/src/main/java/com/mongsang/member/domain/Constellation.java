package com.mongsang.member.domain;

import com.mongsang.bubble.domain.ConstellationStar;
import com.mongsang.dream.domain.DreamTag;
import java.util.List;

/**
 * 기운 하나의 별자리.
 *
 * @param needed 완성에 필요한 별 수
 * @param stars 모은 별 (오래된 순)
 */
public record Constellation(DreamTag tag, String name, int needed, List<ConstellationStar> stars) {

    public boolean completed() {
        return stars.size() >= needed;
    }
}
