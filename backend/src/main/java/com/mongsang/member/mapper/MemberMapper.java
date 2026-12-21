package com.mongsang.member.mapper;

import com.mongsang.member.domain.Member;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMapper {

    /** 가입. 아이디, 이메일이 겹치면 UNIQUE에 걸린다. 성공하면 member의 id가 채워진다 */
    void insert(Member member);

    Optional<Member> findById(@Param("id") long id);

    /** 이메일(소문자)로 찾는다 */
    Optional<Member> findByEmail(@Param("email") String email);

    /** 로그인: 아이디나 이메일(둘 다 소문자)로 찾는다 */
    Optional<Member> findByLoginIdOrEmail(@Param("key") String key);

    /** 비밀번호 재설정. 아이디/비밀번호 회원만 바뀐다 */
    int updatePasswordHash(@Param("id") long id, @Param("passwordHash") String passwordHash);

    int updateNickname(@Param("id") long id, @Param("nickname") String nickname);

    /** 탈퇴: 회원을 지운다. 지갑, 내역, 출석, 프로필, 별, 쪽지 같은 내 것만인 행은 FK CASCADE로 함께 지워진다 */
    int delete(@Param("id") long id);
}
