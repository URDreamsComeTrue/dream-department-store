package com.mongsang.bubble.domain;

import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;

/**
 * bubble 테이블 한 행. 진열장에 올라간 꿈 방울이다.
 *
 * <p>상태 변경(팔림, 진열 취소)은 이 객체를 고쳐서 저장하지 않고, Mapper의 조건부 UPDATE로 DB에서 바로 바꾼다. 그래야 동시에 두
 * 사람이 사도 DB가 한 명만 성공시킨다.
 */
public class Bubble {

    private Long id;
    private long dreamId;
    private Long auctionId;
    private Long sellerId;
    private Long buyerId;
    private DreamTag tag;
    private String mood;
    private int price;
    private String messageToBuyer;
    private BubbleStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime soldAt;

    /** MyBatis가 조회 결과를 채울 때 쓴다. */
    protected Bubble() {}

    /** 꿈을 봉인해 진열장에 새로 올린다. 꿈값은 모두 같다 */
    public static Bubble list(
            long dreamId, long sellerId, DreamTag tag, String mood, String messageToBuyer, LocalDateTime now) {
        Bubble bubble = new Bubble();
        bubble.dreamId = dreamId;
        bubble.sellerId = sellerId;
        bubble.tag = tag;
        bubble.mood = mood;
        bubble.price = StarlightPolicy.BUBBLE_PRICE;
        bubble.messageToBuyer = messageToBuyer == null ? "" : messageToBuyer;
        bubble.status = BubbleStatus.ON_SALE;
        bubble.createdAt = now;
        return bubble;
    }

    /** 낙찰된 꿈의 방울. 진열장을 거치지 않고 처음부터 팔린 상태로 만든다 */
    public static Bubble wonAtAuction(AuctionWin win) {
        Bubble bubble = new Bubble();
        bubble.dreamId = win.dreamId();
        bubble.auctionId = win.auctionId();
        bubble.sellerId = win.sellerId();
        bubble.buyerId = win.buyerId();
        bubble.tag = win.tag();
        bubble.mood = win.mood();
        bubble.price = win.price();
        bubble.messageToBuyer = "";
        bubble.status = BubbleStatus.SOLD;
        bubble.createdAt = win.wonAt();
        bubble.soldAt = win.wonAt();
        return bubble;
    }

    public boolean isSoldBy(long memberId) {
        return sellerId != null && sellerId == memberId;
    }

    public boolean isTakenBy(long memberId) {
        return status == BubbleStatus.SOLD && buyerId != null && buyerId == memberId;
    }

    public Long getId() {
        return id;
    }

    public long getDreamId() {
        return dreamId;
    }

    /** 경매에서 낙찰된 방울이면 그 경매 id. 진열장 방울이면 null */
    public Long getAuctionId() {
        return auctionId;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public Long getBuyerId() {
        return buyerId;
    }

    public DreamTag getTag() {
        return tag;
    }

    public String getMood() {
        return mood;
    }

    public int getPrice() {
        return price;
    }

    public String getMessageToBuyer() {
        return messageToBuyer;
    }

    public BubbleStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getSoldAt() {
        return soldAt;
    }

    @Override
    public String toString() {
        return "Bubble[id=" + id + ", dreamId=" + dreamId + ", status=" + status + "]";
    }
}
