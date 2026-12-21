package com.mongsang.bubble.dto;

import com.mongsang.bubble.domain.StarRelease;

/** 별로 놓아준 결과. 별자리를 완성했으면 completed */
public record StarReleaseResponse(long starId, String tag, int starCount, int needed, boolean completed) {

    public static StarReleaseResponse from(StarRelease release) {
        return new StarReleaseResponse(
                release.starId(), release.tag().getLabel(), release.starCount(), release.needed(), release.completed());
    }
}
