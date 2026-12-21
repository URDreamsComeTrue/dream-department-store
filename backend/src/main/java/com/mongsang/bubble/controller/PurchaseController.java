package com.mongsang.bubble.controller;

import com.mongsang.bubble.dto.PurchaseDetailResponse;
import com.mongsang.bubble.dto.PurchaseEffectResponse;
import com.mongsang.bubble.dto.PurchaseListResponse;
import com.mongsang.bubble.dto.StarReleaseResponse;
import com.mongsang.bubble.service.PurchaseService;
import com.mongsang.common.time.SeoulTime;
import com.mongsang.common.web.LoginMember;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 데려온 꿈 (마이페이지 내 꿈 탭, 꿈병). 구매자 본인만 */
@RestController
@RequestMapping("/api/me/purchases")
public class PurchaseController {

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping
    public PurchaseListResponse findMine(@LoginMember long memberId) {
        return PurchaseListResponse.from(purchaseService.findMine(memberId));
    }

    /** 봉인 속 꿈 이야기. 남의 구매면 404 */
    @GetMapping("/{purchaseId}")
    public PurchaseDetailResponse findDetail(@LoginMember long memberId, @PathVariable long purchaseId) {
        return PurchaseDetailResponse.from(purchaseService.getDetail(memberId, purchaseId));
    }

    @PostMapping("/{purchaseId}/open")
    public ResponseEntity<Void> open(@LoginMember long memberId, @PathVariable long purchaseId) {
        purchaseService.open(memberId, purchaseId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{purchaseId}/effect")
    public PurchaseEffectResponse applyEffect(@LoginMember long memberId, @PathVariable long purchaseId) {
        return new PurchaseEffectResponse(SeoulTime.toOffset(purchaseService.applyEffect(memberId, purchaseId)));
    }

    @PostMapping("/{purchaseId}/release")
    public StarReleaseResponse release(@LoginMember long memberId, @PathVariable long purchaseId) {
        return StarReleaseResponse.from(purchaseService.release(memberId, purchaseId));
    }
}
