package com.mongsang.member.mapper;

import com.mongsang.member.domain.MemberProfile;
import java.time.LocalDateTime;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberProfileMapper {

    Optional<MemberProfile> findByMemberId(@Param("memberId") long memberId);

    /** 행이 없으면 넣고, 있으면 꾸미기 값만 바꾼다. (판매자 소식 읽은 시각은 그대로) */
    void upsert(@Param("profile") MemberProfile profile, @Param("now") LocalDateTime now);

    /** 판매자 소식 읽은 시각을 남긴다. 행이 없으면 기본 꾸미기 값으로 만든다 */
    void upsertSellerNewsSeenAt(@Param("defaults") MemberProfile defaults, @Param("now") LocalDateTime now);
}
