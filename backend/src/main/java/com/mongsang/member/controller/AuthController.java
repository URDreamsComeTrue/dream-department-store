package com.mongsang.member.controller;

import com.mongsang.common.web.LoginMember;
import com.mongsang.common.web.LoginSession;
import com.mongsang.member.domain.Member;
import com.mongsang.member.dto.LoginRequest;
import com.mongsang.member.dto.LoginResponse;
import com.mongsang.member.dto.MemberSummaryResponse;
import com.mongsang.member.dto.SignupRequest;
import com.mongsang.member.service.AuthService;
import com.mongsang.member.service.MemberSummaryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 인증과 내 정보: 가입, 로그인, 로그아웃, 내 정보.
 *
 * <p>로그인하면 서버 세션을 만들고, 브라우저는 HttpOnly 세션 쿠키로 다음 요청부터 누구인지 알린다.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final MemberSummaryService memberSummaryService;

    public AuthController(AuthService authService, MemberSummaryService memberSummaryService) {
        this.authService = authService;
        this.memberSummaryService = memberSummaryService;
    }

    /** 가입하면 바로 로그인된다 */
    @PostMapping("/signup")
    public ResponseEntity<LoginResponse> signup(@RequestBody SignupRequest request, HttpServletRequest http) {
        Member member = authService.signup(request.toForm());
        LoginSession.login(http, member.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(loginResponse(member.getId()));
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request, HttpServletRequest http) {
        Member member = authService.login(request.loginIdOrEmail(), request.password());
        LoginSession.login(http, member.getId());
        return loginResponse(member.getId());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@LoginMember long memberId, HttpServletRequest http) {
        LoginSession.logout(http);
        return ResponseEntity.noContent().build();
    }

    /** 헤더를 그리는 데 필요한 내 정보. 로그인하지 않았으면 401 */
    @GetMapping("/me")
    public MemberSummaryResponse me(@LoginMember long memberId) {
        return MemberSummaryResponse.from(memberSummaryService.summarize(memberId));
    }

    private LoginResponse loginResponse(long memberId) {
        return new LoginResponse(MemberSummaryResponse.from(memberSummaryService.summarize(memberId)));
    }
}
