-- 몽상백화점 테이블 정의 (설계 초안은 docs/erd.md 참고)
-- 개발 초기용: 앱이 뜰 때마다 실행되므로 CREATE TABLE IF NOT EXISTS 로 작성한다.
-- 기능을 개발하면서 필요한 테이블을 여기에 추가한다. 다른 테이블을 참조(FK)하는 테이블은 참조 대상보다 아래에 둔다.

-- 오늘의 꿈 분류 사용 기록. 하루 1번 제한을 DB가 보장한다. 꿈 내용은 저장하지 않는다.
-- member 테이블이 생기면 member_id에 FK(ON DELETE CASCADE)를 추가한다.
CREATE TABLE IF NOT EXISTS classification_usage (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    usage_date  DATE        NOT NULL COMMENT '서울 날짜',
    subject_key VARCHAR(64) NOT NULL COMMENT 'member:{id} 또는 guest:{쿠키 UUID}',
    member_id   BIGINT      NULL     COMMENT '비회원이면 NULL',
    client_ip   VARCHAR(45) NOT NULL COMMENT 'IP당 하루 상한 계산용 (IPv6 최대 45자)',
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_classification_usage_date_subject (usage_date, subject_key),
    KEY idx_classification_usage_date_ip (usage_date, client_ip)
);
