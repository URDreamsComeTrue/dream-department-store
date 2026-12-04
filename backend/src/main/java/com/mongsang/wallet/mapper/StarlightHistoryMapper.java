package com.mongsang.wallet.mapper;

import com.mongsang.wallet.domain.StarlightReason;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface StarlightHistoryMapper {

    int insertHistory(
            @Param("memberId") long memberId,
            @Param("amount") int amount,
            @Param("reason") StarlightReason reason,
            @Param("referenceId") Long referenceId);

    int sumAmountByMemberId(@Param("memberId") long memberId);
}
