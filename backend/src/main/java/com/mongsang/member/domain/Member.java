package com.mongsang.member.domain;

import java.time.LocalDateTime;

/**
 * member 테이블 한 행. 아이디/비밀번호 회원과 소셜 회원이 같이 들어간다.
 *
 * <p>소셜 회원은 loginId, passwordHash가 null이다. passwordHash는 BCrypt 해시이며 원래 비밀번호는 어디에도 저장하지 않는다.
 */
public class Member {

    private Long id;
    private String loginId;
    private String email;
    private String passwordHash;
    private String nickname;
    private LocalDateTime createdAt;

    /** MyBatis가 조회 결과를 채울 때 쓴다. */
    protected Member() {}

    public static Member create(String loginId, String email, String passwordHash, String nickname, LocalDateTime now) {
        Member member = new Member();
        member.loginId = loginId;
        member.email = email;
        member.passwordHash = passwordHash;
        member.nickname = nickname;
        member.createdAt = now;
        return member;
    }

    /** 아이디/비밀번호로 가입한 회원이면 true. 소셜 회원은 false라서 탈퇴할 때 비밀번호를 묻지 않는다 */
    public boolean hasPassword() {
        return passwordHash != null;
    }

    public Long getId() {
        return id;
    }

    public String getLoginId() {
        return loginId;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getNickname() {
        return nickname;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** 이메일과 비밀번호 해시가 로그에 남지 않도록 빼고 보여 준다. */
    @Override
    public String toString() {
        return "Member[id=" + id + "]";
    }
}
