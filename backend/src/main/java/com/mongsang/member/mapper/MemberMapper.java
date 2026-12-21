package com.mongsang.member.mapper;

import com.mongsang.member.domain.Member;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMapper {

    Optional<Member> findById(@Param("id") long id);

    int updateNickname(@Param("id") long id, @Param("nickname") String nickname);
}
