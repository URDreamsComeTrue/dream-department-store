package com.mongsang.bubble.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mongsang.bubble.domain.Bubble;
import com.mongsang.bubble.domain.BubbleStatus;
import com.mongsang.bubble.domain.Purchase;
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
class BubbleMapperTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 21, 9, 0);
    private static final long BUYER = 1L;
    private static final long SELLER = 2L;

    @Autowired
    private BubbleMapper bubbleMapper;

    @Autowired
    private PurchaseMapper purchaseMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, BUYER, SELLER);
    }

    @Test
    @DisplayName("넣은 방울을 읽으면 기운은 한국어 이름에서 enum으로 돌아온다")
    void insertAndFind() {
        Bubble bubble = list("꿈 하나", DreamTag.WEALTH);

        Bubble found = bubbleMapper.findById(bubble.getId()).orElseThrow();
        assertThat(found.getTag()).isEqualTo(DreamTag.WEALTH);
        assertThat(found.getStatus()).isEqualTo(BubbleStatus.ON_SALE);
        assertThat(found.getSellerId()).isEqualTo(SELLER);
        assertThat(jdbcTemplate.queryForObject("SELECT tag FROM bubble WHERE id = ?", String.class, bubble.getId()))
                .isEqualTo("풍요");
    }

    @Test
    @DisplayName("팔림은 진열 중인 남의 방울에만 한 번 적용되고, 진열 취소는 진열 중인 내 방울에만 된다")
    void markSoldAndWithdraw() {
        Bubble bubble = list("꿈 하나", DreamTag.RELATIONSHIP);
        Bubble other = list("꿈 둘", DreamTag.RELATIONSHIP);

        assertThat(bubbleMapper.markSold(bubble.getId(), SELLER, NOW))
                .as("내 방울")
                .isZero();
        assertThat(bubbleMapper.markSold(bubble.getId(), BUYER, NOW)).isEqualTo(1);
        assertThat(bubbleMapper.markSold(bubble.getId(), BUYER, NOW))
                .as("이미 팔림")
                .isZero();
        assertThat(bubbleMapper.withdraw(bubble.getId(), SELLER)).as("팔린 방울").isZero();
        assertThat(bubbleMapper.withdraw(other.getId(), BUYER)).as("남의 방울").isZero();
        assertThat(bubbleMapper.withdraw(other.getId(), SELLER)).isEqualTo(1);
        assertThat(bubbleMapper.markSold(other.getId(), BUYER, NOW))
                .as("취소된 방울")
                .isZero();
    }

    @Test
    @DisplayName("진열장에는 진열 중인 방울과 내가 데려간 방울만 최신순으로 보이고, 기운으로 거를 수 있다")
    void findVisible() {
        Bubble onSale = list("진열 중", DreamTag.RELATIONSHIP);
        Bubble mineTaken = list("내가 데려감", DreamTag.RELATIONSHIP);
        Bubble withdrawn = list("취소됨", DreamTag.RELATIONSHIP);
        Bubble wealth = list("풍요 방울", DreamTag.WEALTH);
        bubbleMapper.markSold(mineTaken.getId(), BUYER, NOW);
        bubbleMapper.withdraw(withdrawn.getId(), SELLER);

        assertThat(bubbleMapper.findVisible(null, null, 10, 0))
                .extracting(Bubble::getId)
                .containsExactly(wealth.getId(), onSale.getId());
        assertThat(bubbleMapper.findVisible(BUYER, DreamTag.RELATIONSHIP, 10, 0))
                .extracting(Bubble::getId)
                .containsExactly(mineTaken.getId(), onSale.getId());
        assertThat(bubbleMapper.findVisible(BUYER, null, 1, 1))
                .extracting(Bubble::getId)
                .containsExactly(mineTaken.getId());
    }

    @Test
    @DisplayName("한 방울에 구매 기록은 하나뿐이다 (UNIQUE bubble_id)")
    void purchaseUnique() {
        Bubble bubble = list("꿈 하나", DreamTag.RELATIONSHIP);
        Purchase first = Purchase.of(bubble.getId(), BUYER, SELLER, 30, "", NOW);
        purchaseMapper.insert(first);

        assertThat(first.getId()).isNotNull();
        assertThatThrownBy(() -> purchaseMapper.insert(Purchase.of(bubble.getId(), BUYER, SELLER, 30, "", NOW)))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("보관 꿈을 지우면 진열 취소된 예전 방울 기록도 같이 지워진다 (ON DELETE CASCADE)")
    void cascadeOnDreamDelete() {
        Bubble bubble = list("꿈 하나", DreamTag.RELATIONSHIP);
        bubbleMapper.withdraw(bubble.getId(), SELLER);

        jdbcTemplate.update("DELETE FROM dream WHERE id = ?", bubble.getDreamId());

        assertThat(bubbleMapper.findById(bubble.getId())).isEmpty();
    }

    private Bubble list(String content, DreamTag tag) {
        long dreamId = TestDreams.insert(jdbcTemplate, SELLER, content, "GOOD", "SEALED");
        Bubble bubble = Bubble.list(dreamId, SELLER, tag, "설렘", "좋은 날 되세요", NOW);
        bubbleMapper.insert(bubble);
        return bubble;
    }
}
