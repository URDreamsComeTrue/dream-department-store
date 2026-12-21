package com.mongsang.dream.mapper;

import com.mongsang.dream.domain.NightmareNote;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface NightmareNoteMapper {

    /** 여러 장을 한 번에 넣는다 */
    void insertAll(@Param("notes") List<NightmareNote> notes);

    /** 내 쪽지 (최신순) */
    List<NightmareNote> findByMemberId(@Param("memberId") long memberId);

    /** 방금 넣은 쪽지들 (최신순 limit개). insertAll 뒤에 응답을 만들 때 쓴다 */
    List<NightmareNote> findLatest(@Param("memberId") long memberId, @Param("limit") int limit);

    int countByMemberId(@Param("memberId") long memberId);

    /** 내 쪽지만 지운다. @return 지운 행 수 (남의 쪽지이거나 없으면 0) */
    int delete(@Param("id") long id, @Param("memberId") long memberId);
}
