package com.mongsang.bubble.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.bubble.domain.BubbleStatus;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.bubble.domain.Review;
import com.mongsang.bubble.domain.ReviewReaction;
import com.mongsang.bubble.domain.ReviewReactionRow;
import com.mongsang.bubble.domain.SellerNewsRow;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.support.MapperTest;
import com.mongsang.support.TestDreams;
import com.mongsang.support.TestMembers;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class SellerNewsMapperTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final long BUYER = 1L;
    private static final long SELLER = 2L;

    @Autowired
    private SellerNewsMapper sellerNewsMapper;

    @Autowired
    private ReviewMapper reviewMapper;

    @Autowired
    private PurchaseMapper purchaseMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, BUYER, SELLER);
    }

    @Test
    @DisplayName("고마운 마음과 반응을 넣으면 데려온 꿈 목록의 reviewed가 true가 되고, 반응은 화면 순서로 읽힌다")
    void insertReview() {
        long purchaseId = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "꿈", true, "STAR");
        assertThat(purchaseMapper.findViewsByBuyerId(BUYER)).singleElement().satisfies(view -> {
            assertThat(view.reviewed()).isFalse();
            assertThat(view.sellerId()).isEqualTo(SELLER);
        });

        Review review = Review.of(purchaseId, "고마워요", NOW);
        reviewMapper.insert(review);
        reviewMapper.insertReactions(review.getId(), Set.of(ReviewReaction.CALMED, ReviewReaction.LIKED));

        assertThat(purchaseMapper.findViewsByBuyerId(BUYER))
                .extracting(PurchaseView::reviewed)
                .containsExactly(true);
        assertThat(reviewMapper.findReactionsByReviewIds(List.of(review.getId())))
                .extracting(ReviewReactionRow::reaction)
                .containsExactly(ReviewReaction.LIKED, ReviewReaction.CALMED);
    }

    @Test
    @DisplayName("소식은 진열 중이거나 데려간 내 방울만, 데려간 분의 사연과 고마운 마음을 붙여 읽는다")
    void findByDreamIds() {
        long purchaseId = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "데려간 꿈", false, "STAR");
        long takenDream = dreamOfPurchase(purchaseId);
        long onSaleDream = dreamOfBubble(TestDreams.insertOnSaleBubble(jdbcTemplate, SELLER, "진열 중인 꿈"));
        long withdrawnBubble = TestDreams.insertOnSaleBubble(jdbcTemplate, SELLER, "거둔 꿈");
        jdbcTemplate.update("UPDATE bubble SET status = 'WITHDRAWN' WHERE id = ?", withdrawnBubble);
        long withdrawnDream = dreamOfBubble(withdrawnBubble);
        Review review = Review.of(purchaseId, "고마워요", NOW);
        reviewMapper.insert(review);

        List<SellerNewsRow> rows =
                sellerNewsMapper.findByDreamIds(SELLER, List.of(takenDream, onSaleDream, withdrawnDream));

        assertThat(rows).extracting(SellerNewsRow::dreamId).containsExactlyInAnyOrder(takenDream, onSaleDream);
        SellerNewsRow taken = rows.stream()
                .filter(row -> row.dreamId() == takenDream)
                .findFirst()
                .orElseThrow();
        assertThat(taken.bubbleStatus()).isEqualTo(BubbleStatus.SOLD);
        assertThat(taken.tag()).isEqualTo(DreamTag.RELATIONSHIP);
        assertThat(taken.takenAt()).isNotNull();
        assertThat(taken.price()).isEqualTo(30);
        assertThat(taken.buyerNote()).isEqualTo("면접");
        assertThat(taken.reviewId()).isEqualTo(review.getId());
        assertThat(taken.reviewMessage()).isEqualTo("고마워요");
        SellerNewsRow onSale = rows.stream()
                .filter(row -> row.dreamId() == onSaleDream)
                .findFirst()
                .orElseThrow();
        assertThat(onSale.takenAt()).isNull();
        assertThat(onSale.reviewId()).isNull();

        assertThat(sellerNewsMapper.findByDreamIds(BUYER, List.of(takenDream))).isEmpty();
    }

    @Test
    @DisplayName("읽은 시각 뒤에 데려가졌거나 고마운 마음을 받았을 때만 새 소식이 있다")
    void existsSince() {
        // 같은 SqlSession 안에서 같은 조회를 두 번 하면 MyBatis가 앞 결과를 재사용하므로, 데이터를 넣은 뒤에만 조회한다
        long purchaseId = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "꿈", true, "STAR");
        jdbcTemplate.update("UPDATE purchase SET purchased_at = ? WHERE id = ?", NOW, purchaseId);

        assertThat(sellerNewsMapper.existsSince(SELLER, null)).isTrue();
        assertThat(sellerNewsMapper.existsSince(SELLER, NOW.minusMinutes(1))).isTrue();
        assertThat(sellerNewsMapper.existsSince(SELLER, NOW)).isFalse();
        assertThat(sellerNewsMapper.existsSince(BUYER, null)).isFalse();

        reviewMapper.insert(Review.of(purchaseId, "", NOW.plusHours(2)));
        assertThat(sellerNewsMapper.existsSince(SELLER, NOW.plusHours(1))).isTrue();
        assertThat(sellerNewsMapper.existsSince(SELLER, NOW.plusHours(2))).isFalse();
    }

    @Test
    @DisplayName("꿈병 기운은 데려온 순서(오래된 것부터)로 읽는다")
    void flaskTags() {
        TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "첫 꿈", false, "KEPT");
        long second = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "둘째 꿈", false, "KEPT");
        jdbcTemplate.update(
                "UPDATE bubble SET tag = '풍요' WHERE id = (SELECT bubble_id FROM purchase WHERE id = ?)", second);

        assertThat(purchaseMapper.findTagsByBuyerId(BUYER)).containsExactly(DreamTag.RELATIONSHIP, DreamTag.WEALTH);
        assertThat(purchaseMapper.findTagsByBuyerId(SELLER)).isEmpty();
    }

    private long dreamOfPurchase(long purchaseId) {
        return jdbcTemplate.queryForObject(
                "SELECT b.dream_id FROM purchase p JOIN bubble b ON b.id = p.bubble_id WHERE p.id = ?",
                Long.class,
                purchaseId);
    }

    private long dreamOfBubble(long bubbleId) {
        return jdbcTemplate.queryForObject("SELECT dream_id FROM bubble WHERE id = ?", Long.class, bubbleId);
    }
}
