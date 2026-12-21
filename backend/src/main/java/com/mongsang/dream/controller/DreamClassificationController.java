package com.mongsang.dream.controller;

import com.mongsang.common.web.CookieNames;
import com.mongsang.common.web.LoginMember;
import com.mongsang.dream.classifier.DreamClassification;
import com.mongsang.dream.domain.ClassificationOutcome;
import com.mongsang.dream.domain.ClassificationSubject;
import com.mongsang.dream.dto.DreamClassificationRequest;
import com.mongsang.dream.dto.DreamClassificationResponse;
import com.mongsang.dream.service.DreamClassificationService;
import com.mongsang.dream.service.DreamService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 오늘의 꿈 분류 API. 비회원도 쓸 수 있다. */
@RestController
@RequestMapping("/api/dreams/classifications")
public class DreamClassificationController {

    private static final Duration GUEST_COOKIE_MAX_AGE = Duration.ofDays(365);

    private final DreamClassificationService dreamClassificationService;
    private final DreamService dreamService;

    public DreamClassificationController(
            DreamClassificationService dreamClassificationService, DreamService dreamService) {
        this.dreamClassificationService = dreamClassificationService;
        this.dreamService = dreamService;
    }

    /**
     * 꿈을 분류한다.
     *
     * <p>로그인한 회원은 @LoginMember로 받는다. 로그인하지 않았으면 비회원으로 보고, 비회원 쿠키가 없거나 형식이 이상하면 새로
     * 발급한다.
     */
    @PostMapping
    public DreamClassificationResponse classify(
            @Valid @RequestBody DreamClassificationRequest request,
            @LoginMember(required = false) Long memberId,
            @CookieValue(value = CookieNames.GUEST_ID, required = false) String guestId,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        ClassificationSubject subject = memberId != null
                ? ClassificationSubject.member(memberId)
                : ClassificationSubject.guest(ensureGuestId(guestId, httpResponse));

        ClassificationOutcome outcome =
                dreamClassificationService.classify(request.content(), subject, httpRequest.getRemoteAddr());
        DreamClassification classification = outcome.classification();
        Long keptDreamId = memberId == null
                ? null
                : dreamService.findKeptDreamId(memberId, request.content()).orElse(null);
        String token = dreamService
                .issueClassificationToken(request.content(), classification)
                .orElse(null);
        return DreamClassificationResponse.of(classification, keptDreamId, token, outcome.remainingToday());
    }

    private static String ensureGuestId(String guestId, HttpServletResponse httpResponse) {
        if (isValidUuid(guestId)) {
            return guestId;
        }
        String newGuestId = UUID.randomUUID().toString();
        ResponseCookie cookie = ResponseCookie.from(CookieNames.GUEST_ID, newGuestId)
                .httpOnly(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(GUEST_COOKIE_MAX_AGE)
                .build();
        httpResponse.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return newGuestId;
    }

    private static boolean isValidUuid(String value) {
        if (value == null) {
            return false;
        }
        try {
            return UUID.fromString(value).toString().equals(value);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
