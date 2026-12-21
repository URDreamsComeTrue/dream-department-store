package com.mongsang.member.domain;

import java.time.LocalDateTime;

/**
 * email_verification 한 행. 이메일과 까닭(가입, 계정 찾기)마다 하나다.
 *
 * <p>인증번호와 표는 원래 값 대신 SHA-256 해시만 저장한다. DB가 새어도 진행 중인 인증을 가로챌 수 없게 하기 위해서다.
 *
 * @param codeHash 보낸 인증번호의 해시. 맞히면 null이 된다
 * @param attempts 인증번호를 확인한 횟수
 * @param tokenHash 맞힌 뒤 발급한 표의 해시. 아직 맞히지 않았으면 null
 */
public record EmailVerification(
        long id,
        String email,
        VerificationPurpose purpose,
        String codeHash,
        int attempts,
        LocalDateTime codeExpiresAt,
        String tokenHash,
        LocalDateTime tokenExpiresAt,
        LocalDateTime sentAt) {

    /** 해시가 로그에 남지 않도록 빼고 보여 준다 */
    @Override
    public String toString() {
        return "EmailVerification[id=" + id + ", purpose=" + purpose + "]";
    }
}
