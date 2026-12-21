package com.mongsang.bubble.mapper;

import com.mongsang.bubble.domain.Review;
import com.mongsang.bubble.domain.ReviewReaction;
import com.mongsang.bubble.domain.ReviewReactionRow;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ReviewMapper {

    /** 데려온 꿈 하나에 한 번만 들어간다(UNIQUE purchase_id). 성공하면 review의 id가 채워진다 */
    void insert(Review review);

    /** 반응 여러 개를 한 번에 넣는다. reactions가 비어 있으면 부르지 않는다 */
    void insertReactions(@Param("reviewId") long reviewId, @Param("reactions") Collection<ReviewReaction> reactions);

    /** 여러 고마운 마음의 반응. reviewIds가 비어 있으면 부르지 않는다 */
    List<ReviewReactionRow> findReactionsByReviewIds(@Param("reviewIds") Collection<Long> reviewIds);
}
