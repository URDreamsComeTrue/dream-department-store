# 몽상백화점 API 명세서

> 기준 화면: 팀 제공 도트 시안 HTML (저장소에 미포함)
> 대상: Java 21 + Spring 백엔드, Vue 프론트엔드
> 상태: 구현 전 계약 초안. HTML의 시연용 브라우저 저장·키워드 분류·애니메이션을 실제 서비스 계약으로 분리했다.

> **검토용 목표 계약:** 아래 경로·DTO·상태·ID는 향후 구현을 위한 제안입니다. 현재 백엔드 API를 설명하는 문서가 아닙니다. 팀 합의 후 변경 범위에 맞춰 [기획 요약](./planning-summary.md), [용어집](./glossary.md), [ERD 초안](./erd.md), `backend/src/main/resources/schema.sql`을 갱신합니다. [팀 규칙](../CLAUDE.md)과 [백엔드 규칙](../backend/CLAUDE.md)을 따릅니다.
>
> **현재 구현과 차이:** `Purchase` 테이블과 `purchaseId` 응답은 아직 구현되지 않은 정책 제안입니다. 현재 구매는 `POST /api/bubbles/{bubbleId}/purchase`, 지갑은 `GET /api/wallets/me`, 출석은 `POST /api/attendances`이며 `X-Member-Id` 헤더와 BIGINT ID를 사용합니다. 인증 전환 전에는 이 헤더가 개발용 계약입니다. 아래의 세션 인증·경매 예치 등 확장 계약은 구현되지 않았습니다. 기본 경로·ID·방울 도메인은 현재 `/api`·BIGINT·`Bubble`에 맞춥니다.

기능 ID, 화면 ID, 업무 규칙, 완료 기준은 [기능 명세서](./functional-spec.md)를 참조한다. 기존 코드 용어는 [용어집](./glossary.md)을 따릅니다. 확장 기능의 신규 용어와 필드는 팀 합의 후 용어집·ERD·스키마에 먼저 반영합니다.

## 1. 범위와 구현 원칙

| 화면 | 서버가 책임질 데이터 | Vue가 책임질 표현 |
|---|---|---|
| 첫 화면 | 공개 카테고리·NPC 메타데이터 | 도트 배경, 낮/밤 전환, NPC 대사 |
| 오늘의 꿈 | 분류 결과, 꿈 원문, 저장 상태 | 입력 폼, 결과 전환 |
| 진열장·꿈병 | 판매 목록, 구매, 구매 내역 | 방울·꿈병 애니메이션, 봉인 긁기 |
| 꿈 벽난로 | 저장된 흉몽 목록, 태우기 확정 | 쪽지 이동과 불꽃 애니메이션, 임시 쪽지 |
| 특별관 | AI 감정 등급, 경매, 입찰 | 등급 방울, 입찰 폼 |
| 마이페이지 | 닉네임, 아바타 설정, NPC, 꿈 목록, 효과·별자리 | 캐릭터 렌더링, 탭, 별자리 SVG |
| 별빛 수첩 | 잔액·거래 내역, 출석, 미니게임 보상 | 달력, 30초 낙하 게임 |

HTML의 `localStorage` 계정·포인트·경매 상태는 서버 DB로 이전한다. 프론트가 보낸 포인트 잔액, AI 점수, 등급, 출석 날짜, 게임 보상액은 신뢰하지 않는다. 꿈 내용은 소유자와 구매자만 볼 수 있다. 공개 목록에는 원문과 풀이를 포함하지 않는다.

### 공통 규약

- 기본 경로: `/api`, JSON UTF-8, 금액 단위: 정수 `별빛`.
- 시간은 ISO 8601 UTC로 전송한다. 출석·일일 게임 한도는 `Asia/Seoul` 날짜로 계산한다.
- ID는 기존 DB와 같은 BIGINT 정수. 목록은 `page`(0부터), `size`(기본 20, 최대 100)와 `sort`를 사용한다.
- 인증이 필요한 API는 HttpOnly·Secure·SameSite 쿠키 기반 세션을 권장한다. Vue는 `credentials: 'include'`로 호출한다. 상태 변경 요청에는 CSRF 방어를 적용한다. OAuth도 최종적으로 같은 세션을 발급한다.
- 변경 요청의 중복 실행을 막기 위해 구매·입찰·보상·태우기·경매 등록에는 `Idempotency-Key` 헤더를 요구한다. 동일 키·동일 요청은 기존 결과를 반환한다.
- 성공 응답은 리소스 JSON을 그대로 반환하고, 삭제는 `204 No Content`로 통일한다. 오류는 아래 형식을 사용한다.

```json
{
  "code": "INSUFFICIENT_STARLIGHT",
  "message": "별빛이 부족합니다.",
  "details": {},
  "traceId": "7f0c..."
}
```

공통 상태 코드: `400` 형식 오류, `401` 로그인 필요, `403` 권한 없음, `404` 없음 또는 접근 불가, `409` 상태 충돌·중복, `422` 규칙 위반, `429` 요청 제한, `500` 내부 오류. 사용자의 꿈·계정 존재 여부를 노출하지 않도록 타인 리소스는 `404`로 응답한다.

## 2. 핵심 데이터 모델

| 모델 | 주요 필드 | 제약 |
|---|---|---|
| Member | id, email, nickname, passwordHash, guideNpc, createdAt | 현행 `member` 기준. `loginId`·OAuth `provider`는 인증 정책 확정 후 추가 |
| CharacterLook (제안) | memberId, avatarGender, hair, hairColor, skinTone, eyeColor, outfit, accessory, displayMode, selectedConstellationId | 현행 `member_character` 및 프로필 API 미구현. enum은 카탈로그 계약 확정 후 결정 |
| Dream | id, memberId, content, fortune, status, createdAt | 현행 `dream` 기준. `emotions`·`details`·분류 근거는 입력/응답용 제안이며 저장하려면 ERD 변경 필요 |
| Bubble | id, dreamId, sellerId, buyerId, tag, color, price, messageToBuyer, status, createdAt, soldAt | 현행 `bubble` 기준. `ON_SALE`/`SOLD`; 꿈당 방울 1개. 공개 제목·분위기·소원 문구와 회수 상태는 미구현 제안 |
| Purchase (제안) | id, bubbleId, buyerId, sellerId, paidAmount, purchasedAt | 정가 구매 완료 시 생성. `bubbleId` 유일; 구매자 차감·판매자 지급·방울 `SOLD`와 한 트랜잭션. 경매 구매와의 통합은 경매 설계 때 결정 |
| Review | id, bubbleId, buyerId, content, createdAt | 현행 `review` 기준. 반응·수정·삭제 상태는 추가 설계 필요; 방울당 1개 |
| Auction | id, dreamId, sellerId, title, score, grade, startingBid, currentBid, bidCount, winnerId, durationDays, status, startsAt, endsAt, settledAt | `ACTIVE`/`SOLD`/`UNSOLD`/`CANCELLED`; 기간 1·3·5일 |
| Bid | id, auctionId, bidderId, amount, holdStatus, createdAt | amount는 **총 입찰가**, 직전가 +10 이상; 최고 입찰액 예치 |
| StarlightHistory | id, memberId, amount, reason, referenceId, createdAt | 현행 원장 기준. 잔액 변경은 원장과 함께 한 트랜잭션 |
| Attendance | id, memberId, attendDate, createdAt | 현행 `(member_id, attend_date)` 유일. 연속 일수·보상액은 계산값 또는 추가 설계 |
| GameSession | id, memberId, startedAt, expiresAt, status, score, awardedAmount | 서울 날짜 기준 하루 최대 3회 완료 |
| ConstellationStar | id, memberId, dreamId, tag, isSeed | 길몽 방울 판매 등록 시 생성. 시드 데이터는 데모 계정 전용 |
| ActiveDreamEffect (제안) | memberId, purchaseId, tag, activatedAt, expiresAt | 구매한 길몽만 적용; 24시간 |

### 상태 흐름

```text
꿈 입력 → 분류
  길몽: KEPT → 봉인(SEALED) + 판매 방울 등록(ON_SALE) / 경매는 추가 설계
  흉몽: 분류 결과만 화면에 표시 → 저장 선택 시 KEPT / 바로 태우면 화면에서만 소멸
  보관된 흉몽: KEPT → BURNED

판매 방울: ON_SALE → SOLD (회수 상태는 미정)
경매: ACTIVE → SOLD(낙찰) / UNSOLD(무입찰) / CANCELLED(무입찰 조기 취소)
```

길몽 분류 직후 자동 저장한다는 흐름은 제안이다. 흉몽은 **분류만으로 서버 DB에 저장하지 않는다.** 사용자가 보관을 고르면 그때 저장하고, 바로 태우면 Vue 메모리의 입력 내용을 지우며 벽난로 연출만 한다. 따라서 `PENDING_DECISION`이라는 DB 상태와 자동 만료 작업은 없다. 별은 길몽을 판매 방울로 등록할 때 생성하고 방울의 `tag`를 사용한다. 판매 전에는 별이 생성되지 않으며 등록만으로 별빛을 지급하지 않는다. 방울 태그 수정 시 연결된 별자리 표시도 함께 갱신하며, 판매·경매·구매에 묶인 꿈은 원문 변경/삭제를 제한한다.

## 3. 인증·회원

| 메서드·경로 | 인증 | 요청 | 응답·규칙 |
|---|---|---|---|
| `POST /auth/email-verifications` | 없음 | `{ "email", "purpose": "SIGNUP|RECOVER_ID|RESET_PASSWORD" }` | `202`; 6자리 코드 메일 발송, 10분 만료, 재발송 제한 |
| `POST /auth/email-verifications/confirm` | 없음 | `{ "email", "purpose", "code" }` | `200 { "verificationToken", "expiresAt" }`; 토큰은 목적별 1회 사용 |
| `POST /auth/signup` | 없음 | `{ "loginId", "email", "nickname", "password", "verificationToken" }` | `201 { "user", "profile" }` + 세션 쿠키 |
| `POST /auth/login` | 없음 | `{ "loginIdOrEmail", "password" }` | `200 { "user", "profile" }` + 세션 쿠키 |
| `POST /auth/logout` | 필요 | 없음 | `204`; 서버 세션 무효화 |
| `GET /auth/me` | 필요 | 없음 | `200 { "user", "profile" }` |
| `POST /auth/recover-id` | 없음 | `{ "verificationToken" }` | `200 { "maskedLoginId" }`; 이메일 인증 후 조회 |
| `POST /auth/password-reset` | 없음 | `{ "loginId", "newPassword", "verificationToken" }` | `204`; 기존 세션 무효화 |
| `DELETE /me/account` | 필요 | 본인 확인 정보(구현 정책에 따라 재인증) | `204`; 계정 비활성화·세션 종료. 데이터 보존/익명화 정책 확정 후 제공 |
| `GET /auth/oauth2/{provider}/start` | 없음 | provider=`google|kakao|naver` | `302` 제공자 인증 페이지로 이동 |
| `GET /auth/oauth2/{provider}/callback` | 없음 | 제공자 code/state | 서버 처리 후 Vue 복귀 URL로 `302` |

가입 검증: 아이디 `[A-Za-z0-9_]{4,16}`, 닉네임 2~16자, 비밀번호 최소 8자, 이메일 형식·중복 검사. 회원가입 인증번호를 화면에 표시하는 HTML 방식과 브라우저 비밀번호 해시는 실제 서비스에서 사용하지 않는다. OAuth 연결, 계정 통합, 탈퇴 정책은 별도 결정이 필요하다.

## 4. 공개 설정·프로필

| 메서드·경로 | 인증 | 요청 | 응답·규칙 |
|---|---|---|---|
| `GET /catalog` | 없음 | 없음 | 기운 6종, 각 색상·기본 문구, NPC 목록, 아바타 선택값, 판매 가격·보상 규칙 |
| `GET /me/profile` | 필요 | 없음 | 프로필, 닉네임, 별빛 잔액, 적용 중 효과, 선택 별자리 |
| `PATCH /me/nickname` | 필요 | `{ "nickname" }` | `200 { "nickname" }` |
| `PATCH /me/profile` | 필요 | 변경할 아바타 항목·`npcId`·`displayMode`만 포함 | `200 Profile`; 허용 enum 검증 |
| `PUT /me/constellation-selection` | 필요 | `{ "constellationId": "BIGINT|null" }` | `200`; 본인이 완성한 별자리만 선택 |
| `GET /me/constellations` | 필요 | 없음 | 별 목록·태그별 `starCount`·`completed`·선택 ID |

방울 태그 후보는 HTML의 `합격 응원`, `새출발`, `인연`, `풍요`, `건강`, `태몽`이다. 목록·색 매핑은 현재 미정이므로 카탈로그 확정 전에는 고정 enum으로 취급하지 않는다. 같은 기운의 별 3개가 모이면 완성된 별자리로 표시한다. 선택한 별자리는 **마이페이지 캐릭터 배경에만** 적용한다. 낮/밤 `displayMode`와 NPC 선택은 사용자가 로그인 상태로 다시 들어와도 유지한다. NPC 대사·도트 이미지 자산은 우선 Vue 정적 자산으로 두고, `npcId`와 표시 이름만 API에서 관리할 수 있다.

```jsonc
// PATCH /me/profile
{ "avatarGender": "FEMALE", "hair": "LONG", "hairColor": "BROWN", "outfit": "PINK", "accessory": "BOW", "npcId": "luna", "displayMode": "NIGHT" }
```

## 5. 꿈 접수·보관·벽난로

| 메서드·경로 | 인증 | 요청 | 응답·규칙 |
|---|---|---|---|
| `POST /dreams/classifications` | 필요 | `{ "content", "emotions", "details"? }` | `200 DreamClassification`; 충분한 내용이면 `GOOD` 자동 저장, `BAD`는 저장 없이 분류 결과·서명된 `classificationToken` 반환 |
| `POST /me/dreams` | 필요 | `{ "content", "emotions", "details"?, "classificationToken" }` | `201 Dream`; 본인 흉몽 분류 결과가 유효할 때만 `KEPT`로 저장 |
| `GET /me/dreams?fortune=GOOD|BAD&status=KEPT&page=0&size=20` | 필요 | 필터·페이지 | 저장된 본인 꿈 목록 |
| `GET /me/dreams/{dreamId}` | 필요 | 없음 | 원문·분류 근거·상태; 본인만 |
| `PATCH /me/dreams/{dreamId}` | 필요 | `{ "content" }` | `200 Dream`; 보관 중인 꿈 원문만 수정. 태그는 방울 등록·수정 API에서 관리 |
| `DELETE /me/dreams/{dreamId}` | 필요 | 없음 | `204`; 보관 중인 꿈만 삭제 |
| `POST /me/dreams/{dreamId}/burn` | 필요 | 없음 | `200 { "dreamId", "status":"BURNED" }`; 보관 중인 흉몽만 `dream.status` 변경. 본문은 DB에 유지하되 일반 보관 목록·상세에서는 제외 |

```jsonc
// POST /dreams/classifications 응답 예시: 길몽
{
  "dreamId": 101,
  "fortune": "GOOD",
  "recommendedTag": "인연",
  "status": "KEPT",
  "classification": {
    "source": "RULE_BASED",
    "modelVersion": "rules-1",
    "summary": "따뜻한 만남의 상징이 나타났어요."
  },
  "allowedActions": ["KEEP", "LIST_FOR_SALE", "CREATE_AUCTION"]
}
```

### 상세 꿈 입력 및 AI 분류 계약

```json
{
  "content": "낯선 숲길을 걷다가 ... 마지막에는 창문 밖으로 아침빛이 보였어요.",
  "emotions": ["두려움", "안도감"],
  "details": {
    "place": "낯선 숲",
    "people": "얼굴이 기억나지 않는 안내인",
    "ending": "아침빛을 보고 마음이 편해짐"
  }
}
```

- 원문 `content`는 **80~3,000자**로 제안한다. 꿈의 시작→중간 장면→마지막 장면, 등장인물/장소, 기억나는 물건·색·소리, 그때의 감정을 적도록 Vue가 단계별 힌트를 제공한다. `emotions`는 1~3개 필수, `details` 하위 항목은 선택이다. 기억나지 않는 항목을 억지로 채우게 하지 않는다. 입력 중 자동 임시 저장은 우선 브라우저 세션에만 두고 서버 전송 전 동의를 받는다.
- 내용이 모호해 분류 근거가 부족하면 `422 NEEDS_MORE_DETAIL`과 `missingDetails`(예: `ENDING`, `EMOTION`)를 반환한다. Vue는 원문을 유지하고 보충 질문을 보여준다. AI 장애·시간 초과는 `503 CLASSIFICATION_UNAVAILABLE`로 처리하고 재시도 안내를 보여준다. **임의로 길몽/흉몽을 정하지 않는다.** 별도 DB 상태 `UNCLASSIFIED`는 만들지 않는다.
- 흉몽 분류 응답에는 `dreamId`가 없다. `classificationToken`은 사용자 ID·원문 해시·분류 종류·만료 시각을 서명한 짧은 토큰으로, 원문 자체는 포함하지 않는다. 보관 요청 시 원문/토큰을 검증해 저장한다. 바로 태우면 토큰과 원문을 Vue 상태에서 폐기한다. 저장된 흉몽만 `burn` API를 호출한다.
- HTML은 키워드 정규식으로 분류하는 시연이다. 실제 AI 연결 시 `source=AI`와 `modelVersion`을 반환하고, 꿈 풀이/분류를 미래 예측이나 의료·심리 진단처럼 표현하지 않는다. 정확한 모델·호출 비용 한도·풀이 생성 방식은 별도 결정 항목이다. 서버는 입력 길이 제한·호출 빈도 제한·중복 요청 방지·원문 로그 제외를 기본 적용한다.

## 6. 길몽 판매·구매·후기

| 메서드·경로 | 인증 | 요청 | 응답·규칙 |
|---|---|---|---|
| `POST /bubbles` | 필요 | `{ "dreamId", "tag", "messageToBuyer"? }` | `201 Bubble`; 본인 길몽·미등록 상태만, 가격은 서버 고정 30 |
| `GET /bubbles?tag=인연&page=0&size=20` | 공개 | 필터·페이지 | 공개 제목, 기운, 분위기, 소원 문구, 가격, 상태. **원문·풀이 제외** |
| `GET /bubbles/{bubbleId}` | 공개 | 없음 | 구매 전 공개 정보만 |
| `PATCH /bubbles/{bubbleId}` | 필요 | `{ "tag"?, "messageToBuyer"? }` | `200 Bubble`; 판매자·미판매 `ON_SALE`만. 원문·가격 수정 불가 |
| `DELETE /bubbles/{bubbleId}` | 필요 | 없음 | `204`; 판매자만, 미판매 등록만 회수. 현행 스키마에 회수 상태가 없어 구현 전 설계 필요 |
| `POST /bubbles/{bubbleId}/purchase` | 필요 | 요청 본문 없음 (구매자 메시지는 확장 제안) | 제안 응답 `200 { purchaseId, bubbleId, price, balance }`; 현재 응답은 `{ bubbleId, price, balance }`. 구매자 -30, 판매자 +30별빛은 판매가 성사될 때 지급. 방울 상태·구매 기록·두 지갑 원장은 한 트랜잭션; 본인·중복 구매 금지 |
| `GET /me/purchases?page=0&size=20` | 필요 | 페이지 | 본인의 구매 기록·방울 태그·효과 상태 (추가 API 제안) |
| `GET /me/purchases/{purchaseId}` | 필요 | 없음 | 구매자만 원문·풀이·판매자 메시지 열람 (추가 API 제안) |
| `POST /me/purchases/{purchaseId}/activate` | 필요 | 없음 | `200 { "tag", "activatedAt", "expiresAt" }`; 24시간 효과 (추가 API 제안) |
| `POST /me/purchases/{purchaseId}/review` | 필요 | `{ "reaction":"LIKE|HELPFUL", "message"?:"..." }` | `201 Review`; 구매당 1회, 구매자·판매자 각 +10 (추가 API 제안) |
| `GET /me/reviews?page=0&size=20` | 필요 | 페이지 | 본인이 작성한 후기 목록. 삭제된 후기 제외 |
| `GET /me/reviews/{reviewId}` | 필요 | 없음 | 작성자 본인 후기 상세 |
| `PATCH /me/reviews/{reviewId}` | 필요 | `{ "reaction"?, "message"? }` | `200 Review`; 작성자·활성 후기만, 보상 재지급 없음 |
| `DELETE /me/reviews/{reviewId}` | 필요 | 없음 | `204`; 작성자만, `DELETED` 처리. 재작성·보상 재지급 금지 |
| `GET /me/sales?page=0&size=20` | 필요 | 페이지 | 내가 맡긴 방울의 상태·구매·후기·구매자 메시지 |

후기 API가 `purchaseId`로 구매 권한을 확인하고 기존 `review.bubble_id`에는 해당 구매의 `bubbleId`를 저장하는 방식은 제안이다. 후기 테이블의 외래 키 변경 여부는 구현 전에 결정한다.

```jsonc
// Purchase 도입 후 구매 응답 예시 (현재 구현 아님)
{
  "purchaseId": 201,
  "bubbleId": 301,
  "price": 30,
  "balance": 470
}
```

구매자는 꿈 원문과 풀이를 봉인 긁기 또는 바로 열기 UI로 확인한다. 긁기 여부는 서버 상태가 아니므로 별도 API가 없다. 정가 판매 대금 30별빛은 **방울이 실제 판매될 때** 판매자에게 지급한다. 판매 등록만으로는 지급하지 않는다. 판매자에게 전액 지급하는 정산 규칙은 이번 기획 결정이다. 구현 시 구매자 차감·판매자 지급·방울 `SOLD` 전환·`Purchase` 생성을 하나의 DB 트랜잭션으로 처리한다. 도입 후 정가 구매 건은 `purchase.id`로 식별한다. `bubble.buyer_id`와 `sold_at`도 갱신하며, 기존 별빛 원장의 구매/판매 `reference_id`는 호환성을 위해 계속 `bubble.id`를 기록한다. 구매자 메시지(구매 시 판매자에게 남기는 말, 미구현 제안)와 후기 `message`(후기 시 판매자에게 남기는 말)는 각각 선택 입력이다. HTML의 감사 한마디 기능을 유지한다면 `POST /me/purchases/{purchaseId}/thanks`를 추가하고 60자·1회로 제한한다. 현재 화면의 후기 보상은 구매자와 판매자 모두 +10이므로 두 지갑 원장 입력을 한 트랜잭션에서 처리한다. 후기 수정·삭제로 보상을 다시 지급하지 않으며, 삭제한 구매 건에는 재작성도 허용하지 않는다. 활성 꿈 효과는 계정당 한 번에 하나만 표시하며 새 효과 적용 시 이전 효과를 교체한다.

## 7. 특별관 경매

| 메서드·경로 | 인증 | 요청 | 응답·규칙 |
|---|---|---|---|
| `POST /auctions/appraisals` | 필요 | `{ "dreamId" }` | `200 { "score", "grade", "modelVersion", "reasonSummary" }`; 본인 길몽만 |
| `POST /auctions` | 필요 | `{ "dreamId", "appraisalId", "durationDays": 1 }` | `201 Auction`; 판매자가 `1|3|5`일 중 선택. 서버가 `startsAt`, `endsAt` 계산 |
| `GET /auctions?status=ACTIVE&page=0&size=20` | 공개 | 상태·페이지 | 제목, 기운, 점수, 1~5성급, 현재가, 입찰 수, 종료 시각. 원문 제외 |
| `GET /auctions/{auctionId}` | 공개 | 없음 | 경매 상세·현재가·최소 허용 입찰가 |
| `POST /auctions/{auctionId}/cancel` | 필요 | 없음 | `200 { "status":"CANCELLED" }`; 판매자·활성·입찰 0건만 |
| `POST /auctions/{auctionId}/bids` | 필요 | `{ "amount": 250 }` | `201 { "bidId", "amount", "currentBid", "bidCount", "heldAmount", "availableBalanceAfter" }`; `amount`는 **총 입찰가**, 입찰자 별빛 예치 |
| `GET /me/auctions` | 필요 | 페이지 | 내가 올린 경매 |
| `GET /me/bids` | 필요 | 페이지 | 내 입찰 내역·최고 입찰 여부 |

입찰 검증: 활성 경매이고 현재 시각이 `endsAt` 이전, 판매자 본인 입찰 금지, 정수 `amount >= currentBid + 10`, 상한 10,000,000 별빛. 입찰 가능 잔액이 총 입찰가 이상이어야 한다. 경쟁 입찰은 DB 행 잠금 또는 낙관적 버전으로 직렬화하고, 뒤늦은 입찰에는 `409 BID_TOO_LOW`와 갱신된 `currentBid`, `minimumBid`를 반환한다. 클라이언트 입력 옆에는 `별빛`만 표시한다.

### 경매 종료·예치·정산

1. 판매자는 등록 시 `durationDays=1|3|5`를 선택한다. 종료 시각은 `startsAt + durationDays × 24시간`으로 고정하고 등록 후 연장/수정하지 않는다.
2. 입찰 시 **총 입찰가 전액**을 입찰자의 사용 가능 별빛에서 예치 잔액으로 옮긴다. 현재 최고 입찰자는 다시 입찰할 수 없다. 다른 사람이 최고가가 되면 이전 최고 입찰자의 예치금은 즉시 사용 가능 잔액으로 돌아간다. 입찰 이력 자체는 남는다.
3. 종료 시 최고 유효 입찰자가 1명 이상이면 그 사람을 낙찰자로 확정한다. 최고 입찰자의 예치금을 차감 확정하고 **낙찰 금액 전액을 판매자에게 지급**한다. 낙찰자에게 구매 기록을 만들고 꿈 원문 열람·꿈 효과 적용 권한을 준다. 경매 구매 기록의 `Purchase` 통합 여부는 경매 설계 때 확정한다. 플랫폼 수수료는 초기 정책에서 0이다.
4. 입찰자가 없으면 `UNSOLD`로 종료한다. 꿈은 판매자 보관함에 그대로 남아 판매자에게 돌아가며, 경매 등록 상태만 해제된다. 입찰 0건일 때 판매자가 조기 취소해도 같은 방식이다. 입찰이 생긴 뒤에는 판매자가 취소할 수 없다.
5. 경매 종료 작업은 서버 스케줄러가 실행하되, 경매 조회/입찰 시에도 종료 시각을 확인한다. 종료·지급·구매 권한 부여는 한 번만 실행되는 DB 트랜잭션으로 처리한다. 작업 재시도에도 이중 정산하지 않는다. 종료 직전 동시 입찰은 DB 직렬화 순서와 서버 시각으로 판정한다.

별빛 응답에는 `availableBalance`와 `heldBalance`를 구분한다. 예치한 별빛은 다른 꿈 구매에 사용할 수 없다. HTML은 아직 입찰 예치·종료·정산을 시연하지 않으므로 Vue 이식 때 위 정책을 구현해야 한다.

HTML의 감정 점수는 꿈 길이와 긍정 키워드를 이용한 시연값이다. 등급 경계는 `90+ → 5`, `80+ → 4`, `70+ → 3`, `60+ → 2`, 그 미만 `1`이다. 실제 AI 감정으로 교체할 때 모델 버전·점수 계산 정책을 서버에 보관한다.

## 8. 별빛·출석·미니게임

| 메서드·경로 | 인증 | 요청 | 응답·규칙 |
|---|---|---|---|
| `GET /wallets/me` | 필요 | 없음 | 현행 `{ "balance" }`; 예치 잔액·출석/게임 요약은 확장 제안 |
| `GET /me/starlight/transactions?page=0&size=20` | 필요 | 페이지 | 증감액·사유·시각·잔액 |
| `GET /attendances?month=2026-12` (제안) | 필요 | 연월 | 출석 날짜 배열, 오늘 상태, 연속 일수 |
| `POST /attendances` | 필요 | 없음 | 현행 `201 AttendanceResponse`; 연속 보상·상세 필드는 확장 제안 |
| `POST /me/minigames/star-catcher/sessions` | 필요 | 없음 | `201 { "sessionId", "startedAt", "expiresAt", "seed", "remainingPlays" }` |
| `POST /me/minigames/star-catcher/sessions/{sessionId}/finish` | 필요 | `{ "catchEvents": [{ "objectId", "caughtAtMs", "basketX" }] }` | `200 { "caughtStars", "awardedAmount", "balanceAfter", "remainingPlays" }` |

출석은 서울 날짜 기준 하루 1회 +10, **3일째 +20**, **7일째와 이후 7의 배수 일차 +50**을 추가 지급한다. 중복 호출은 `409 ALREADY_CHECKED_IN` 또는 동일 멱등 키일 때 기존 결과를 반환한다. `(member_id, attend_date)` 유일 제약과 포인트 원장 트랜잭션으로 중복 지급을 막는다.

미니게임은 30초, 서울 날짜 기준 하루 최대 3회 완료, 별빛 1개당 +1, 판당 최대 +20이다. 쓰레기·불은 보상을 주지 않는다. 세션 `seed`로 서버가 낙하 물체 종류·위치·시각을 재현하고 `catchEvents`의 대상·시간·바구니 좌표·속도 범위를 검증한다. 프론트가 보낸 `caughtStars`나 보상액은 사용하지 않는다. 제한 횟수는 완료 시점에 차감하며 중간 이탈·만료 세션은 보상 없이 종료한다. **브라우저 미니게임의 완전한 부정행위 방지는 어렵기 때문에** 상한·속도 검증·요청 제한을 함께 적용한다. 체험 계정용 최근 7일 출석·경매·별자리 시드는 개발/데모 데이터로만 넣고 일반 가입자에게 지급하지 않는다.

## 9. Vue 호출 흐름 예시

1. 로그인 후 `GET /auth/me`, `GET /catalog`, `GET /wallets/me`로 헤더·프로필 초기화.
2. 상세한 꿈과 감정을 제출 → `POST /dreams/classifications`. `GOOD`이면 저장된 꿈 ID로 마이페이지 연결; 판매 방울 등록은 `POST /bubbles`(이때 별 생성, 별빛 지급 없음), 경매는 감정 후 `POST /auctions`. `BAD`이면 Vue가 원문을 유지하다가 보관 선택 시 `POST /me/dreams`, 바로 태우면 서버 저장 없이 로컬 연출 후 입력을 폐기한다.
3. 방울 진열장 → `GET /bubbles`; 구매 버튼 → `POST /bubbles/{id}/purchase`; 성공 후 구매 내역·지갑 갱신, Vue에서 배달·봉인 긁기 연출.
4. 특별관 → `GET /auctions`; 총 입찰가 제출 → `POST /auctions/{id}/bids`; 충돌 시 서버의 최신 현재가로 폼 갱신.
5. 별빛 수첩 → 달력/잔액 조회; 출석 또는 게임 완료 응답의 `balanceAfter`로 헤더 즉시 갱신.

Vue Router 예시 경로: `/`, `/dreams/new`, `/shelf`, `/fireplace`, `/auctions`, `/starlight`, `/me` 및 마이페이지 내부 탭. 인증 가드는 미로그인 시 잠금 화면과 로그인 모달을 보여주되, 서버도 모든 개인 API의 접근을 독립적으로 검사한다.

## 10. Spring 구현 메모와 미결정 항목

- Spring Controller → Service → MyBatis Mapper로 분리하고, 요청/응답은 Java 21 `record` DTO를 사용할 수 있다. 입력 검증은 Bean Validation, 인증·인가와 세션은 Spring Security, DB 갱신은 `@Transactional`로 처리한다.
- 포인트 잔액은 사용 가능/예치 잔액과 `StarlightHistory` 원장을 기준으로 관리하고, 정가 구매·경매 입찰/정산·후기·출석·게임 보상은 비즈니스 상태 변경과 같은 DB 트랜잭션에 넣는다.
- 판매 목록 구매는 목록 행 잠금과 상태 검증으로 한 방울이 한 사람에게만 팔리게 한다. 경매 입찰도 경쟁 상태를 서버에서 해결한다.
- 꿈 원문·이메일·후기 메시지에는 접근 제어와 로그 마스킹을 적용한다. 공개 응답 DTO에는 원문 필드를 아예 두지 않는다.
- 일반 CRUD의 삭제 의미는 리소스별로 다르다. 보관 꿈의 일반 삭제 정책은 별도 결정한다. 흉몽 태우기는 `BURNED`로 상태만 변경하고 본문을 유지한다. 판매 등록·후기·경매는 거래 이력 때문에 상태만 취소/삭제로 변경한다. 구매·입찰·별빛 원장은 수정·삭제 API를 제공하지 않는다. 세부 매트릭스는 기능 명세서 4장을 참조한다.
- 분류·감정 AI가 느리면 동기 응답 대신 작업 ID와 `202 Accepted`/상태 조회 API로 전환할 수 있다. 이는 구현 방식 결정 후 계약을 확정한다.
- **아직 확정 필요:** 꿈 풀이 생성 방식과 AI 모델·호출 비용 상한, OAuth 계정 연결, 탈퇴 후 꿈·구매·후기 보존 기간. HTML만으로는 이 정책이 정해지지 않는다. 입력 길이·부족 정보 응답은 5장에 구현 제안으로 적었다.
- **HTML 확인 사항:** Google·Kakao·Naver 버튼은 연결 전 안내만 보여준다. 경매 화면의 설명에는 아직 “더할 별빛”이라고 쓰여 있지만 실제 폼과 검증은 **총 입찰가** 기준이다. 체험 계정 ID는 `__mongsang_demo__`인데 최근 7일 출석 시드 조건은 `demo-` 접두사여서, 현재 HTML에서는 그 시드가 적용되지 않는다. API·데모 데이터 구현 시 이 차이를 바로잡는다.
