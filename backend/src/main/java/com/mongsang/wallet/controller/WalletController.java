package com.mongsang.wallet.controller;

import com.mongsang.common.web.RequestHeaders;
import com.mongsang.wallet.dto.WalletResponse;
import com.mongsang.wallet.service.WalletService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping("/api/wallets/me")
    public WalletResponse getMyWallet(@RequestHeader(RequestHeaders.MEMBER_ID) long memberId) {
        return new WalletResponse(walletService.getBalance(memberId));
    }
}
