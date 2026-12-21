package com.mongsang.bubble.mapper;

import com.mongsang.bubble.domain.Purchase;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PurchaseMapper {

    /** 방울 하나에 한 번만 들어간다(UNIQUE bubble_id). 성공하면 purchase의 id가 채워진다 */
    void insert(Purchase purchase);
}
