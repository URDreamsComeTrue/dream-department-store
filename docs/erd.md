# ERD 초안

> 기준 화면: `꿈백화점_1221.html`(2026-12-21). 실제 테이블은 `backend/src/main/resources/schema.sql`이 기준이고, 기능을 만들 때마다 이 그림에서 스키마로 옮깁니다.
> 특별관(경매)은 2026-12-22에 넣기로 해서 `auction`, `bid`를 추가하고, 낙찰된 방울은 `bubble.auction_id`로 경매와 잇습니다.

```mermaid
erDiagram
    member ||--|| wallet : "has"
    member ||--|| member_profile : "has"
    member ||--o{ social_account : "links"
    member ||--o{ starlight_history : "earns/spends"
    member ||--o{ attendance : "checks in"
    member ||--o{ star_catcher_play : "plays"
    member ||--o{ dream : "keeps"
    member ||--o{ nightmare_note : "folds"
    member ||--o{ classification_usage : "classifies"
    dream ||--o{ bubble : "listed as"
    member ||--o{ bubble : "sells"
    dream ||--o{ auction : "auctioned as"
    member ||--o{ auction : "opens"
    auction ||--o{ bid : "receives"
    member ||--o{ bid : "places"
    auction ||--o| bubble : "won as"
    bubble ||--o| purchase : "purchased as"
    member ||--o{ purchase : "buys"
    purchase ||--o| review : "thanked by"
    review ||--o{ review_reaction : "has"
    purchase ||--o| constellation_star : "becomes"

    member {
        BIGINT id PK
        VARCHAR login_id UK "영문 소문자, 숫자, 밑줄 4~16자, 소셜 회원은 NULL"
        VARCHAR email UK "소셜 회원은 NULL 가능"
        VARCHAR password_hash "BCrypt, 소셜 회원은 NULL"
        VARCHAR nickname "2~16자"
        DATETIME created_at
    }
    social_account {
        BIGINT id PK
        BIGINT member_id FK
        VARCHAR provider "GOOGLE, KAKAO, NAVER"
        VARCHAR provider_user_id "UK(provider, provider_user_id)"
        DATETIME created_at
    }
    email_verification {
        BIGINT id PK
        VARCHAR email "UK(email, purpose)"
        VARCHAR purpose "SIGNUP, RECOVER"
        CHAR code_hash "SHA-256, 맞히면 NULL"
        INT attempts "최대 5"
        DATETIME code_expires_at
        CHAR token_hash "UK, SHA-256"
        DATETIME token_expires_at
        DATETIME sent_at
    }
    member_profile {
        BIGINT member_id PK,FK
        VARCHAR avatar "girl, boy, sleepy (프론트 constants와 같은 소문자 값)"
        VARCHAR hair
        VARCHAR hair_color
        VARCHAR skin_tone
        VARCHAR eye_color
        VARCHAR outfit
        VARCHAR outfit_detail
        VARCHAR accessory
        VARCHAR guide_npc "luna, cat, rabbit, owl"
        VARCHAR selected_constellation "완성한 별자리의 기운 이름, 없으면 빈 문자열"
        DATETIME seller_news_seen_at "판매자 소식 읽은 시각, NULL 가능"
        DATETIME updated_at
    }
    wallet {
        BIGINT member_id PK,FK
        INT balance "CHECK balance >= 0"
        DATETIME updated_at
    }
    starlight_history {
        BIGINT id PK
        BIGINT member_id FK
        INT amount "+ 지급, - 차감"
        VARCHAR reason "SIGNUP_GIFT, ATTENDANCE, STAR_CATCHER, PURCHASE, SALE, REVIEW_SENT, REVIEW_RECEIVED, AUCTION_BID, AUCTION_REFUND, AUCTION_SALE"
        VARCHAR description "화면에 보여 줄 한 줄"
        BIGINT reference_id "관련 purchase/review/auction id"
        DATETIME created_at
    }
    attendance {
        BIGINT id PK
        BIGINT member_id FK
        DATE attend_date "UK(member_id, attend_date), 서울 날짜"
        INT streak "오늘을 포함한 연속 일수 (어제 행 + 1)"
        INT reward "10 + 연속 보너스"
        DATETIME created_at
    }
    star_catcher_play {
        BIGINT id PK
        BIGINT member_id FK
        DATE play_date "서울 날짜, 하루 3판"
        INT caught_stars
        INT reward "최대 20"
        DATETIME created_at
    }
    dream {
        BIGINT id PK
        BIGINT member_id FK "탈퇴한 판매자의 GIVEN 꿈이면 NULL"
        TEXT content "5~600자"
        CHAR content_hash "UK(member_id, content_hash): 앞뒤 공백 뺀 내용의 SHA-256"
        VARCHAR fortune "GOOD, CALM"
        VARCHAR tag "6종, CALM은 NULL 가능"
        VARCHAR mood
        VARCHAR reading
        VARCHAR ai_model "분류에 쓴 AI 모델"
        TINYINT score "길몽 점수 0~100, CALM은 NULL"
        VARCHAR status "KEPT, SEALED, AUCTIONED, GIVEN"
        DATETIME created_at
        DATETIME updated_at
    }
    classification_usage {
        BIGINT id PK
        DATE usage_date "서울 날짜"
        VARCHAR subject_key "UK(usage_date, subject_key): member:{id} 또는 guest:{쿠키 ID}"
        BIGINT member_id FK "비회원이면 NULL"
        VARCHAR client_ip "IP당 하루 상한 계산용"
        DATETIME created_at
    }
    nightmare_note {
        BIGINT id PK
        BIGINT member_id FK
        VARCHAR content "2~300자, 불에 던지면 행 삭제"
        DATETIME created_at
    }
    auction {
        BIGINT id PK
        BIGINT dream_id FK
        BIGINT seller_id FK "판매자 탈퇴 시 NULL"
        VARCHAR tag
        VARCHAR mood
        TINYINT score "0~100, 별 등급은 코드가 계산"
        INT start_price "별 등급 x 20"
        INT highest_bid "입찰이 없으면 NULL"
        BIGINT highest_bidder_id FK "입찰이 없거나 탈퇴하면 NULL"
        INT bid_count
        VARCHAR status "OPEN, SOLD, UNSOLD, CANCELED"
        DATETIME ends_at "올린 때 + 48시간"
        DATETIME created_at
    }
    bid {
        BIGINT id PK
        BIGINT auction_id FK
        BIGINT bidder_id FK
        INT amount "총 입찰가"
        DATETIME created_at
    }
    bubble {
        BIGINT id PK
        BIGINT dream_id FK
        BIGINT auction_id FK,UK "낙찰된 방울만, 진열장 방울은 NULL"
        BIGINT seller_id FK "판매자 탈퇴 시 NULL"
        BIGINT buyer_id FK "NULL이면 아직 안 팔림"
        VARCHAR tag
        VARCHAR mood
        INT price "30"
        VARCHAR message_to_buyer "80자"
        VARCHAR status "ON_SALE, SOLD, WITHDRAWN"
        DATETIME created_at
        DATETIME sold_at
    }
    purchase {
        BIGINT id PK
        BIGINT bubble_id FK,UK "방울당 구매 1번"
        BIGINT buyer_id FK "구매자 탈퇴 시 NULL"
        BIGINT seller_id FK "판매자 탈퇴 시 NULL"
        INT paid_amount
        VARCHAR buyer_note "앞둔 날 사연 60자"
        VARCHAR status "KEPT, APPLIED, STAR"
        DATETIME purchased_at
        DATETIME opened_at "봉인 연 시각"
        DATETIME effect_until "꿈 효과 끝나는 시각"
        DATETIME starred_at "별이 된 시각"
    }
    review {
        BIGINT id PK
        BIGINT purchase_id FK,UK "데려온 꿈당 1번"
        VARCHAR message "감사 한마디 80자, 없으면 빈 문자열"
        DATETIME created_at
    }
    review_reaction {
        BIGINT review_id PK,FK
        VARCHAR reaction PK "LIKED, HELPED, GOOD_THING, CALMED"
    }
    constellation_star {
        BIGINT id PK
        BIGINT member_id FK
        BIGINT purchase_id FK,UK
        VARCHAR tag
        DATETIME created_at
    }
```

## 설계 이유 (입문자용 설명)

- **wallet을 member와 분리**: 잔액은 동시에 자주 바뀌는 값이라, 회원 정보 수정과 같은 행을 잠그지 않도록 따로 둡니다.
- **member_profile 분리**: 캐릭터 꾸미기, 안내 NPC처럼 화면 취향 정보는 로그인 정보와 성격이 달라 따로 둡니다.
- **starlight_history (원장)**: 잔액만 저장하면 "왜 이 금액인지" 추적할 수 없습니다. 모든 지급/차감을 한 줄씩 남겨 나중에 잔액을 다시 계산하거나 버그를 찾을 수 있게 합니다.
- **attendance의 UNIQUE(member_id, attend_date)**: 같은 사람이 같은 날 두 번 출석 버튼을 눌러도 DB가 두 번째 INSERT를 거절합니다. 코드로 "이미 출석했나?"를 먼저 SELECT 하는 방식은 두 요청이 동시에 들어오면 둘 다 통과할 수 있어서 위험합니다.
- **auction에 최고 입찰가와 입찰자를 둠**: `bid`에서 매번 최댓값을 찾지 않고 경매 한 행만 잠그면 입찰, 내리기, 마감이 모두 한 줄로 섭니다. `bid`는 기록용입니다.
- **낙찰도 bubble과 purchase로 남김**: 낙찰받은 꿈도 봉인 열기, 꿈 효과, 별자리, 고마운 마음을 그대로 쓰기 때문입니다. `auction_id`가 UNIQUE라 한 경매가 두 번 넘겨질 수 없습니다.
- **흉몽은 dream에 없음**: 시안에서 흉몽은 "어디에도 보관하지 않는" 꿈입니다. 그래서 `dream.fortune`에는 `GOOD`, `CALM`만 들어가고, 벽난로 쪽지는 별도 `nightmare_note`에 둡니다. 쪽지는 불에 던지면 행을 바로 지웁니다.
- **classification_usage의 UNIQUE(usage_date, subject_key, slot)**: 꿈 분류 한 사람 하루 3번을 DB가 보장합니다. 하루 칸(slot 1, 2, 3) 중 빈 칸에만 INSERT할 수 있어서, 같은 사람이 동시에 여러 번 보내도 세 칸을 넘게 채울 수 없습니다. AI 호출이 실패하면 이 행을 지워 횟수를 돌려줍니다. 꿈 내용은 여기 저장하지 않습니다.
- **dream의 UNIQUE(member_id, content_hash)**: 같은 꿈을 두 번 보관해도 1건만 남게 DB가 막습니다. MySQL은 TEXT 컬럼 전체에 UNIQUE를 걸 수 없어서, 내용을 SHA-256으로 바꾼 64자 값에 겁니다.
- **보관 꿈 삭제는 실제 삭제**: 지울 수 있는 꿈은 `KEPT`(한 번도 팔린 적 없음)뿐이라 거래 기록과 엮이지 않습니다. 진열 취소된 예전 `bubble` 행이 있으면 함께 지웁니다.
- **dream과 bubble은 1:N**: 진열을 취소하면 꿈이 보관함으로 돌아가 다시 맡길 수 있어서, 한 꿈에 방울 기록이 여러 개 생길 수 있습니다. 대신 "지금 진열 중인 방울은 하나"라는 규칙은 `dream.status`를 `KEPT -> SEALED`로 바꾸는 조건부 UPDATE로 지킵니다.
- **bubble.status + 조건부 UPDATE**: "한 방울은 한 사람만" 규칙을 `WHERE status = 'ON_SALE'` 조건으로 보장합니다. 동시에 두 명이 사도 DB가 한 명의 UPDATE만 성공시킵니다. 진열 취소도 같은 조건을 써서, 취소와 구매가 동시에 와도 하나만 성공합니다.
- **purchase 하나로 데려온 꿈 관리**: 데려온 꿈 한 건이 purchase 한 행입니다. 봉인 열기, 24시간 효과, 별 되기, 고마운 마음이 모두 이 행에 이어집니다.
- **review.purchase_id UNIQUE**: 데려온 꿈 하나에 고마운 마음은 한 번이라서 보상(+10, +10)이 두 번 나가지 않습니다.
- **constellation_star.purchase_id UNIQUE**: 꿈 하나가 별 두 개가 되지 않게 막습니다.
- **탈퇴 시 NULL이 되는 FK**: 탈퇴하면 그 회원의 데이터는 지우지만, 다른 사람에게 건넨 꿈은 구매자가 계속 읽어야 하고, 판매자가 받은 사연과 고마운 마음도 남아야 합니다. 그래서 거래로 이어진 행은 지우지 않고 탈퇴한 쪽 회원 ID만 NULL로 끊습니다.
- **wallet.balance CHECK >= 0**: 코드 실수로 잔액이 음수가 되는 것을 DB가 마지막으로 막습니다.
- **두 지갑을 같이 바꿀 때 잠그는 순서**: 구매(구매자 -30, 판매자 +30)와 고마운 마음(+10, +10)은 두 지갑을 같이 바꿉니다. A가 B의 방울을, B가 A의 방울을 동시에 사면 서로 상대가 잠근 행을 기다리는 데드락이 생길 수 있어서, 먼저 `SELECT ... FOR UPDATE ... ORDER BY member_id`로 작은 ID부터 잠급니다.
- **회원 FK의 ON DELETE**: 지갑, 별빛 내역, 출석처럼 "내 것만" 담는 테이블은 `ON DELETE CASCADE`라 회원 행을 지우면 같이 지워집니다. 꿈, 방울, 구매처럼 다른 사람과 이어진 행은 탈퇴 처리 코드가 회원 ID를 NULL로 끊거나 지웁니다.
