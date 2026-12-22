package com.mongsang.common.exception;

import org.springframework.http.HttpStatus;

/**
 * 서비스에서 발생하는 비즈니스 오류 목록. 새 오류는 여기에 추가한다.
 *
 * <p>공통 오류는 C, 도메인 오류는 도메인별 접두어를 쓴다. (예: 꿈 D001, 지갑 W001, 꿈 방울 B001)
 */
public enum ErrorCode {
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "입력값이 올바르지 않습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C002", "서버 내부 오류가 발생했습니다."),
    LOGIN_REQUIRED(HttpStatus.UNAUTHORIZED, "C003", "로그인이 필요합니다."),

    // 인증, 회원
    DUPLICATE_ACCOUNT(HttpStatus.CONFLICT, "A001", "이미 사용 중인 아이디 또는 이메일이에요."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "A002", "아이디 또는 비밀번호를 확인해 주세요."),
    VERIFICATION_CODE_MISMATCH(HttpStatus.BAD_REQUEST, "A003", "인증번호를 다시 확인해 주세요."),
    VERIFICATION_REQUIRED(HttpStatus.BAD_REQUEST, "A004", "이메일 인증을 먼저 완료해 주세요."),
    ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "A005", "가입된 계정을 찾을 수 없어요."),
    ACCOUNT_EMAIL_MISMATCH(HttpStatus.UNPROCESSABLE_CONTENT, "A006", "아이디와 이메일이 일치하지 않아요."),
    VERIFICATION_TOO_SOON(HttpStatus.TOO_MANY_REQUESTS, "A007", "인증번호를 방금 보냈어요. 1분 뒤에 다시 요청해 주세요."),
    MAIL_SEND_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "A008", "메일을 보내지 못했어요. 잠시 후 다시 시도해 주세요."),
    WRONG_PASSWORD(HttpStatus.UNPROCESSABLE_CONTENT, "A009", "비밀번호가 맞지 않아요."),

    // 회원, 프로필
    CONSTELLATION_NOT_COMPLETED(HttpStatus.UNPROCESSABLE_CONTENT, "S001", "완성한 별자리만 배경으로 고를 수 있어요."),

    // 오늘의 꿈 분류
    CLASSIFICATION_ALREADY_USED_TODAY(
            HttpStatus.TOO_MANY_REQUESTS, "D001", "오늘의 꿈은 하루에 세 번까지 풀이할 수 있어요. 내일 다시 들러 주세요."),
    CLASSIFICATION_CLOSED_TODAY(HttpStatus.TOO_MANY_REQUESTS, "D002", "오늘은 접수가 마감됐어요. 내일 다시 들러 주세요."),
    CLASSIFICATION_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "D003", "꿈을 풀이하지 못했어요. 잠시 뒤 다시 시도해 주세요."),

    // 꿈 보관함
    DREAM_NOT_FOUND(HttpStatus.NOT_FOUND, "D004", "꿈을 찾을 수 없어요."),
    DREAM_NOT_KEPT(HttpStatus.CONFLICT, "D005", "보관 중인 꿈만 지울 수 있어요."),
    BAD_DREAM_NOT_KEEPABLE(HttpStatus.UNPROCESSABLE_CONTENT, "D006", "흉몽은 보관할 수 없어요. 벽난로에서 태워 주세요."),
    INVALID_CLASSIFICATION_TOKEN(HttpStatus.BAD_REQUEST, "D007", "풀이 결과를 확인할 수 없어요. 꿈을 다시 풀이해 주세요."),

    // 꿈 벽난로 쪽지
    NOTE_NOT_FOUND(HttpStatus.NOT_FOUND, "N001", "쪽지를 찾을 수 없어요."),
    NOTE_TOO_MANY(HttpStatus.CONFLICT, "N002", "벽난로에 쪽지가 너무 많아요. 몇 장을 먼저 태워 주세요."),

    // 꿈 방울 진열장, 별빛 지갑 (B002는 API 명세의 예시 코드를 그대로 쓴다)
    BUBBLE_NOT_FOUND(HttpStatus.NOT_FOUND, "B001", "방울을 찾을 수 없어요."),
    INSUFFICIENT_STARLIGHT(HttpStatus.UNPROCESSABLE_CONTENT, "B002", "별빛이 부족해요."),
    DREAM_ALREADY_LISTED(HttpStatus.CONFLICT, "B003", "이미 다른 분을 기다리는 꿈이에요."),
    ONLY_GOOD_DREAM_LISTABLE(HttpStatus.UNPROCESSABLE_CONTENT, "B004", "길몽만 진열장에 맡길 수 있어요."),
    OWN_BUBBLE_NOT_PURCHASABLE(HttpStatus.UNPROCESSABLE_CONTENT, "B005", "내가 맡긴 꿈은 데려올 수 없어요."),
    BUBBLE_ALREADY_TAKEN(HttpStatus.CONFLICT, "B006", "앗, 방금 다른 분이 데려간 꿈이에요."),
    BUBBLE_TAKEN_NOT_WITHDRAWABLE(HttpStatus.CONFLICT, "B007", "방금 누군가 데려가서 진열을 취소할 수 없어요."),

    // 특별관 경매
    AUCTION_NOT_FOUND(HttpStatus.NOT_FOUND, "X001", "경매를 찾을 수 없어요."),
    ONLY_GOOD_DREAM_AUCTIONABLE(HttpStatus.UNPROCESSABLE_CONTENT, "X002", "길몽만 경매에 올릴 수 있어요."),
    AUCTION_CLOSED(HttpStatus.CONFLICT, "X003", "이미 마감된 경매예요."),
    AUCTION_HAS_BID(HttpStatus.CONFLICT, "X004", "이미 입찰이 들어온 경매는 내릴 수 없어요."),
    OWN_AUCTION_NOT_BIDDABLE(HttpStatus.UNPROCESSABLE_CONTENT, "X005", "내가 올린 경매에는 입찰할 수 없어요."),
    ALREADY_HIGHEST_BIDDER(HttpStatus.CONFLICT, "X006", "이미 내가 최고 입찰자예요."),
    BID_TOO_LOW(HttpStatus.CONFLICT, "X007", "입찰가가 너무 낮아요. 지금 현재가를 확인하고 다시 입찰해 주세요."),
    AUCTION_IN_PROGRESS(HttpStatus.CONFLICT, "X008", "입찰이 걸린 경매가 아직 진행 중이에요. 경매가 끝난 뒤에 탈퇴할 수 있어요."),

    // 데려온 꿈
    PURCHASE_NOT_FOUND(HttpStatus.NOT_FOUND, "P001", "데려온 꿈을 찾을 수 없어요."),
    PURCHASE_NOT_OPENED(HttpStatus.UNPROCESSABLE_CONTENT, "P002", "먼저 봉인을 열어 꿈 이야기를 읽어 주세요."),
    EFFECT_ALREADY_USED(HttpStatus.CONFLICT, "P003", "이미 기운을 쓴 꿈이에요."),
    OTHER_EFFECT_ACTIVE(HttpStatus.CONFLICT, "P004", "다른 꿈의 기운이 적용 중이에요. 먼저 별로 놓아주세요."),
    EFFECT_NOT_ACTIVE(HttpStatus.CONFLICT, "P005", "기운이 적용 중인 꿈만 별로 놓아줄 수 있어요."),

    // 고마운 마음
    REVIEW_NOT_STAR(HttpStatus.UNPROCESSABLE_CONTENT, "R001", "꿈이 별이 된 뒤에 고마운 마음을 전할 수 있어요."),
    REVIEW_ALREADY_SENT(HttpStatus.CONFLICT, "R002", "이미 고마운 마음을 전했어요."),

    // 출석, 별빛 잡기
    ALREADY_CHECKED_IN(HttpStatus.CONFLICT, "W001", "오늘은 이미 출석했어요."),
    STAR_CATCHER_DAILY_LIMIT(HttpStatus.CONFLICT, "W002", "오늘 게임은 모두 했어요. 내일 다시 만나요.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
