package com.mongsang.auction.domain;

import com.mongsang.common.policy.AuctionPolicy;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;

/**
 * auction 테이블 한 행. 특별관에 올라간 길몽 하나다.
 *
 * <p>입찰, 취소, 마감은 이 객체를 고쳐서 저장하지 않고 Mapper의 조건부 UPDATE로 DB에서 바로 바꾼다.
 */
public class Auction {

    private Long id;
    private long dreamId;
    private Long sellerId;
    private DreamTag tag;
    private String mood;
    private int score;
    private int startPrice;
    private Integer highestBid;
    private Long highestBidderId;
    private int bidCount;
    private AuctionStatus status;
    private LocalDateTime endsAt;
    private LocalDateTime createdAt;

    /** MyBatis가 조회 결과를 채울 때 쓴다. */
    protected Auction() {}

    /** 길몽을 경매에 새로 올린다. 시작가는 별 등급으로, 마감 시각은 지금부터 정해진 시간 뒤로 정한다 */
    public static Auction open(long sellerId, Dream dream, LocalDateTime now) {
        if (dream.getScore() == null) {
            throw new IllegalArgumentException("dream has no score: dreamId=" + dream.getId());
        }
        Auction auction = new Auction();
        auction.dreamId = dream.getId();
        auction.sellerId = sellerId;
        auction.tag = dream.getTag();
        auction.mood = dream.getMood();
        auction.score = dream.getScore();
        auction.startPrice = AuctionPolicy.startPriceOf(auction.score);
        auction.status = AuctionStatus.OPEN;
        auction.createdAt = now;
        auction.endsAt = now.plus(AuctionPolicy.DURATION);
        return auction;
    }

    /** 화면에 보이는 현재가. 입찰이 없으면 시작가 */
    public int currentPrice() {
        return highestBid == null ? startPrice : highestBid;
    }

    /** 다음 입찰이 넘어야 하는 최소 총 입찰가. 첫 입찰은 시작가부터 할 수 있다 */
    public int minimumNextBid() {
        return highestBid == null ? startPrice : highestBid + AuctionPolicy.MIN_BID_RAISE;
    }

    /** 마감 시각이 되면 상태가 아직 OPEN이어도 입찰과 취소를 받지 않는다 */
    public boolean isOpenAt(LocalDateTime now) {
        return status == AuctionStatus.OPEN && now.isBefore(endsAt);
    }

    public boolean isSoldBy(long memberId) {
        return sellerId != null && sellerId == memberId;
    }

    /** 지금 최고 입찰자인지. 낙찰된 경매면 낙찰자인지 */
    public boolean isLedBy(long memberId) {
        return highestBidderId != null && highestBidderId == memberId;
    }

    public Long getId() {
        return id;
    }

    public long getDreamId() {
        return dreamId;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public DreamTag getTag() {
        return tag;
    }

    public String getMood() {
        return mood;
    }

    public int getScore() {
        return score;
    }

    public int getStartPrice() {
        return startPrice;
    }

    public Integer getHighestBid() {
        return highestBid;
    }

    public Long getHighestBidderId() {
        return highestBidderId;
    }

    public int getBidCount() {
        return bidCount;
    }

    public AuctionStatus getStatus() {
        return status;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "Auction[id=" + id + ", dreamId=" + dreamId + ", status=" + status + "]";
    }
}
