package com.mongsang.member.dto;

import com.mongsang.member.domain.ConstellationBoard;
import java.util.List;

/** 별자리 탭. 기운 6종과 배경으로 고른 별자리 */
public record ConstellationBoardResponse(List<ConstellationResponse> constellations, String selectedConstellation) {

    public static ConstellationBoardResponse from(ConstellationBoard board) {
        return new ConstellationBoardResponse(
                board.constellations().stream().map(ConstellationResponse::from).toList(),
                board.selectedConstellation());
    }
}
