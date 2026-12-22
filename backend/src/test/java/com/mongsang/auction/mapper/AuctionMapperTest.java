package com.mongsang.auction.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.AuctionStatus;
import com.mongsang.dream.domain.DreamTag;
import com.mongsang.dream.mapper.DreamMapper;
import com.mongsang.support.MapperTest;
import com.mongsang.support.TestDreams;
import com.mongsang.support.TestMembers;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@MapperTest
class AuctionMapperTest {

    private static final long SELLER = 1L;
    private static final long OTHER = 2L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 22, 12, 0);

    @Autowired
    private AuctionMapper auctionMapper;

    @Autowired
    private DreamMapper dreamMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        TestMembers.insert(jdbcTemplate, SELLER, OTHER);
    }

    @Test
    @DisplayName("넣은 경매를 그대로 읽고, 입찰 전에는 최고 입찰가와 입찰자가 비어 있다")
    void insertAndFind() {
        Auction saved = open("첫 꿈", NOW);

        Auction found = auctionMapper.findById(saved.getId()).orElseThrow();

        assertThat(found.getTag()).isEqualTo(DreamTag.RELATIONSHIP);
        assertThat(found.getScore()).isEqualTo(85);
        assertThat(found.getStartPrice()).isEqualTo(80);
        assertThat(found.getHighestBid()).isNull();
        assertThat(found.getHighestBidderId()).isNull();
        assertThat(found.getStatus()).isEqualTo(AuctionStatus.OPEN);
        assertThat(found.getEndsAt()).isEqualTo(NOW.plusHours(48));
    }

    @Test
    @DisplayName("진행 중 목록은 마감이 가까운 순이고, 마감 시각이 된 경매는 빠진다")
    void findOpen() {
        Auction later = open("늦은 꿈", NOW);
        Auction sooner = open("이른 꿈", NOW.minusHours(10));
        open("마감된 꿈", NOW.minusHours(48));

        assertThat(auctionMapper.findOpen(NOW, 10))
                .extracting(Auction::getId)
                .containsExactly(sooner.getId(), later.getId());
    }

    @Test
    @DisplayName("마감된 목록에는 낙찰과 유찰만 늦게 끝난 순으로 나온다")
    void findEnded() {
        Auction unsold = open("유찰 꿈", NOW.minusHours(60));
        Auction sold = open("낙찰 꿈", NOW.minusHours(50));
        Auction canceled = open("내린 꿈", NOW.minusHours(49));
        setStatus(unsold, "UNSOLD");
        setStatus(sold, "SOLD");
        setStatus(canceled, "CANCELED");

        assertThat(auctionMapper.findEnded(5)).extracting(Auction::getId).containsExactly(sold.getId(), unsold.getId());
    }

    @Test
    @DisplayName("입찰이 없고 마감 전인 내 경매만 내려간다")
    void cancel() {
        Auction mine = open("내릴 꿈", NOW);
        Auction hasBid = open("입찰된 꿈", NOW);
        jdbcTemplate.update(
                "UPDATE auction SET bid_count = 1, highest_bid = 80, highest_bidder_id = ? WHERE id = ?",
                OTHER,
                hasBid.getId());
        Auction ended = open("마감된 꿈", NOW.minusHours(48));

        assertThat(auctionMapper.cancel(mine.getId(), OTHER, NOW)).isZero();
        assertThat(auctionMapper.cancel(hasBid.getId(), SELLER, NOW)).isZero();
        assertThat(auctionMapper.cancel(ended.getId(), SELLER, NOW)).isZero();
        assertThat(auctionMapper.cancel(mine.getId(), SELLER, NOW)).isEqualTo(1);
        assertThat(auctionMapper.cancel(mine.getId(), SELLER, NOW)).isZero();
    }

    @Test
    @DisplayName("꿈 id로 진행 중인 경매만 찾는다")
    void findOpenByDreamIds() {
        Auction open = open("진행 꿈", NOW);
        Auction canceled = open("내린 꿈", NOW);
        setStatus(canceled, "CANCELED");

        assertThat(auctionMapper.findOpenByDreamIds(List.of(open.getDreamId(), canceled.getDreamId())))
                .extracting(Auction::getId)
                .containsExactly(open.getId());
    }

    private Auction open(String content, LocalDateTime openedAt) {
        long dreamId = TestDreams.insertKept(jdbcTemplate, SELLER, content);
        Auction auction = Auction.open(SELLER, dreamMapper.findById(dreamId).orElseThrow(), openedAt);
        auctionMapper.insert(auction);
        return auction;
    }

    private void setStatus(Auction auction, String status) {
        jdbcTemplate.update("UPDATE auction SET status = ? WHERE id = ?", status, auction.getId());
    }
}
