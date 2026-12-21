package com.mongsang.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.mongsang.common.exception.BusinessException;
import com.mongsang.common.exception.ErrorCode;
import com.mongsang.member.mapper.MemberMapper;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    private MemberMapper memberMapper;

    private MemberService memberService;

    @BeforeEach
    void setUp() {
        memberService = new MemberService(memberMapper);
    }

    @Test
    @DisplayName("닉네임은 앞뒤 공백을 빼고 저장한다")
    void changeNickname() {
        given(memberMapper.updateNickname(1L, "별지기")).willReturn(1);

        assertThat(memberService.changeNickname(1L, "  별지기 ")).isEqualTo("별지기");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " 가 ", "열일곱글자닉네임은너무길어서안돼요"})
    @DisplayName("공백을 뺀 길이가 2~16자가 아니면 400")
    void rejectLength(String nickname) {
        assertThatThrownBy(() -> memberService.changeNickname(1L, nickname))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
        verify(memberMapper, never()).updateNickname(eq(1L), anyString());
    }

    @Test
    @DisplayName("없는 회원은 로그인이 필요하다고 본다")
    void missingMember() {
        given(memberMapper.updateNickname(9L, "별지기")).willReturn(0);
        given(memberMapper.findById(9L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> memberService.changeNickname(9L, "별지기"))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LOGIN_REQUIRED);
        assertThatThrownBy(() -> memberService.getMember(9L))
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LOGIN_REQUIRED);
    }
}
