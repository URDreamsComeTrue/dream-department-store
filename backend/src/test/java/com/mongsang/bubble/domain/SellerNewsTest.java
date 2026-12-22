package com.mongsang.bubble.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SellerNewsTest {

    private static final LocalDateTime LISTED = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final LocalDateTime TAKEN = LISTED.plusHours(1);
    private static final LocalDateTime THANKED = LISTED.plusHours(3);

    @Test
    @DisplayName("아직 아무도 데려가지 않은 방울은 NEW가 아니다")
    void notTaken() {
        assertThat(news(Optional.empty()).isNewSince(null)).isFalse();
    }

    @Test
    @DisplayName("데려간 시각이나 고마운 마음을 받은 시각 중 늦은 쪽이 읽은 시각보다 뒤면 NEW다")
    void newSince() {
        SellerNews takenOnly = news(Optional.of(new SellerNews.Taken(TAKEN, 30, "", Optional.empty())));
        SellerNews thanked = news(Optional.of(new SellerNews.Taken(
                TAKEN, 30, "", Optional.of(new SellerNews.Thanks(List.of(ReviewReaction.LIKED), "", THANKED)))));

        assertThat(takenOnly.isNewSince(null)).isTrue();
        assertThat(takenOnly.isNewSince(TAKEN.minusMinutes(1))).isTrue();
        assertThat(takenOnly.isNewSince(TAKEN)).isFalse();
        assertThat(thanked.isNewSince(TAKEN.plusHours(1))).isTrue();
        assertThat(thanked.isNewSince(THANKED)).isFalse();
    }

    private static SellerNews news(Optional<SellerNews.Taken> taken) {
        return new SellerNews(10L, 5L, BubbleStatus.SOLD, DreamTag.SUCCESS, "", LISTED, false, taken);
    }
}
