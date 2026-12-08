-- 몽상백화점 테이블 초안 (docs/erd.md 참고)
-- 개발 초기용: 앱이 뜰 때마다 실행되므로 IF NOT EXISTS를 붙인다.

CREATE TABLE IF NOT EXISTS member (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    nickname      VARCHAR(30)  NOT NULL,
    guide_npc     VARCHAR(30)  NULL,
    created_at    DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_member_email (email),
    UNIQUE KEY uk_member_nickname (nickname)
);

CREATE TABLE IF NOT EXISTS wallet (
    member_id  BIGINT   NOT NULL,
    balance    INT      NOT NULL DEFAULT 0,
    updated_at DATETIME NOT NULL,
    PRIMARY KEY (member_id),
    CONSTRAINT fk_wallet_member FOREIGN KEY (member_id) REFERENCES member (id),
    CONSTRAINT ck_wallet_balance CHECK (balance >= 0)
);

CREATE TABLE IF NOT EXISTS starlight_history (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    member_id    BIGINT      NOT NULL,
    amount       INT         NOT NULL,
    reason       VARCHAR(30) NOT NULL,
    reference_id BIGINT      NULL,
    created_at   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_starlight_history_member (member_id),
    CONSTRAINT fk_starlight_history_member FOREIGN KEY (member_id) REFERENCES member (id)
);

CREATE TABLE IF NOT EXISTS attendance (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    member_id   BIGINT   NOT NULL,
    attend_date DATE     NOT NULL,
    created_at  DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_attendance_member_date (member_id, attend_date),
    CONSTRAINT fk_attendance_member FOREIGN KEY (member_id) REFERENCES member (id)
);

CREATE TABLE IF NOT EXISTS dream (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    member_id  BIGINT      NOT NULL,
    content    TEXT        NOT NULL,
    fortune    VARCHAR(10) NOT NULL,
    status     VARCHAR(10) NOT NULL,
    created_at DATETIME    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_dream_member (member_id),
    CONSTRAINT fk_dream_member FOREIGN KEY (member_id) REFERENCES member (id)
);

CREATE TABLE IF NOT EXISTS bubble (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    dream_id         BIGINT       NOT NULL,
    seller_id        BIGINT       NOT NULL,
    buyer_id         BIGINT       NULL,
    tag              VARCHAR(30)  NOT NULL,
    color            VARCHAR(20)  NOT NULL,
    price            INT          NOT NULL,
    message_to_buyer VARCHAR(200) NULL,
    status           VARCHAR(10)  NOT NULL,
    created_at       DATETIME     NOT NULL,
    sold_at          DATETIME     NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_bubble_dream (dream_id),
    KEY idx_bubble_status (status),
    CONSTRAINT fk_bubble_dream FOREIGN KEY (dream_id) REFERENCES dream (id),
    CONSTRAINT fk_bubble_seller FOREIGN KEY (seller_id) REFERENCES member (id),
    CONSTRAINT fk_bubble_buyer FOREIGN KEY (buyer_id) REFERENCES member (id)
);

CREATE TABLE IF NOT EXISTS purchase (
    id           BIGINT   NOT NULL AUTO_INCREMENT,
    bubble_id    BIGINT   NOT NULL,
    buyer_id     BIGINT   NOT NULL,
    seller_id    BIGINT   NOT NULL,
    paid_amount  INT      NOT NULL,
    purchased_at DATETIME NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_purchase_bubble (bubble_id),
    KEY idx_purchase_buyer (buyer_id),
    CONSTRAINT fk_purchase_bubble FOREIGN KEY (bubble_id) REFERENCES bubble (id),
    CONSTRAINT fk_purchase_buyer FOREIGN KEY (buyer_id) REFERENCES member (id),
    CONSTRAINT fk_purchase_seller FOREIGN KEY (seller_id) REFERENCES member (id),
    CONSTRAINT ck_purchase_paid_amount CHECK (paid_amount > 0)
);

CREATE TABLE IF NOT EXISTS review (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    bubble_id  BIGINT       NOT NULL,
    buyer_id   BIGINT       NOT NULL,
    content    VARCHAR(500) NOT NULL,
    created_at DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_review_bubble (bubble_id),
    CONSTRAINT fk_review_bubble FOREIGN KEY (bubble_id) REFERENCES bubble (id),
    CONSTRAINT fk_review_buyer FOREIGN KEY (buyer_id) REFERENCES member (id)
);
