package com.mongsang.wallet.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.wallet.domain.StarlightHistory;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.mapper.StarlightHistoryMapper;
import com.mongsang.wallet.mapper.WalletMapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 별빛 지갑. 잔액을 바꾸는 코드는 모두 이 클래스를 거친다.
 *
 * <p>규칙
 *
 * <ul>
 *   <li>잔액을 바꿀 때는 같은 트랜잭션에서 별빛 내역(starlight_history)을 한 줄 남긴다.
 *   <li>차감은 조건부 UPDATE(balance >= 금액)로 해서, 동시에 여러 번 써도 잔액이 음수가 되지 않는다.
 *   <li>두 지갑을 같이 바꾸는 작업(구매, 고마운 마음)은 먼저 {@link #lockInOrder}로 member_id 작은 순서로 잠근다. 그래야 서로
 *       반대 순서로 잠그다 생기는 데드락이 없다.
 * </ul>
 *
 * <p>earn, spend는 부르는 쪽(구매, 출석 등)의 트랜잭션에 함께 묶인다. 부르는 쪽이 실패하면 별빛도 같이 되돌아간다.
 */
@Service
public class WalletService {

    private final WalletMapper walletMapper;
    private final StarlightHistoryMapper starlightHistoryMapper;
    private final Clock clock;

    public WalletService(WalletMapper walletMapper, StarlightHistoryMapper starlightHistoryMapper, Clock clock) {
        this.walletMapper = walletMapper;
        this.starlightHistoryMapper = starlightHistoryMapper;
        this.clock = clock;
    }

    /** 새 회원의 지갑을 잔액 0으로 만든다. 가입 트랜잭션 안에서 부른다. */
    @Transactional
    public void open(long memberId) {
        walletMapper.insert(memberId, LocalDateTime.now(clock));
    }

    /** 현재 잔액. 지갑이 없으면(없는 회원) 로그인이 필요하다고 본다. */
    public int getBalance(long memberId) {
        return walletMapper.findBalance(memberId).orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_REQUIRED));
    }

    /**
     * 별빛을 준다.
     *
     * @return 바뀐 뒤 잔액
     * @throws IllegalStateException 지갑이 없으면 (코드 실수)
     */
    @Transactional
    public int earn(long memberId, int amount, StarlightReason reason, String description, Long referenceId) {
        requirePositive(amount);
        LocalDateTime now = LocalDateTime.now(clock);
        if (walletMapper.increase(memberId, amount, now) == 0) {
            throw new IllegalStateException("wallet not found: memberId=" + memberId);
        }
        record(memberId, amount, reason, description, referenceId, now);
        return currentBalance(memberId);
    }

    /**
     * 별빛을 쓴다. 잔액이 모자라면 422(B002).
     *
     * @return 바뀐 뒤 잔액
     */
    @Transactional
    public int spend(long memberId, int amount, StarlightReason reason, String description, Long referenceId) {
        requirePositive(amount);
        LocalDateTime now = LocalDateTime.now(clock);
        if (walletMapper.decreaseIfEnough(memberId, amount, now) == 0) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_STARLIGHT);
        }
        record(memberId, -amount, reason, description, referenceId, now);
        return currentBalance(memberId);
    }

    /**
     * 여러 지갑을 member_id 작은 순서로 잠근다. 트랜잭션이 끝날 때까지 다른 트랜잭션은 이 지갑들을 바꾸지 못하고 기다린다.
     *
     * @throws IllegalStateException 없는 지갑이 섞여 있으면 (코드 실수)
     */
    @Transactional
    public void lockInOrder(long... memberIds) {
        List<Long> ids = Arrays.stream(memberIds).distinct().sorted().boxed().toList();
        if (ids.isEmpty()) {
            return;
        }
        List<Long> locked = walletMapper.lockInOrder(ids);
        if (locked.size() != ids.size()) {
            throw new IllegalStateException("wallet not found: requested=" + ids + ", locked=" + locked);
        }
    }

    /**
     * 내 지갑 한 줄만 잠근다. "오늘 몇 판 했는지 세고 한 판 넣기"처럼 세어 본 뒤 넣는 작업을 회원별로 한 줄로 세울 때 쓴다.
     *
     * <p>지갑이 없으면(없는 회원) 로그인이 필요하다고 본다.
     */
    @Transactional
    public void lockMine(long memberId) {
        if (walletMapper.lockInOrder(List.of(memberId)).isEmpty()) {
            throw new BusinessException(ErrorCode.LOGIN_REQUIRED);
        }
    }

    /** 최근 별빛 내역 (최신순) */
    public List<StarlightHistory> findRecentHistory(long memberId, int size) {
        return starlightHistoryMapper.findRecent(memberId, size);
    }

    private void record(
            long memberId,
            int amount,
            StarlightReason reason,
            String description,
            Long referenceId,
            LocalDateTime now) {
        starlightHistoryMapper.insert(
                new StarlightHistory(null, memberId, amount, reason, description, referenceId, now));
    }

    /** 방금 바꾼 행은 이 트랜잭션이 잠그고 있으므로, 다시 읽으면 다른 요청이 끼어들지 않은 내 결과가 나온다. */
    private int currentBalance(long memberId) {
        return walletMapper
                .findBalance(memberId)
                .orElseThrow(() -> new IllegalStateException("wallet not found: memberId=" + memberId));
    }

    private static void requirePositive(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive: " + amount);
        }
    }
}
