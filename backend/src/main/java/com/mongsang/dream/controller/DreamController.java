package com.mongsang.dream.controller;

import com.mongsang.common.policy.DreamPolicy;
import com.mongsang.common.web.RequestHeaders;
import com.mongsang.dream.domain.DreamKeepResult;
import com.mongsang.dream.domain.DreamListFilter;
import com.mongsang.dream.dto.DreamKeepRequest;
import com.mongsang.dream.dto.DreamPageResponse;
import com.mongsang.dream.dto.DreamResponse;
import com.mongsang.dream.service.DreamService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 내 꿈 보관함 API. 로그인한 회원만 쓴다.
 *
 * <p>로그인 기능이 생기기 전까지 회원은 X-Member-Id 헤더로 구분한다. 헤더가 없으면 401이다.
 */
@RestController
@RequestMapping("/api/me/dreams")
public class DreamController {

    private final DreamService dreamService;

    public DreamController(DreamService dreamService) {
        this.dreamService = dreamService;
    }

    /** 꿈을 보관한다. 새로 보관하면 201, 같은 내용이 이미 있으면 기존 꿈을 200으로 돌려준다. */
    @PostMapping
    public ResponseEntity<DreamResponse> keep(
            @RequestHeader(RequestHeaders.MEMBER_ID) long memberId, @Valid @RequestBody DreamKeepRequest request) {
        DreamKeepResult result = dreamService.keep(memberId, request.content(), request.classificationToken());
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(DreamResponse.from(result.dream()));
    }

    /** 내 꿈 보관함 목록. filter는 ALL, KEPT, LISTED, GIVEN */
    @GetMapping
    public DreamPageResponse findMyDreams(
            @RequestHeader(RequestHeaders.MEMBER_ID) long memberId,
            @RequestParam(defaultValue = "ALL") DreamListFilter filter,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "" + DreamPolicy.DREAM_PAGE_DEFAULT_SIZE)
                    @Min(1)
                    @Max(DreamPolicy.DREAM_PAGE_MAX_SIZE)
                    int size) {
        return DreamPageResponse.of(dreamService.findMyDreams(memberId, filter, page, size), page, size);
    }

    /** 보관 중인 꿈을 지운다. DB에서 실제로 지운다. */
    @DeleteMapping("/{dreamId}")
    public ResponseEntity<Void> delete(
            @RequestHeader(RequestHeaders.MEMBER_ID) long memberId, @PathVariable long dreamId) {
        dreamService.delete(memberId, dreamId);
        return ResponseEntity.noContent().build();
    }
}
