package com.mongsang.common.policy;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StarlightPolicyTest {

    @ParameterizedTest(name = "연속 {0}일째 출석 보상은 {1}")
    @CsvSource({"1,10", "2,10", "3,30", "4,10", "6,10", "7,60", "8,10", "10,10", "14,60", "21,60"})
    @DisplayName("출석 보상은 매일 10, 연속 3일째 +20, 연속 7의 배수 일째 +50")
    void attendanceReward(int streak, int reward) {
        assertThat(StarlightPolicy.attendanceReward(streak)).isEqualTo(reward);
    }

    @ParameterizedTest(name = "별빛 {0}개를 잡으면 보상 {1}")
    @CsvSource({"0,0", "1,1", "19,19", "20,20", "35,20"})
    @DisplayName("별빛 잡기 보상은 잡은 수만큼, 한 판 최대 20")
    void starCatcherReward(int caught, int reward) {
        assertThat(StarlightPolicy.starCatcherReward(caught)).isEqualTo(reward);
    }
}
