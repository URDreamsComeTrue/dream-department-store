package com.mongsang.bubble.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.bubble.domain.ConstellationStar;
import com.mongsang.bubble.domain.PurchaseStatus;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.support.MapperTest;
import com.mongsang.support.TestDreams;
import com.mongsang.support.TestMembers;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class PurchaseMapperTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final long BUYER = 1L;
    private static final long SELLER = 2L;

    @Autowired
    private PurchaseMapper purchaseMapper;

    @Autowired
    private ConstellationStarMapper constellationStarMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, BUYER, SELLER);
    }

    @Test
    @DisplayName("데려온 꿈 목록은 방울의 기운과 남긴 말을 붙여 최신순으로, 내 것만 읽는다")
    void findViews() {
        long first = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "첫 꿈", false, "KEPT");
        long second = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "둘째 꿈", true, "KEPT");

        assertThat(purchaseMapper.findViewsByBuyerId(BUYER))
                .extracting(PurchaseView::id)
                .containsExactly(second, first);
        PurchaseView view = purchaseMapper.findViewByIdAndBuyerId(second, BUYER).orElseThrow();
        assertThat(view.tag()).isEqualTo(DreamTag.RELATIONSHIP);
        assertThat(view.messageToBuyer()).isEqualTo("좋은 날 되세요");
        assertThat(view.buyerNote()).isEqualTo("면접");
        assertThat(view.isOpened()).isTrue();
        assertThat(view.reviewed()).isFalse();
        assertThat(purchaseMapper.findViewByIdAndBuyerId(second, SELLER)).isEmpty();
    }

    @Test
    @DisplayName("열기는 처음 한 번만, 효과는 열어 본 KEPT만, 별은 효과 중인 꿈만 바뀐다")
    void stateTransitions() {
        long id = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "꿈", false, "KEPT");

        assertThat(purchaseMapper.applyEffect(id, BUYER, NOW.plusHours(24)))
                .as("안 열어 봄")
                .isZero();
        assertThat(purchaseMapper.markOpened(id, BUYER, NOW)).isEqualTo(1);
        assertThat(purchaseMapper.markOpened(id, BUYER, NOW)).as("다시 열기").isZero();
        assertThat(purchaseMapper.markStar(id, BUYER, NOW)).as("효과 전").isZero();
        assertThat(purchaseMapper.applyEffect(id, SELLER, NOW.plusHours(24)))
                .as("남의 꿈")
                .isZero();
        assertThat(purchaseMapper.applyEffect(id, BUYER, NOW.plusHours(24))).isEqualTo(1);
        assertThat(purchaseMapper.findActiveEffect(BUYER, NOW)).isPresent();
        assertThat(purchaseMapper.findExpiredEffectIds(BUYER, NOW)).isEmpty();
        assertThat(purchaseMapper.findExpiredEffectIds(BUYER, NOW.plusHours(24)))
                .containsExactly(id);
        assertThat(purchaseMapper.markStar(id, BUYER, NOW)).isEqualTo(1);
        assertThat(purchaseMapper.markStar(id, BUYER, NOW)).as("이미 별").isZero();
        assertThat(purchaseMapper
                        .findViewByIdAndBuyerId(id, BUYER)
                        .orElseThrow()
                        .status())
                .isEqualTo(PurchaseStatus.STAR);
    }

    @Test
    @DisplayName("데려온 꿈 하나에 별은 하나뿐이고, 기운별로 센다")
    void stars() {
        long id = TestDreams.insertPurchase(jdbcTemplate, BUYER, SELLER, "꿈", true, "STAR");
        ConstellationStar star = new ConstellationStar(null, BUYER, id, DreamTag.RELATIONSHIP, "설렘", NOW);
        constellationStarMapper.insert(star);

        assertThatThrownBy(() -> constellationStarMapper.insert(star)).isInstanceOf(DuplicateKeyException.class);
        assertThat(constellationStarMapper.countByMemberIdAndTag(BUYER, DreamTag.RELATIONSHIP))
                .isEqualTo(1);
        assertThat(constellationStarMapper.countByMemberIdAndTag(BUYER, DreamTag.WEALTH))
                .isZero();
        assertThat(constellationStarMapper.findByMemberId(BUYER))
                .singleElement()
                .extracting(ConstellationStar::tag)
                .isEqualTo(DreamTag.RELATIONSHIP);
        assertThat(constellationStarMapper.findIdByPurchaseId(id)).isPositive();
    }
}
