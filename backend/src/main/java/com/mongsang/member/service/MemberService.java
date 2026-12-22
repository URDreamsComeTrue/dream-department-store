package com.mongsang.member.service;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.common.policy.MemberPolicy;
import com.mongsang.member.domain.Member;
import com.mongsang.member.mapper.MemberMapper;
import org.springframework.stereotype.Service;

/** 회원 정보 (닉네임 등). 가입, 로그인, 탈퇴는 인증 기능에서 다룬다 */
@Service
public class MemberService {

    private final MemberMapper memberMapper;

    public MemberService(MemberMapper memberMapper) {
        this.memberMapper = memberMapper;
    }

    /** 회원 하나. 없으면(탈퇴했거나 잘못된 회원) 로그인이 필요하다고 본다 */
    public Member getMember(long memberId) {
        return memberMapper.findById(memberId).orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_REQUIRED));
    }

    /** 닉네임을 바꾼다. 앞뒤 공백을 빼고 2~16자 */
    public String changeNickname(long memberId, String nickname) {
        String trimmed = nickname == null ? "" : nickname.strip();
        if (trimmed.length() < MemberPolicy.NICKNAME_MIN_LENGTH
                || trimmed.length() > MemberPolicy.NICKNAME_MAX_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        if (memberMapper.updateNickname(memberId, trimmed) == 0) {
            throw new BusinessException(ErrorCode.LOGIN_REQUIRED);
        }
        return trimmed;
    }
}
