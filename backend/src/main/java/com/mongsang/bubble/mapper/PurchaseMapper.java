package com.mongsang.bubble.mapper;

import com.mongsang.bubble.domain.Purchase;
import com.mongsang.bubble.domain.PurchaseView;
import com.mongsang.dream.domain.DreamTag;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PurchaseMapper {

    /** 방울 하나에 한 번만 들어간다(UNIQUE bubble_id). 성공하면 purchase의 id가 채워진다 */
    void insert(Purchase purchase);

    /** 내가 데려온 꿈들 (최신순) */
    List<PurchaseView> findViewsByBuyerId(@Param("buyerId") long buyerId);

    /** 내가 데려온 꿈 하나. 남의 것이면 빈 값 */
    Optional<PurchaseView> findViewByIdAndBuyerId(@Param("id") long id, @Param("buyerId") long buyerId);

    /** 24시간이 끝났는데 아직 별이 되지 않은 내 꿈들의 id (적용이 풀려 있던 꿈도 포함) */
    List<Long> findExpiredEffectIds(@Param("buyerId") long buyerId, @Param("now") LocalDateTime now);

    /** 지금 효과가 적용 중인 내 꿈 (있으면 하나) */
    Optional<PurchaseView> findActiveEffect(@Param("buyerId") long buyerId, @Param("now") LocalDateTime now);

    /** 처음 열 때만 연 시각을 남긴다. @return 바뀐 행 수 (이미 열었으면 0) */
    int markOpened(@Param("id") long id, @Param("buyerId") long buyerId, @Param("now") LocalDateTime now);

    /** 효과 중인 꿈의 적용을 푼다. 24시간이 끝나는 시각은 그대로 둔다. @return 바뀐 행 수 */
    int clearEffect(@Param("id") long id, @Param("buyerId") long buyerId);

    /** 열어 본 KEPT 꿈만 효과 중으로 바꾼다. @return 바뀐 행 수 */
    int applyEffect(
            @Param("id") long id, @Param("buyerId") long buyerId, @Param("effectUntil") LocalDateTime effectUntil);

    /** 효과 중인 꿈만 별로 바꾼다. 동시에 두 번 와도 한 번만 1행이다. @return 바뀐 행 수 */
    int markStar(@Param("id") long id, @Param("buyerId") long buyerId, @Param("now") LocalDateTime now);

    /** 24시간이 끝난 꿈만 별로 바꾼다. 적용이 풀려 있어도 된다. @return 바뀐 행 수 (이미 별이면 0) */
    int markExpiredStar(@Param("id") long id, @Param("buyerId") long buyerId, @Param("now") LocalDateTime now);

    /** 내가 데려온 꿈들의 기운 (오래된 순). 꿈병에 쌓이는 방울이다 */
    List<DreamTag> findTagsByBuyerId(@Param("buyerId") long buyerId);

    /** 탈퇴: 판매자 연결을 끊는다. 구매자는 계속 꿈을 읽을 수 있다 */
    int detachSeller(@Param("sellerId") long sellerId);

    /** 탈퇴: 구매자 연결을 끊는다. 판매자가 받은 사연과 고마운 마음은 남는다 */
    int detachBuyer(@Param("buyerId") long buyerId);
}
