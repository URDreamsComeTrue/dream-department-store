package com.mongsang.bubble.mapper;

import com.mongsang.bubble.domain.ConstellationStar;
import com.mongsang.dream.domain.DreamTag;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ConstellationStarMapper {

    /** 데려온 꿈 하나에 별 하나(UNIQUE purchase_id) */
    void insert(ConstellationStar star);

    int countByMemberIdAndTag(@Param("memberId") long memberId, @Param("tag") DreamTag tag);

    /** 내 별 전부 (오래된 순) */
    List<ConstellationStar> findByMemberId(@Param("memberId") long memberId);

    /** purchase_id로 별 id를 찾는다 */
    long findIdByPurchaseId(@Param("purchaseId") long purchaseId);
}
