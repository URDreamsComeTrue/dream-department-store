package com.mongsang.dream.mapper;

import com.mongsang.dream.domain.ClassificationUsage;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ClassificationUsageMapper {

    /**
     * 분류 사용 기록을 넣는다. 같은 날 같은 사람의 같은 slot이면 UNIQUE 키 때문에 DuplicateKeyException이 난다.
     *
     * <p>성공하면 usage의 id가 채워진다.
     */
    void insert(ClassificationUsage usage);

    /** 그날 이 IP에서 비회원이 쓴 횟수. 회원 기록은 세지 않는다. */
    int countGuestsByDateAndClientIp(@Param("usageDate") LocalDate usageDate, @Param("clientIp") String clientIp);

    int countByDateAndSubject(@Param("usageDate") LocalDate usageDate, @Param("subjectKey") String subjectKey);

    int countByDate(@Param("usageDate") LocalDate usageDate);

    int deleteById(@Param("id") long id);
}
