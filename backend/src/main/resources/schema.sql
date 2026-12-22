-- 꿈백화점 테이블 정의 (설계 초안은 docs/erd.md 참고)
-- 개발 초기용: 앱이 뜰 때마다 실행되므로 CREATE TABLE IF NOT EXISTS 로 작성한다.
-- 기능을 개발하면서 필요한 테이블을 여기에 추가한다. 다른 테이블을 참조(FK)하는 테이블은 참조 대상보다 아래에 둔다.
-- 이미 만들어진 테이블은 IF NOT EXISTS 때문에 바뀌지 않는다. 테이블 구조가 바뀌면 로컬 DB를 지우고 다시 띄운다.
--
-- 회원 FK 규칙 (회원 탈퇴 처리, docs/api-spec.md):
--   내 것만 담는 테이블(지갑, 별빛 내역, 출석 등)은 ON DELETE CASCADE: 회원 행을 지우면 같이 지워진다.
--   다른 사람과 거래로 이어진 행(dream, bubble, purchase)은 FK만 걸고, 탈퇴 처리 코드가 회원 ID를 NULL로 끊는다.

-- 회원. 아이디/비밀번호 회원과 소셜 회원(login_id, password_hash가 NULL)이 같이 들어간다.
CREATE TABLE IF NOT EXISTS member (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    login_id      VARCHAR(16)  NULL     COMMENT '영문 소문자, 숫자, 밑줄 4~16자. 소셜 회원은 NULL',
    email         VARCHAR(254) NULL     COMMENT '소문자로 저장. 이메일을 주지 않는 소셜 회원은 NULL',
    password_hash VARCHAR(100) NULL     COMMENT 'BCrypt 해시. 소셜 회원은 NULL',
    nickname      VARCHAR(16)  NOT NULL COMMENT '2~16자',
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_member_login_id (login_id),
    UNIQUE KEY uk_member_email (email)
);

-- 이메일 인증. 이메일+까닭(SIGNUP, RECOVER)마다 한 행이고, 다시 보내면 같은 행을 새 번호로 바꾼다.
-- 인증번호와 표는 SHA-256 해시만 저장한다. 표를 쓰면(가입, 계정 찾기) 행을 지운다. 가입 전이라 member를 참조하지 않는다.
CREATE TABLE IF NOT EXISTS email_verification (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    email            VARCHAR(254) NOT NULL COMMENT '소문자',
    purpose          VARCHAR(10)  NOT NULL COMMENT 'SIGNUP 가입, RECOVER 아이디 찾기와 비밀번호 재설정',
    code_hash        CHAR(64)     NULL     COMMENT '인증번호 해시. 맞히면 NULL',
    attempts         INT          NOT NULL COMMENT '인증번호 확인 횟수 (최대 5)',
    code_expires_at  DATETIME(6)  NULL,
    token_hash       CHAR(64)     NULL     COMMENT '맞힌 뒤 발급한 표의 해시',
    token_expires_at DATETIME(6)  NULL,
    sent_at          DATETIME(6)  NOT NULL COMMENT '마지막으로 메일을 보낸 시각 (다시 보내기 대기용)',
    PRIMARY KEY (id),
    UNIQUE KEY uk_email_verification (email, purpose),
    UNIQUE KEY uk_email_verification_token (token_hash)
);

-- 소셜 로그인 연결. 제공자(GOOGLE, KAKAO, NAVER)의 회원 번호 하나는 우리 회원 하나에만 이어진다(UNIQUE).
-- 처음 로그인하는 요청 두 개가 동시에 와도 UNIQUE 덕분에 회원이 둘 생기지 않는다.
CREATE TABLE IF NOT EXISTS social_account (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    member_id        BIGINT       NOT NULL,
    provider         VARCHAR(10)  NOT NULL COMMENT 'GOOGLE, KAKAO, NAVER',
    provider_user_id VARCHAR(100) NOT NULL COMMENT '제공자가 주는 회원 번호',
    created_at       DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_social_account_provider_user (provider, provider_user_id),
    KEY idx_social_account_member (member_id),
    CONSTRAINT fk_social_account_member FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
);

-- 별빛 지갑. 잔액은 자주 바뀌므로 member와 다른 행으로 둔다.
-- balance >= 0 은 CHECK로 DB가 마지막으로 막는다. (코드는 조건부 UPDATE로 먼저 막는다)
CREATE TABLE IF NOT EXISTS wallet (
    member_id  BIGINT      NOT NULL,
    balance    INT         NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (member_id),
    CONSTRAINT fk_wallet_member FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE,
    CONSTRAINT ck_wallet_balance CHECK (balance >= 0)
);

-- 별빛 내역(원장). 잔액이 바뀔 때마다 같은 트랜잭션에서 한 줄씩 남긴다.
CREATE TABLE IF NOT EXISTS starlight_history (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    member_id    BIGINT      NOT NULL,
    amount       INT         NOT NULL COMMENT '+ 지급, - 차감',
    reason       VARCHAR(20) NOT NULL COMMENT 'SIGNUP_GIFT, ATTENDANCE, STAR_CATCHER, PURCHASE, SALE, REVIEW_SENT, REVIEW_RECEIVED, AUCTION_BID, AUCTION_REFUND, AUCTION_SALE',
    description  VARCHAR(60) NOT NULL COMMENT '화면에 보여 줄 한 줄 (예: 꿈값 · 인연 방울)',
    reference_id BIGINT      NULL     COMMENT '관련 purchase/review/auction id',
    created_at   DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_starlight_history_member (member_id, id),
    CONSTRAINT fk_starlight_history_member FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
);

-- 캐릭터 꾸미기, 안내 NPC, 배경 별자리 같은 화면 취향. 행이 없으면 기본값으로 본다(처음 저장할 때 만든다).
CREATE TABLE IF NOT EXISTS member_profile (
    member_id              BIGINT      NOT NULL,
    avatar                 VARCHAR(20) NOT NULL,
    hair                   VARCHAR(20) NOT NULL,
    hair_color             VARCHAR(20) NOT NULL,
    skin_tone              VARCHAR(20) NOT NULL,
    eye_color              VARCHAR(20) NOT NULL,
    outfit                 VARCHAR(20) NOT NULL,
    outfit_detail          VARCHAR(20) NOT NULL,
    accessory              VARCHAR(20) NOT NULL,
    guide_npc              VARCHAR(20) NOT NULL,
    selected_constellation VARCHAR(20) NOT NULL COMMENT '완성한 별자리의 기운 이름, 없으면 빈 문자열',
    seller_news_seen_at    DATETIME(6) NULL     COMMENT '판매자 소식을 마지막으로 읽은 시각',
    updated_at             DATETIME(6) NOT NULL,
    PRIMARY KEY (member_id),
    CONSTRAINT fk_member_profile_member FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
);

-- 출석. 하루 한 번은 UNIQUE(member_id, attend_date)로 DB가 보장한다. (먼저 SELECT로 확인하면 동시 요청이 둘 다 통과할 수 있다)
-- streak은 오늘을 포함한 연속 일수. 어제 행의 streak + 1 로 정해서, 오래된 기록을 다시 세지 않는다.
CREATE TABLE IF NOT EXISTS attendance (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    member_id   BIGINT      NOT NULL,
    attend_date DATE        NOT NULL COMMENT '서울 날짜',
    streak      INT         NOT NULL COMMENT '오늘을 포함한 연속 출석 일수',
    reward      INT         NOT NULL COMMENT '10 + 연속 보너스',
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_attendance_member_date (member_id, attend_date),
    CONSTRAINT fk_attendance_member FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
);

-- 별빛 잡기 미니게임. 끝까지 한 판만 기록한다(중간에 멈추면 보내지 않음). 하루 3판은 지갑 행을 잠근 뒤 세어서 지킨다.
CREATE TABLE IF NOT EXISTS star_catcher_play (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    member_id    BIGINT      NOT NULL,
    play_date    DATE        NOT NULL COMMENT '서울 날짜',
    caught_stars INT         NOT NULL,
    reward       INT         NOT NULL COMMENT '최대 20',
    created_at   DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_star_catcher_play_member_date (member_id, play_date),
    CONSTRAINT fk_star_catcher_play_member FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
);

-- 오늘의 꿈 분류 사용 기록. 한 사람의 하루 횟수(DreamPolicy.DAILY_CLASSIFICATION_LIMIT_PER_SUBJECT)를 DB가 보장한다.
-- 같은 날 같은 사람은 slot(1, 2, 3)마다 한 행만 들어갈 수 있다. 꿈 내용은 저장하지 않는다.
CREATE TABLE IF NOT EXISTS classification_usage (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    usage_date  DATE        NOT NULL COMMENT '서울 날짜',
    subject_key VARCHAR(64) NOT NULL COMMENT 'member:{id} 또는 guest:{쿠키 UUID}',
    slot        TINYINT     NOT NULL COMMENT '그날 몇 번째 칸인지 (1부터 하루 횟수까지)',
    member_id   BIGINT      NULL     COMMENT '비회원이면 NULL',
    client_ip   VARCHAR(45) NOT NULL COMMENT 'IP당 하루 상한 계산용 (IPv6 최대 45자)',
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_classification_usage_date_subject_slot (usage_date, subject_key, slot),
    KEY idx_classification_usage_date_ip (usage_date, client_ip),
    CONSTRAINT fk_classification_usage_member FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
);

-- 내 꿈 보관함의 꿈. 길몽(GOOD)과 잔잔한 꿈(CALM)만 저장한다. 흉몽은 저장하지 않는다.
-- content는 TEXT라서 UNIQUE 키를 바로 걸 수 없다. 앞뒤 공백을 뺀 내용의 SHA-256 값(content_hash)으로
-- "같은 회원의 같은 내용은 한 번만 보관"을 DB가 보장한다.
-- 회원이 탈퇴하면 보관 중인 꿈은 지우고, 다른 사람이 데려간 꿈은 member_id만 NULL로 끊는다. (docs/api-spec.md "회원 탈퇴 처리")
CREATE TABLE IF NOT EXISTS dream (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    member_id    BIGINT       NULL     COMMENT '탈퇴한 판매자의 GIVEN 꿈이면 NULL',
    content      TEXT         NOT NULL COMMENT '꿈 이야기 5~600자',
    content_hash CHAR(64)     NOT NULL COMMENT '앞뒤 공백을 뺀 content의 SHA-256 (16진수)',
    fortune      VARCHAR(10)  NOT NULL COMMENT 'GOOD, CALM',
    tag          VARCHAR(20)  NULL     COMMENT '기운 태그 한국어 이름 (예: 합격 응원)',
    mood         VARCHAR(20)  NOT NULL COMMENT '분위기 한 단어',
    reading      VARCHAR(400) NOT NULL COMMENT 'AI 풀이',
    ai_model     VARCHAR(64)  NOT NULL COMMENT '분류에 쓴 AI 모델',
    score        TINYINT      NULL     COMMENT '길몽 점수 0~100 (특별관 별 등급용). 잔잔한 꿈은 NULL',
    status       VARCHAR(10)  NOT NULL COMMENT 'KEPT 보관 중, SEALED 진열 중, AUCTIONED 경매 중, GIVEN 데려감',
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_dream_member_content (member_id, content_hash),
    KEY idx_dream_member_status (member_id, status, id),
    CONSTRAINT fk_dream_member FOREIGN KEY (member_id) REFERENCES member (id)
);

-- 꿈 벽난로의 흉몽 쪽지. 로그인 회원만 저장한다(비회원은 브라우저에만). 불에 던지면 행을 바로 지운다.
CREATE TABLE IF NOT EXISTS nightmare_note (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    member_id  BIGINT       NOT NULL,
    content    VARCHAR(300) NOT NULL COMMENT '2~300자',
    created_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_nightmare_note_member (member_id, id),
    CONSTRAINT fk_nightmare_note_member FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE
);

-- 특별관 경매. 꿈 하나에 경매 기록이 여러 개 생길 수 있다(내리거나 유찰된 뒤 다시 올리기).
-- 현재가와 최고 입찰자는 이 행에 둔다. 입찰, 내리기, 마감이 모두 이 한 행을 조건부 UPDATE로 바꾸므로 동시에 와도 줄을 선다.
CREATE TABLE IF NOT EXISTS auction (
    id                BIGINT      NOT NULL AUTO_INCREMENT,
    dream_id          BIGINT      NOT NULL,
    seller_id         BIGINT      NULL     COMMENT '판매자 탈퇴 시 NULL',
    tag               VARCHAR(20) NOT NULL COMMENT '기운 (한국어 이름)',
    mood              VARCHAR(20) NOT NULL,
    score             TINYINT     NOT NULL COMMENT '올릴 때의 길몽 점수 0~100. 별 등급은 코드가 계산한다',
    start_price       INT         NOT NULL COMMENT '별 등급 x 20',
    highest_bid       INT         NULL     COMMENT '최고 총 입찰가. 입찰이 없으면 NULL',
    highest_bidder_id BIGINT      NULL     COMMENT '최고 입찰자. 입찰이 없거나 탈퇴하면 NULL',
    bid_count         INT         NOT NULL,
    status            VARCHAR(10) NOT NULL COMMENT 'OPEN 진행 중, SOLD 낙찰, UNSOLD 유찰, CANCELED 내림',
    ends_at           DATETIME(6) NOT NULL COMMENT '올린 때부터 48시간 뒤. 바꾸지 않는다',
    created_at        DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_auction_status_ends (status, ends_at),
    KEY idx_auction_seller (seller_id, id),
    KEY idx_auction_bidder (highest_bidder_id, id),
    CONSTRAINT fk_auction_dream FOREIGN KEY (dream_id) REFERENCES dream (id) ON DELETE CASCADE,
    CONSTRAINT fk_auction_seller FOREIGN KEY (seller_id) REFERENCES member (id),
    CONSTRAINT fk_auction_bidder FOREIGN KEY (highest_bidder_id) REFERENCES member (id)
);

-- 입찰 기록. 고치거나 지우지 않는다. 지금 최고가는 auction 행을 본다.
CREATE TABLE IF NOT EXISTS bid (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    auction_id BIGINT      NOT NULL,
    bidder_id  BIGINT      NOT NULL,
    amount     INT         NOT NULL COMMENT '총 입찰가',
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_bid_auction (auction_id, id),
    KEY idx_bid_bidder (bidder_id, id),
    CONSTRAINT fk_bid_auction FOREIGN KEY (auction_id) REFERENCES auction (id) ON DELETE CASCADE,
    CONSTRAINT fk_bid_bidder FOREIGN KEY (bidder_id) REFERENCES member (id) ON DELETE CASCADE
);

-- 진열장의 꿈 방울. 꿈 하나에 방울 기록이 여러 개 생길 수 있다(진열 취소 후 다시 맡기기).
-- "한 방울은 한 사람만"은 UPDATE ... WHERE status = 'ON_SALE' 조건부 UPDATE로 지킨다.
-- 보관 중인 꿈을 지우면 진열 취소된 예전 방울 기록도 같이 지워지도록 dream_id는 ON DELETE CASCADE.
CREATE TABLE IF NOT EXISTS bubble (
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    dream_id         BIGINT      NOT NULL,
    auction_id       BIGINT      NULL     COMMENT '경매에서 낙찰된 방울이면 그 경매. 진열장 방울은 NULL',
    seller_id        BIGINT      NULL     COMMENT '판매자 탈퇴 시 NULL',
    buyer_id         BIGINT      NULL     COMMENT 'NULL이면 아직 안 팔림',
    tag              VARCHAR(20) NOT NULL COMMENT '맡길 때 고른 기운 (한국어 이름)',
    mood             VARCHAR(20) NOT NULL,
    price            INT         NOT NULL,
    message_to_buyer VARCHAR(80) NOT NULL COMMENT '데려갈 분에게 남기는 말, 없으면 빈 문자열',
    status           VARCHAR(10) NOT NULL COMMENT 'ON_SALE, SOLD, WITHDRAWN',
    created_at       DATETIME(6) NOT NULL,
    sold_at          DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_bubble_auction (auction_id),
    KEY idx_bubble_status (status, id),
    KEY idx_bubble_tag_status (tag, status, id),
    KEY idx_bubble_seller (seller_id, id),
    KEY idx_bubble_buyer (buyer_id, id),
    CONSTRAINT fk_bubble_dream FOREIGN KEY (dream_id) REFERENCES dream (id) ON DELETE CASCADE,
    CONSTRAINT fk_bubble_auction FOREIGN KEY (auction_id) REFERENCES auction (id) ON DELETE CASCADE,
    CONSTRAINT fk_bubble_seller FOREIGN KEY (seller_id) REFERENCES member (id),
    CONSTRAINT fk_bubble_buyer FOREIGN KEY (buyer_id) REFERENCES member (id)
);

-- 데려온 꿈. 방울 하나에 구매 한 번(UNIQUE bubble_id). 봉인 열기, 24시간 효과, 별 되기가 모두 이 행에 이어진다.
CREATE TABLE IF NOT EXISTS purchase (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    bubble_id    BIGINT      NOT NULL,
    buyer_id     BIGINT      NULL     COMMENT '구매자 탈퇴 시 NULL',
    seller_id    BIGINT      NULL     COMMENT '판매자 탈퇴 시 NULL',
    paid_amount  INT         NOT NULL,
    buyer_note   VARCHAR(60) NOT NULL COMMENT '앞둔 날 사연, 없으면 빈 문자열',
    status       VARCHAR(10) NOT NULL COMMENT 'KEPT 데려옴, APPLIED 효과 중, STAR 별이 됨',
    purchased_at DATETIME(6) NOT NULL,
    opened_at    DATETIME(6) NULL     COMMENT '봉인 연 시각',
    effect_until DATETIME(6) NULL     COMMENT '꿈 효과 끝나는 시각',
    starred_at   DATETIME(6) NULL     COMMENT '별이 된 시각',
    PRIMARY KEY (id),
    UNIQUE KEY uk_purchase_bubble (bubble_id),
    KEY idx_purchase_buyer (buyer_id, id),
    KEY idx_purchase_seller (seller_id, id),
    CONSTRAINT fk_purchase_bubble FOREIGN KEY (bubble_id) REFERENCES bubble (id),
    CONSTRAINT fk_purchase_buyer FOREIGN KEY (buyer_id) REFERENCES member (id),
    CONSTRAINT fk_purchase_seller FOREIGN KEY (seller_id) REFERENCES member (id)
);

-- 별자리의 별. 데려온 꿈 하나가 별 하나가 된다(UNIQUE purchase_id). 같은 기운의 별을 다 모으면 별자리가 완성된다.
CREATE TABLE IF NOT EXISTS constellation_star (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    member_id   BIGINT      NOT NULL,
    purchase_id BIGINT      NOT NULL,
    tag         VARCHAR(20) NOT NULL COMMENT '기운 (한국어 이름)',
    mood        VARCHAR(20) NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_constellation_star_purchase (purchase_id),
    KEY idx_constellation_star_member_tag (member_id, tag),
    CONSTRAINT fk_constellation_star_member FOREIGN KEY (member_id) REFERENCES member (id) ON DELETE CASCADE,
    CONSTRAINT fk_constellation_star_purchase FOREIGN KEY (purchase_id) REFERENCES purchase (id)
);

-- 고마운 마음. 데려온 꿈 하나에 한 번(UNIQUE purchase_id)이라 보상(+10, +10)이 두 번 나가지 않는다. 보낸 뒤 고치거나 지울 수 없다.
CREATE TABLE IF NOT EXISTS review (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    purchase_id BIGINT      NOT NULL,
    message     VARCHAR(80) NOT NULL COMMENT '감사 한마디, 없으면 빈 문자열',
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_review_purchase (purchase_id),
    CONSTRAINT fk_review_purchase FOREIGN KEY (purchase_id) REFERENCES purchase (id)
);

-- 고마운 마음에 고른 반응 (0개 이상). 같은 반응은 한 번만.
CREATE TABLE IF NOT EXISTS review_reaction (
    review_id BIGINT      NOT NULL,
    reaction  VARCHAR(20) NOT NULL COMMENT 'LIKED, HELPED, GOOD_THING, CALMED',
    PRIMARY KEY (review_id, reaction),
    CONSTRAINT fk_review_reaction_review FOREIGN KEY (review_id) REFERENCES review (id) ON DELETE CASCADE
);
