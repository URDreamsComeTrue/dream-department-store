package com.mongsang.wallet.mapper;

import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WalletMapper {

    int insertWallet(@Param("memberId") long memberId);

    Optional<Integer> findBalance(@Param("memberId") long memberId);

    /** 잔액을 늘린다. 바뀐 행 수를 돌려준다. (0이면 지갑 없음) */
    int increaseBalance(@Param("memberId") long memberId, @Param("amount") int amount);

    /**
     * 잔액이 충분할 때만 줄인다. 바뀐 행 수를 돌려준다. (0이면 지갑이 없거나 잔액 부족)
     *
     * <p>"잔액 조회 -> 자바에서 비교 -> 차감" 순서로 하면 두 요청이 동시에 같은 잔액을 보고 둘 다 통과할 수 있다. 조건을 UPDATE의
     * WHERE에 넣으면 DB가 행 잠금으로 한 번에 하나씩 처리하므로 잔액이 음수가 되지 않는다.
     */
    int decreaseBalanceIfEnough(@Param("memberId") long memberId, @Param("amount") int amount);
}
