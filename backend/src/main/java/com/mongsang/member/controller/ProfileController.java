package com.mongsang.member.controller;

import com.mongsang.common.web.LoginMember;
import com.mongsang.common.web.LoginSession;
import com.mongsang.member.domain.MemberProfile;
import com.mongsang.member.dto.AccountDeleteRequest;
import com.mongsang.member.dto.ConstellationBoardResponse;
import com.mongsang.member.dto.NicknameChangeRequest;
import com.mongsang.member.dto.NicknameResponse;
import com.mongsang.member.dto.ProfileResponse;
import com.mongsang.member.dto.ProfileUpdateRequest;
import com.mongsang.member.service.AccountDeletionService;
import com.mongsang.member.service.MemberProfileService;
import com.mongsang.member.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 마이페이지: 캐릭터 꾸미기, 별자리, 닉네임 */
@RestController
@RequestMapping("/api/me")
public class ProfileController {

    private final MemberProfileService memberProfileService;
    private final MemberService memberService;
    private final AccountDeletionService accountDeletionService;

    public ProfileController(
            MemberProfileService memberProfileService,
            MemberService memberService,
            AccountDeletionService accountDeletionService) {
        this.memberProfileService = memberProfileService;
        this.memberService = memberService;
        this.accountDeletionService = accountDeletionService;
    }

    @GetMapping("/profile")
    public ProfileResponse findProfile(@LoginMember long memberId) {
        return ProfileResponse.of(
                memberProfileService.getProfile(memberId), memberProfileService.findActiveEffect(memberId));
    }

    @PutMapping("/profile")
    public ProfileResponse updateProfile(@LoginMember long memberId, @RequestBody ProfileUpdateRequest request) {
        MemberProfile profile = memberProfileService.updateProfile(memberId, request.toChange());
        return ProfileResponse.of(profile, memberProfileService.findActiveEffect(memberId));
    }

    @GetMapping("/constellations")
    public ConstellationBoardResponse findConstellations(@LoginMember long memberId) {
        return ConstellationBoardResponse.from(memberProfileService.findConstellations(memberId));
    }

    /** 판매자 소식을 읽었다. MY 옆 점과 보관함 카드의 NEW가 사라진다 */
    @PostMapping("/seller-news/seen")
    public ResponseEntity<Void> markSellerNewsSeen(@LoginMember long memberId) {
        memberProfileService.markSellerNewsSeen(memberId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/nickname")
    public NicknameResponse changeNickname(
            @LoginMember long memberId, @Valid @RequestBody NicknameChangeRequest request) {
        return new NicknameResponse(memberService.changeNickname(memberId, request.nickname()));
    }

    /** 회원 탈퇴. 성공하면 세션도 끊는다 */
    @DeleteMapping("/account")
    public ResponseEntity<Void> withdraw(
            @LoginMember long memberId,
            @RequestBody(required = false) AccountDeleteRequest request,
            HttpServletRequest http) {
        accountDeletionService.withdraw(memberId, request == null ? null : request.password());
        LoginSession.logout(http);
        return ResponseEntity.noContent().build();
    }
}
