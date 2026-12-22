package com.mongsang.auction.mapper;

import com.mongsang.auction.domain.Bid;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BidMapper {

    void insert(Bid bid);
}
