package com.mongsang.bubble.controller;

import com.mongsang.bubble.domain.BubbleListing;
import com.mongsang.bubble.domain.BubbleStatus;
import com.mongsang.bubble.dto.BubbleCreateRequest;
import com.mongsang.bubble.dto.BubblePageResponse;
import com.mongsang.bubble.dto.BubblePurchaseRequest;
import com.mongsang.bubble.dto.BubblePurchaseResponse;
import com.mongsang.bubble.dto.BubbleResponse;
import com.mongsang.bubble.dto.BubbleWithdrawResponse;
import com.mongsang.bubble.service.BubbleService;
import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.BubblePolicy;
import com.mongsang.common.web.LoginMember;
import com.mongsang.dream.domain.DreamTag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 꿈 방울 진열장. 구경은 비회원도, 맡기기/데려오기/진열 취소는 회원만 */
@RestController
@RequestMapping("/api/bubbles")
public class BubbleController {

    /** 화면의 "전체" 필터. 보내지 않은 것과 같다 */
    private static final String ALL_TAGS = "전체";

    private final BubbleService bubbleService;

    public BubbleController(BubbleService bubbleService) {
        this.bubbleService = bubbleService;
    }

    @GetMapping
    public BubblePageResponse findShowcase(
            @LoginMember(required = false) Long memberId,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "" + BubblePolicy.PAGE_DEFAULT_SIZE) @Min(1) @Max(BubblePolicy.PAGE_MAX_SIZE)
                    int size) {
        DreamTag filter = tag == null || tag.isBlank() || ALL_TAGS.equals(tag.strip()) ? null : parseTag(tag);
        return BubblePageResponse.of(bubbleService.findShowcase(memberId, filter, page, size), memberId, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BubbleResponse list(@LoginMember long memberId, @Valid @RequestBody BubbleCreateRequest request) {
        BubbleListing listing = new BubbleListing(
                request.dreamId(),
                request.content(),
                request.classificationToken(),
                parseTag(request.tag()),
                strip(request.messageToBuyer()));
        return BubbleResponse.of(bubbleService.list(memberId, listing), memberId);
    }

    @PostMapping("/{bubbleId}/purchase")
    @ResponseStatus(HttpStatus.CREATED)
    public BubblePurchaseResponse purchase(
            @LoginMember long memberId,
            @PathVariable long bubbleId,
            @Valid @RequestBody(required = false) BubblePurchaseRequest request) {
        String buyerNote = request == null ? "" : strip(request.buyerNote());
        return BubblePurchaseResponse.from(bubbleService.purchase(memberId, bubbleId, buyerNote));
    }

    @PostMapping("/{bubbleId}/withdraw")
    public BubbleWithdrawResponse withdraw(@LoginMember long memberId, @PathVariable long bubbleId) {
        bubbleService.withdraw(memberId, bubbleId);
        return new BubbleWithdrawResponse(bubbleId, BubbleStatus.WITHDRAWN);
    }

    private static DreamTag parseTag(String tag) {
        return DreamTag.fromLabel(tag).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT));
    }

    private static String strip(String text) {
        return text == null ? "" : text.strip();
    }
}
