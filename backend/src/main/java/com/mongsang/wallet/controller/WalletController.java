package com.mongsang.wallet.controller;

import com.mongsang.common.policy.StarlightPolicy;
import com.mongsang.common.web.LoginMember;
import com.mongsang.wallet.dto.StarlightHistoryListResponse;
import com.mongsang.wallet.dto.WalletResponse;
import com.mongsang.wallet.service.WalletService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 별빛 잔액과 내역 (별빛 수첩) */
@RestController
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping("/api/wallets/me")
    public WalletResponse findMyWallet(@LoginMember long memberId) {
        return new WalletResponse(walletService.getBalance(memberId));
    }

    /** 최근 별빛 내역. size는 1~100, 기본 30 */
    @GetMapping("/api/me/starlight-history")
    public StarlightHistoryListResponse findMyHistory(
            @LoginMember long memberId,
            @RequestParam(defaultValue = "" + StarlightPolicy.HISTORY_DEFAULT_SIZE)
                    @Min(1)
                    @Max(StarlightPolicy.HISTORY_MAX_SIZE)
                    int size) {
        return StarlightHistoryListResponse.from(walletService.findRecentHistory(memberId, size));
    }
}
