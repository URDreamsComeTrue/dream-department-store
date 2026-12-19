# ERD 초안

> 정책 검토용 초안입니다. `purchase` 테이블은 아직 `backend/src/main/resources/schema.sql`에 반영되지 않았습니다. 합의 후 스키마와 구현을 함께 고칩니다.
> 캐릭터 꾸미기, 별자리, 특별관(경매)은 규칙이 확정된 뒤 추가합니다.

```mermaid
erDiagram
    member ||--|| wallet : "has"
    member ||--o{ starlight_history : "earns/spends"
    member ||--o{ attendance : "checks in"
    member ||--o{ dream : "writes"
    dream ||--o| bubble : "sealed as"
    member ||--o{ bubble : "sells"
    member ||--o{ bubble : "buys"
    bubble ||--o| purchase : "purchased as"
    member ||--o{ purchase : "purchases"
    bubble ||--o| review : "reviewed by buyer"

    member {
        BIGINT id PK
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR nickname UK
        VARCHAR guide_npc
        DATETIME created_at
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
        VARCHAR reason "ATTENDANCE, PURCHASE, SALE, REVIEW"
        BIGINT reference_id "관련 bubble/review id"
        DATETIME created_at
    }
    attendance {
        BIGINT id PK
        BIGINT member_id FK
        DATE attend_date "UK(member_id, attend_date)"
        DATETIME created_at
    }
    dream {
        BIGINT id PK
        BIGINT member_id FK
        TEXT content
        VARCHAR fortune "GOOD, BAD"
        VARCHAR status "KEPT, SEALED, BURNED"
        DATETIME created_at
    }
    bubble {
        BIGINT id PK
        BIGINT dream_id FK,UK
        BIGINT seller_id FK
        BIGINT buyer_id FK "NULL이면 아직 안 팔림"
        VARCHAR tag
        VARCHAR color
        INT price "30"
        VARCHAR message_to_buyer
        VARCHAR status "ON_SALE, SOLD"
        DATETIME created_at
        DATETIME sold_at
    }
    review {
        BIGINT id PK
        BIGINT bubble_id FK,UK
        BIGINT buyer_id FK
        VARCHAR content
        DATETIME created_at
    }
    purchase {
        BIGINT id PK
        BIGINT bubble_id FK,UK "방울당 구매 기록 1개"
        BIGINT buyer_id FK
        BIGINT seller_id FK
        INT paid_amount "구매 확정 시 가격"
        DATETIME purchased_at
    }
```

## 설계 이유 (입문자용 설명)

- **wallet을 member와 분리**: 잔액은 동시에 자주 바뀌는 값이라, 회원 정보 수정과 같은 행을 잠그지 않도록 따로 둡니다.
- **starlight_history (원장)**: 잔액만 저장하면 "왜 이 금액인지" 추적할 수 없습니다. 모든 지급/차감을 한 줄씩 남겨 나중에 잔액을 다시 계산하거나 버그를 찾을 수 있게 합니다.
- **attendance의 UNIQUE(member_id, attend_date)**: 같은 사람이 같은 날 두 번 출석 버튼을 눌러도 DB가 두 번째 INSERT를 거절합니다. 코드로 "이미 출석했나?"를 먼저 SELECT 하는 방식은 두 요청이 동시에 들어오면 둘 다 통과할 수 있어서 위험합니다.
- **bubble.dream_id UNIQUE**: 꿈 하나는 방울 하나로만 진열됩니다.
- **bubble.status + 조건부 UPDATE**: "한 방울은 한 사람만" 규칙을 `WHERE status = 'ON_SALE'` 조건으로 보장합니다. 동시에 두 명이 사도 DB가 한 명의 UPDATE만 성공시킵니다.
- **purchase.bubble_id UNIQUE (제안)**: 판매 완료된 방울마다 별도 구매 ID를 하나만 발급합니다. 방울 판매 완료·구매 기록·두 지갑의 별빛 이동은 같은 트랜잭션입니다. 기존 별빛 원장의 구매/판매 `reference_id`는 계속 `bubble.id`를 가리킵니다.
- **review.bubble_id UNIQUE**: 방울당 후기는 하나라서 후기 보상(+10, +10)이 두 번 나가지 않습니다.
- **wallet.balance CHECK >= 0**: 코드 실수로 잔액이 음수가 되는 것을 DB가 마지막으로 막습니다.
