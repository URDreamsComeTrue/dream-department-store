package com.mongsang.member.controller;

import com.mongsang.common.web.LoginMember;
import com.mongsang.member.dto.MemberSummaryResponse;
import com.mongsang.member.service.MemberSummaryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 인증과 내 정보. 지금은 GET /auth/me만 있고, 가입, 로그인, 로그아웃은 인증 기능에서 여기에 더한다.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final MemberSummaryService memberSummaryService;

    public AuthController(MemberSummaryService memberSummaryService) {
        this.memberSummaryService = memberSummaryService;
    }

    /** 헤더를 그리는 데 필요한 내 정보. 로그인하지 않았으면 401 */
    @GetMapping("/me")
    public MemberSummaryResponse me(@LoginMember long memberId) {
        return MemberSummaryResponse.from(memberSummaryService.summarize(memberId));
    }
}
