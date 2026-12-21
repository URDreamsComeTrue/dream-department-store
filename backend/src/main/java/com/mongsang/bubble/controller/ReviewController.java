package com.mongsang.bubble.controller;

import com.mongsang.bubble.dto.ReviewSendRequest;
import com.mongsang.bubble.dto.ReviewSendResponse;
import com.mongsang.bubble.service.ReviewService;
import com.mongsang.common.web.LoginMember;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 고마운 마음 전하기 (별이 된 데려온 꿈에 한 번) */
@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/api/me/purchases/{purchaseId}/review")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewSendResponse send(
            @LoginMember long memberId, @PathVariable long purchaseId, @RequestBody ReviewSendRequest request) {
        return new ReviewSendResponse(reviewService.send(memberId, purchaseId, request.reactions(), request.message()));
    }
}
