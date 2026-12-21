package com.mongsang.wallet.mapper;

import com.mongsang.wallet.domain.StarlightHistory;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface StarlightHistoryMapper {

    void insert(StarlightHistory history);

    /** 최근 내역을 최신순으로 limit개 */
    List<StarlightHistory> findRecent(@Param("memberId") long memberId, @Param("limit") int limit);
}
