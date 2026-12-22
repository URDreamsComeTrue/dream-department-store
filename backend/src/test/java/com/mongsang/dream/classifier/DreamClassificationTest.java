package com.mongsang.dream.classifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.domain.Fortune;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DreamClassificationTest {

    @Test
    @DisplayName("흉몽이면 태그와 분위기를 버린다")
    void badHasNoTagAndMood() {
        // when
        DreamClassification result = new DreamClassification(Fortune.BAD, DreamTag.HEALTH, "불안", "풀이", "m", null);

        // then
        assertThat(result.tag()).isNull();
        assertThat(result.mood()).isNull();
    }

    @Test
    @DisplayName("길몽인데 태그가 없으면 만들 수 없다")
    void goodNeedsTag() {
        assertThatThrownBy(() -> new DreamClassification(Fortune.GOOD, null, "설렘", "풀이", "m", 85))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("길몽인데 점수가 없거나 0~100 밖이면 만들 수 없다")
    void goodNeedsScoreInRange() {
        for (Integer score : new Integer[] {null, -1, 101}) {
            assertThatThrownBy(() -> new DreamClassification(Fortune.GOOD, DreamTag.HEALTH, "맑음", "풀이", "m", score))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    @DisplayName("길몽이 아니면 점수를 버린다")
    void onlyGoodHasScore() {
        assertThat(new DreamClassification(Fortune.CALM, DreamTag.HEALTH, "맑음", "풀이", "m", 80).score())
                .isNull();
    }

    @Test
    @DisplayName("풀이가 비어 있으면 만들 수 없다")
    void readingRequired() {
        assertThatThrownBy(() -> new DreamClassification(Fortune.CALM, DreamTag.HEALTH, "맑음", " ", "m", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("태그는 한국어 이름으로 찾고, 6종 밖이면 빈 값이다")
    void tagFromLabel() {
        assertThat(DreamTag.fromLabel(" 합격 응원 ")).contains(DreamTag.SUCCESS);
        assertThat(DreamTag.fromLabel("행운")).isEmpty();
        assertThat(DreamTag.fromLabel(null)).isEmpty();
    }
}
