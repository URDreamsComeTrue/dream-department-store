package com.mongsang.wallet.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.wallet.domain.StarlightReason;
import com.mongsang.wallet.mapper.StarlightHistoryMapper;
import com.mongsang.wallet.mapper.WalletMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 별빛 잔액을 바꾸는 유일한 통로. 다른 도메인은 WalletMapper를 직접 쓰지 않고 이 Service를 호출한다. */
@Service
public class WalletService {

    private final WalletMapper walletMapper;
    private final StarlightHistoryMapper starlightHistoryMapper;

    public WalletService(WalletMapper walletMapper, StarlightHistoryMapper starlightHistoryMapper) {
        this.walletMapper = walletMapper;
        this.starlightHistoryMapper = starlightHistoryMapper;
    }

    @Transactional(readOnly = true)
    public int getBalance(long memberId) {
        return walletMapper.findBalance(memberId).orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND));
    }

    /** 별빛을 지급하고 내역을 남긴다. 지급 후 잔액을 돌려준다. */
    @Transactional
    public int earn(long memberId, int amount, StarlightReason reason, Long referenceId) {
        requirePositive(amount);
        if (walletMapper.increaseBalance(memberId, amount) == 0) {
            throw new BusinessException(ErrorCode.WALLET_NOT_FOUND);
        }
        starlightHistoryMapper.insertHistory(memberId, amount, reason, referenceId);
        return getBalance(memberId);
    }

    /** 별빛을 차감하고 내역을 남긴다. 잔액이 부족하면 예외를 던지고, 호출한 쪽 트랜잭션 전체가 롤백된다. */
    @Transactional
    public int spend(long memberId, int amount, StarlightReason reason, Long referenceId) {
        requirePositive(amount);
        if (walletMapper.decreaseBalanceIfEnough(memberId, amount) == 0) {
            // 0행이면 "지갑이 없음"과 "잔액 부족" 중 하나다. 어느 쪽인지 구분해서 알려준다.
            walletMapper.findBalance(memberId).orElseThrow(() -> new BusinessException(ErrorCode.WALLET_NOT_FOUND));
            throw new BusinessException(ErrorCode.INSUFFICIENT_STARLIGHT);
        }
        starlightHistoryMapper.insertHistory(memberId, -amount, reason, referenceId);
        return getBalance(memberId);
    }

    private static void requirePositive(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive: " + amount);
        }
    }
}
