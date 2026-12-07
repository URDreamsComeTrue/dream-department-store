package com.mongsang.wallet.mapper;

import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AttendanceMapper {

    /**
     * 출석 기록을 남긴다. (member_id, attend_date)에 UNIQUE 키가 있어서 같은 날 두 번째 INSERT는
     * DuplicateKeyException이 난다.
     */
    int insertAttendance(@Param("memberId") long memberId, @Param("attendDate") LocalDate attendDate);

    int countByMemberId(@Param("memberId") long memberId);
}
