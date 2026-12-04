package com.mongsang.bubble.mapper;

import com.mongsang.bubble.domain.Bubble;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BubbleMapper {

    Optional<Bubble> findById(@Param("id") long id);

    /**
     * 판매 중일 때만 판매 완료로 바꾼다. 바뀐 행 수를 돌려준다.
     *
     * <p>두 사람이 동시에 사도 MySQL은 같은 행의 UPDATE를 하나씩 처리한다. 먼저 처리된 쪽이 status를 SOLD로 바꾸면, 나중
     * 쪽은 WHERE status = 'ON_SALE' 조건에 걸리지 않아 0행이 바뀐다. 그래서 "한 방울은 한 사람만" 규칙이 지켜진다.
     */
    int markSoldIfOnSale(@Param("id") long id, @Param("buyerId") long buyerId);
}
