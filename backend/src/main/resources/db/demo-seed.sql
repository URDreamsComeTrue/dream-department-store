-- 로컬에서 화면과 API를 손으로 확인할 때 쓰는 체험용 데이터. demo 프로필에서만 실행된다.
--   ./mvnw spring-boot:run -Dspring-boot.run.profiles=local,demo
-- 앱이 뜰 때마다 실행되므로 INSERT IGNORE로 이미 있으면 건너뛴다. 실제 서비스(운영)에서는 쓰지 않는다.
-- 두 계정의 비밀번호는 test1234 다(프론트 목업과 같음). 아래 값은 그 BCrypt 해시이며 체험용이라 공개해도 되는 값이다.

INSERT IGNORE INTO member (id, login_id, email, password_hash, nickname, created_at)
VALUES (1, 'test_buyer', 'test_buyer@example.com', '$2a$10$mBHsVINRXA6hl9tNiVCTeOF5eyQmRJEd4Jn7fICKR5VR91HEfKnhW', '꿈 구경꾼', NOW(6)),
       (2, 'test_seller', 'test_seller@example.com', '$2a$10$mBHsVINRXA6hl9tNiVCTeOF5eyQmRJEd4Jn7fICKR5VR91HEfKnhW', '꿈 맡김이', NOW(6));

-- 로그인 기능 전에 만든 로컬 DB에는 비밀번호가 비어 있어서 채워 준다.
UPDATE member
SET password_hash = '$2a$10$mBHsVINRXA6hl9tNiVCTeOF5eyQmRJEd4Jn7fICKR5VR91HEfKnhW'
WHERE id IN (1, 2)
  AND password_hash IS NULL;

INSERT IGNORE INTO wallet (member_id, balance, updated_at)
VALUES (1, 100, NOW(6)),
       (2, 100, NOW(6));

INSERT INTO starlight_history (member_id, amount, reason, description, reference_id, created_at)
SELECT m.id, 100, 'SIGNUP_GIFT', '가입 선물', NULL, NOW(6)
FROM member m
WHERE m.id IN (1, 2)
  AND NOT EXISTS (SELECT 1 FROM starlight_history h WHERE h.member_id = m.id AND h.reason = 'SIGNUP_GIFT');
