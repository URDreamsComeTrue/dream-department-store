package com.mongsang.auction.mapper;

import com.mongsang.auction.domain.Auction;
import com.mongsang.auction.domain.AuctionStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AuctionMapper {

    /** 성공하면 auction의 id가 채워진다 */
    void insert(Auction auction);

    Optional<Auction> findById(@Param("id") long id);

    /** 경매 행을 트랜잭션이 끝날 때까지 잠그고 읽는다. 입찰과 마감이 쓴다 */
    Optional<Auction> findByIdForUpdate(@Param("id") long id);

    /** 아직 마감 시각이 되지 않은 진행 중 경매 (마감이 가까운 순) */
    List<Auction> findOpen(@Param("now") LocalDateTime now, @Param("limit") int limit);

    /** 낙찰 또는 유찰로 끝난 경매 (늦게 마감된 순). 판매자가 내린 경매는 빠진다 */
    List<Auction> findEnded(@Param("limit") int limit);

    /** 꿈들의 진행 중 경매. 한 꿈에 많아야 하나다 */
    List<Auction> findOpenByDreamIds(@Param("dreamIds") List<Long> dreamIds);

    /**
     * 입찰이 없고 마감 전인 내 경매만 내린다. (조건부 UPDATE)
     *
     * @return 바뀐 행 수. 0이면 입찰이 들어왔거나 끝났거나 남의 경매
     */
    int cancel(@Param("id") long id, @Param("sellerId") long sellerId, @Param("now") LocalDateTime now);

    /** 최고 입찰가와 입찰자를 바꾸고 입찰 수를 1 늘린다. findByIdForUpdate로 잠근 뒤에만 부른다 */
    int updateHighestBid(@Param("id") long id, @Param("bidderId") long bidderId, @Param("amount") int amount);

    /** 마감 시각이 지났는데 아직 OPEN인 경매 id (먼저 마감된 순) */
    List<Long> findDueIds(@Param("now") LocalDateTime now, @Param("limit") int limit);

    /** 진행 중 경매를 낙찰(SOLD) 또는 유찰(UNSOLD)로 끝낸다. findByIdForUpdate로 잠근 뒤에만 부른다 */
    int close(@Param("id") long id, @Param("status") AuctionStatus status);

    /** 탈퇴: 내가 올린 진행 중 경매 id를 작은 순서로 돌려준다. 잠그지 않는 일반 조회다 */
    List<Long> findOpenIdsBySeller(@Param("sellerId") long sellerId);

    /** 탈퇴: 마감 시각과 상관없이 입찰이 없는 진행 중 경매를 내린다. @return 0이면 입찰이 있거나 이미 끝남 */
    int cancelWithoutBid(@Param("id") long id);

    /** 내가 최고 입찰자인 진행 중 경매가 있으면 true */
    boolean existsOpenLedBy(@Param("memberId") long memberId);

    /** 탈퇴: 끝난 경매에서 판매자 연결을 끊는다 */
    int detachSeller(@Param("sellerId") long sellerId);

    /** 탈퇴: 끝난 경매에서 낙찰자 연결을 끊는다 */
    int detachBidder(@Param("bidderId") long bidderId);
}
