package com.mongsang.dream.mapper;

import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamStatus;
import com.mongsang.dream.domain.DreamStatusCount;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DreamMapper {

    /**
     * 꿈을 넣는다. 같은 회원이 같은 내용을 이미 보관했으면 UNIQUE 키 때문에 DuplicateKeyException이 난다.
     *
     * <p>성공하면 dream의 id가 채워진다.
     */
    void insert(Dream dream);

    /** 내 꿈 하나. 남의 꿈이면 빈 값이다. (남의 꿈인지 없는 꿈인지 구분하지 않는다) */
    Optional<Dream> findByIdAndMemberId(@Param("id") long id, @Param("memberId") long memberId);

    /** 같은 회원이 같은 내용을 보관한 꿈의 ID */
    Optional<Long> findIdByMemberIdAndContentHash(
            @Param("memberId") long memberId, @Param("contentHash") String contentHash);

    /**
     * 내 꿈 목록을 최신순으로 읽는다.
     *
     * @param status null이면 모든 상태
     */
    List<Dream> findByMemberId(
            @Param("memberId") long memberId,
            @Param("status") DreamStatus status,
            @Param("limit") int limit,
            @Param("offset") long offset);

    /** 상태별 내 꿈 개수. 꿈이 없는 상태는 빠진다 */
    List<DreamStatusCount> countByStatus(@Param("memberId") long memberId);

    /**
     * 보관 중(KEPT)인 내 꿈만 지운다. 그사이 진열되었으면 지워지지 않는다.
     *
     * @return 지운 행 수 (0 또는 1)
     */
    int deleteIfKept(@Param("id") long id, @Param("memberId") long memberId);

    /** 꿈 하나 (주인 상관없이). 데려온 꿈의 이야기를 구매자에게 보여 줄 때 쓴다 */
    Optional<Dream> findById(@Param("id") long id);

    /**
     * 상태를 from에서 to로 바꾼다. 지금 상태가 from일 때만 바뀐다. (조건부 UPDATE)
     *
     * @param memberId null이면 주인을 따지지 않는다
     * @return 바뀐 행 수 (0 또는 1)
     */
    int changeStatus(
            @Param("id") long id,
            @Param("memberId") Long memberId,
            @Param("from") DreamStatus from,
            @Param("to") DreamStatus to,
            @Param("now") LocalDateTime now);

    /** 탈퇴: 데려가지 않은 내 꿈(보관 중, 진열 중)을 지운다. 거둔 방울은 FK CASCADE로 함께 지워진다 */
    int deleteNotGivenByMemberId(@Param("memberId") long memberId);

    /** 탈퇴: 남은 내 꿈(데려가진 것)에서 회원 연결을 끊는다 */
    int detachMember(@Param("memberId") long memberId);
}
