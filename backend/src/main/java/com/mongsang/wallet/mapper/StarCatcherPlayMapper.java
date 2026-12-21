package com.mongsang.wallet.mapper;

import com.mongsang.wallet.domain.StarCatcherPlay;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface StarCatcherPlayMapper {

    void insert(StarCatcherPlay play);

    int countByMemberIdAndDate(@Param("memberId") long memberId, @Param("date") LocalDate date);
}
