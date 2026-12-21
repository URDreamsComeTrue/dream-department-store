package com.mongsang.wallet.mapper;

import com.mongsang.wallet.domain.Attendance;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AttendanceMapper {

    /** 같은 날 두 번 넣으면 UNIQUE(member_id, attend_date) 때문에 DuplicateKeyException */
    void insert(Attendance attendance);

    Optional<Attendance> findByMemberIdAndDate(@Param("memberId") long memberId, @Param("date") LocalDate date);

    /** from 이상 to 미만 사이에 출석한 날 (오름차순) */
    List<LocalDate> findDatesBetween(
            @Param("memberId") long memberId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
