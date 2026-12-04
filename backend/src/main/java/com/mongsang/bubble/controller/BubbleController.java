package com.mongsang.bubble.controller;

import com.mongsang.bubble.dto.BubblePurchaseResponse;
import com.mongsang.bubble.service.BubbleService;
import com.mongsang.common.web.RequestHeaders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BubbleController {

    private final BubbleService bubbleService;

    public BubbleController(BubbleService bubbleService) {
        this.bubbleService = bubbleService;
    }

    @PostMapping("/api/bubbles/{bubbleId}/purchase")
    public BubblePurchaseResponse purchase(
            @PathVariable long bubbleId, @RequestHeader(RequestHeaders.MEMBER_ID) long memberId) {
        return bubbleService.purchase(bubbleId, memberId);
    }
}
