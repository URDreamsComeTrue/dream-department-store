package com.mongsang.member.mapper;

import com.mongsang.member.oauth.SocialProvider;
import java.time.LocalDateTime;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SocialAccountMapper {

    /** 제공자 회원 번호에 이어진 우리 회원 id */
    Optional<Long> findMemberId(
            @Param("provider") SocialProvider provider, @Param("providerUserId") String providerUserId);

    /** 제공자 회원 번호를 회원에 잇는다. 이미 이어져 있으면 UNIQUE에 걸린다 */
    void insert(
            @Param("memberId") long memberId,
            @Param("provider") SocialProvider provider,
            @Param("providerUserId") String providerUserId,
            @Param("now") LocalDateTime now);
}
