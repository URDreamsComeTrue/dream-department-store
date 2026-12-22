package com.mongsang.common.policy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AuctionPolicyTest {

    @ParameterizedTest(name = "{0}점 -> {1}성, 시작가 {2}")
    @CsvSource({
        "0, 1, 20",
        "59, 1, 20",
        "60, 2, 40",
        "69, 2, 40",
        "70, 3, 60",
        "79, 3, 60",
        "80, 4, 80",
        "89, 4, 80",
        "90, 5, 100",
        "100, 5, 100"
    })
    @DisplayName("점수 경계마다 별 등급과 시작가가 맞다")
    void gradeAndStartPrice(int score, int grade, int startPrice) {
        assertThat(AuctionPolicy.gradeOf(score)).isEqualTo(grade);
        assertThat(AuctionPolicy.startPriceOf(score)).isEqualTo(startPrice);
    }
}
