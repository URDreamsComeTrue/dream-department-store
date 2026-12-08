package com.mongsang.bubble.mapper;

import com.mongsang.bubble.domain.Purchase;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PurchaseMapper {

    int insert(Purchase purchase);
}
