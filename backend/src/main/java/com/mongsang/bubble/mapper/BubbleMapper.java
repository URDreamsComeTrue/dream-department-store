package com.mongsang.bubble.mapper;

import com.mongsang.bubble.domain.Bubble;
import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BubbleMapper {

    /** 성공하면 bubble의 id가 채워진다 */
    void insert(Bubble bubble);

    Optional<Bubble> findById(@Param("id") long id);

    /**
     * 진열장에 보이는 방울 (최신순). 진열 중인 방울과, 로그인했으면 내가 데려간 방울.
     *
     * @param memberId 비회원이면 null
     * @param tag null이면 모든 기운
     */
    List<Bubble> findVisible(
            @Param("memberId") Long memberId,
            @Param("tag") DreamTag tag,
            @Param("limit") int limit,
            @Param("offset") long offset);

    /**
     * 진열 중인 남의 방울만 팔림으로 바꾼다. (조건부 UPDATE)
     *
     * @return 바뀐 행 수. 0이면 이미 팔렸거나 취소됐거나 내 방울
     */
    int markSold(@Param("id") long id, @Param("buyerId") long buyerId, @Param("now") LocalDateTime now);

    /**
     * 진열 중인 내 방울만 진열 취소로 바꾼다. (조건부 UPDATE)
     *
     * @return 바뀐 행 수. 0이면 이미 팔렸거나 취소됐거나 남의 방울
     */
    int withdraw(@Param("id") long id, @Param("sellerId") long sellerId);

    /**
     * 탈퇴: 판매자의 방울 id를 작은 순서로 돌려준다. 잠그지 않는 일반 조회다.
     *
     * <p>탈퇴는 이 id들을 하나씩 기본 키로 거둔다. 구매도 기본 키 한 행만 잠그므로 둘이 같은 방식으로 잠가 데드락이 나지 않는다.
     */
    List<Long> findIdsBySeller(@Param("sellerId") long sellerId);

    /** 탈퇴: 남은 방울(데려가진 것)에서 판매자 연결을 끊는다 */
    int detachSeller(@Param("sellerId") long sellerId);

    /** 탈퇴: 내가 데려온 방울에서 구매자 연결을 끊는다 */
    int detachBuyer(@Param("buyerId") long buyerId);
}
