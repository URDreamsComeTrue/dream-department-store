package com.mongsang.wallet.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WalletMapper {

    /** 잔액 0인 지갑을 만든다. 이미 있으면 DuplicateKeyException */
    void insert(@Param("memberId") long memberId, @Param("now") LocalDateTime now);

    Optional<Integer> findBalance(@Param("memberId") long memberId);

    /**
     * 여러 지갑 행을 member_id 작은 순서로 잠근다. (SELECT ... FOR UPDATE)
     *
     * <p>두 지갑을 같이 바꾸는 트랜잭션이 항상 같은 순서로 잠그게 해서 데드락을 막는다.
     *
     * @return 잠근 지갑의 member_id 목록 (없는 지갑은 빠진다)
     */
    List<Long> lockInOrder(@Param("memberIds") List<Long> memberIds);

    /** 잔액을 늘린다. @return 바뀐 행 수 (지갑이 없으면 0) */
    int increase(@Param("memberId") long memberId, @Param("amount") int amount, @Param("now") LocalDateTime now);

    /**
     * 잔액이 충분할 때만 줄인다. (조건부 UPDATE)
     *
     * @return 바뀐 행 수. 0이면 잔액이 모자라거나 지갑이 없다
     */
    int decreaseIfEnough(
            @Param("memberId") long memberId, @Param("amount") int amount, @Param("now") LocalDateTime now);
}
