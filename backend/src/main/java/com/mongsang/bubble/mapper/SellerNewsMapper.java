package com.mongsang.bubble.mapper;

import com.mongsang.bubble.domain.SellerNewsRow;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 판매자 소식: 내가 맡긴 방울이 어떻게 되었는지 (데려간 분의 사연, 고마운 마음) */
@Mapper
public interface SellerNewsMapper {

    /** 꿈들의 지금 방울(진열 중이거나 데려간 것, 취소한 방울은 빼고)과 소식. dreamIds가 비어 있으면 부르지 않는다 */
    List<SellerNewsRow> findByDreamIds(@Param("sellerId") long sellerId, @Param("dreamIds") Collection<Long> dreamIds);

    /** since 뒤에 내 방울이 데려가졌거나 고마운 마음을 받았으면 true. since가 null이면 소식이 하나라도 있으면 true */
    boolean existsSince(@Param("sellerId") long sellerId, @Param("since") LocalDateTime since);
}
