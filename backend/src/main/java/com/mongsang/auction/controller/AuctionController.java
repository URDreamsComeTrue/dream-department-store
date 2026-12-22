package com.mongsang.auction.controller;

import com.mongsang.auction.domain.AuctionListing;
import com.mongsang.auction.dto.AuctionBoardResponse;
import com.mongsang.auction.dto.AuctionCreateRequest;
import com.mongsang.auction.dto.AuctionResponse;
import com.mongsang.auction.dto.BidCreateRequest;
import com.mongsang.auction.dto.BidResponse;
import com.mongsang.auction.service.AuctionService;
import com.mongsang.auction.service.BidService;
import com.mongsang.common.web.LoginMember;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 특별관 경매. 구경은 비회원도, 올리기, 입찰, 내리기는 회원만 */
@RestController
@RequestMapping("/api/auctions")
public class AuctionController {

    private final AuctionService auctionService;
    private final BidService bidService;

    public AuctionController(AuctionService auctionService, BidService bidService) {
        this.auctionService = auctionService;
        this.bidService = bidService;
    }

    @GetMapping
    public AuctionBoardResponse getBoard(@LoginMember(required = false) Long memberId) {
        return AuctionBoardResponse.of(auctionService.getBoard(), memberId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuctionResponse open(@LoginMember long memberId, @Valid @RequestBody AuctionCreateRequest request) {
        AuctionListing listing =
                new AuctionListing(request.dreamId(), request.content(), request.classificationToken());
        return AuctionResponse.of(auctionService.open(memberId, listing), memberId);
    }

    @PostMapping("/{auctionId}/bids")
    @ResponseStatus(HttpStatus.CREATED)
    public BidResponse bid(
            @LoginMember long memberId, @PathVariable long auctionId, @Valid @RequestBody BidCreateRequest request) {
        return BidResponse.of(bidService.bid(memberId, auctionId, request.amount()), memberId);
    }

    @PostMapping("/{auctionId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@LoginMember long memberId, @PathVariable long auctionId) {
        auctionService.cancel(memberId, auctionId);
    }
}
