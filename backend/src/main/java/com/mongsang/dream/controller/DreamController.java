package com.mongsang.dream.controller;

import com.mongsang.auction.service.AuctionService;
import com.mongsang.bubble.service.SellerNewsService;
import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.common.web.LoginMember;
import com.mongsang.dream.domain.Dream;
import com.mongsang.dream.domain.DreamKeepResult;
import com.mongsang.dream.domain.DreamListFilter;
import com.mongsang.dream.domain.DreamSlice;
import com.mongsang.dream.dto.DreamKeepRequest;
import com.mongsang.dream.dto.DreamPageResponse;
import com.mongsang.dream.dto.DreamResponse;
import com.mongsang.dream.service.DreamService;
import com.mongsang.member.service.MemberProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 내 꿈 보관함 API. 로그인한 회원만 쓴다.
 *
 * <p>요청한 회원은 @LoginMember로 받는다. 로그인하지 않았으면 401이다.
 */
@RestController
@RequestMapping("/api/me/dreams")
public class DreamController {

    private final DreamService dreamService;
    private final SellerNewsService sellerNewsService;
    private final AuctionService auctionService;
    private final MemberProfileService memberProfileService;

    public DreamController(
            DreamService dreamService,
            SellerNewsService sellerNewsService,
            AuctionService auctionService,
            MemberProfileService memberProfileService) {
        this.dreamService = dreamService;
        this.sellerNewsService = sellerNewsService;
        this.auctionService = auctionService;
        this.memberProfileService = memberProfileService;
    }

    /** 꿈을 보관한다. 새로 보관하면 201, 같은 내용이 이미 있으면 기존 꿈을 200으로 돌려준다. */
    @PostMapping
    public ResponseEntity<DreamResponse> keep(
            @LoginMember long memberId, @Valid @RequestBody DreamKeepRequest request) {
        DreamKeepResult result = dreamService.keep(memberId, request.content(), request.classificationToken());
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(DreamResponse.from(result.dream()));
    }

    /**
     * 내 꿈 보관함 목록. filter는 ALL, KEPT, LISTED, AUCTION, GIVEN.
     *
     * <p>꿈은 dream, 방울과 판매자 소식은 bubble, 경매는 auction, 읽은 시각은 member 도메인에 있어서 각 Service에서 받아 여기서 합친다. (Service끼리
     * 서로 부르면 순환 의존이 생긴다)
     */
    @GetMapping
    public DreamPageResponse findMyDreams(
            @LoginMember long memberId,
            @RequestParam(defaultValue = "ALL") DreamListFilter filter,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "" + DreamPolicy.DREAM_PAGE_DEFAULT_SIZE)
                    @Min(1)
                    @Max(DreamPolicy.DREAM_PAGE_MAX_SIZE)
                    int size) {
        DreamSlice slice = dreamService.findMyDreams(memberId, filter, page, size);
        List<Long> dreamIds = slice.dreams().stream().map(Dream::getId).toList();
        return DreamPageResponse.of(
                slice,
                page,
                size,
                sellerNewsService.findByDreamIds(memberId, dreamIds),
                auctionService.findOpenByDreamIds(dreamIds),
                memberProfileService.getProfile(memberId).sellerNewsSeenAt(),
                dreamService.countMyDreams(memberId));
    }

    /** 보관 중인 꿈을 지운다. DB에서 실제로 지운다. */
    @DeleteMapping("/{dreamId}")
    public ResponseEntity<Void> delete(@LoginMember long memberId, @PathVariable long dreamId) {
        dreamService.delete(memberId, dreamId);
        return ResponseEntity.noContent().build();
    }
}
