# 꿈백화점 API 명세서

> 기준 화면: `꿈백화점_1221.html` (2026-12-21, 1차 초안에 회원 탈퇴 추가, 저장소에 미포함)
> 대상: Java 21 + Spring Boot 백엔드, Vue 프론트엔드
> 상태: **계약 초안이자 구현 기준.** 각 절의 "구현됨" 표시가 있는 API는 백엔드에 만들어져 있습니다. 기능 ID(Fxx)와 업무 규칙(BRxx)은 [기능 명세서](./functional-spec.md), 테이블은 [ERD 초안](./erd.md), 용어는 [용어집](./glossary.md)을 따릅니다. "정책 N"은 [기획 요약의 "정해야 할 정책"](./planning-summary.md#정해야-할-정책-기획-확인-필요) 번호입니다.
> 범위: 체험 계정은 실제 서비스에서 쓰지 않습니다 (2026-12-21 결정). 특별관(경매)은 2026-12-22에 넣기로 해서 5-1절에 있습니다.

## 1. 서버와 화면의 역할 나누기

| 화면 | 서버가 책임질 것 | Vue가 책임질 것 |
|---|---|---|
| 첫 화면 | 없음 | 소개 문구, NPC 상황 메뉴, 이용 규칙 (정적) |
| 오늘의 꿈 | AI 분류, 풀이, 보관 | 입력 폼, 결과 카드, 로그인 후 입력 이어 쓰기 |
| 방울 진열장 | 판매 목록, 구매, 맡기기 | 방울 그림, 배달 연출, 봉인 긁기 |
| 특별관 | 경매 목록, 올리기, 입찰, 자동 마감 | 별 등급 꾸밈, 남은 시간 표시 |
| 꿈 벽난로 | 로그인 회원의 쪽지 저장, 삭제 | 쪽지 날아가는 연출, 비로그인 쪽지 |
| 마이페이지 | 보관함, 데려온 꿈, 효과, 별, 프로필 | 캐릭터 그림, 꿈병, 별자리 SVG |
| 별빛 수첩 | 잔액, 내역, 출석, 미니게임 보상 | 달력, 30초 게임 |

태그 6종의 이름, 색, 소원 문구, 상황 메뉴, NPC 대사는 기획이 바뀔 수 있는 상수라서 프론트(`frontend/src/constants/`)와 백엔드(정책 상수 클래스)에 각각 한 곳씩 둡니다. 서버는 태그 이름만 enum으로 검증합니다.

프론트가 보낸 잔액, 가격, 분류 결과, 출석 날짜, 게임 보상액은 믿지 않습니다. 서버가 계산합니다.

## 2. 공통 규약

- 기본 경로 `/api`, JSON UTF-8, 금액 단위는 정수 별빛.
- ID는 BIGINT 숫자. 시간은 ISO 8601에 서울 오프셋을 붙여 보냅니다(예: `2026-12-21T09:00:00+09:00`). 출석, 미니게임 날짜는 `Asia/Seoul` 기준.
- 목록은 `page`(0부터), `size`(기본 20, 최대 100).
- 로그인: Controller는 `@LoginMember long memberId` 파라미터로 요청한 회원을 받습니다. 회원을 알아내는 코드는 `common.web.LoginMemberArgumentResolver` 한 곳에만 있고, 로그인 세션(`common.web.LoginSession`, 쿠키 `MONGSANG_SESSION`, HttpOnly, SameSite=Lax)에서 회원 id를 읽습니다. 소셜 로그인도 같은 세션을 발급합니다. 비로그인도 쓰는 API는 `@LoginMember(required = false) Long memberId`로 받습니다. (예전 개발용 `X-Member-Id` 헤더는 없앴습니다) 프론트는 같은 출처(Vite 개발 서버 proxy `/api`)로 부르면 쿠키가 그대로 오갑니다.
- 오류 응답은 현재 `GlobalExceptionHandler` 형식을 씁니다.

```json
{ "code": "B002", "message": "별빛이 부족합니다." }
```

| HTTP | 뜻 |
|---|---|
| 400 | 입력 형식 오류 |
| 401 | 로그인 필요 |
| 404 | 없음, 또는 남의 리소스 (존재 여부를 숨기기 위해 403 대신 404) |
| 409 | 상태 충돌 (이미 팔림, 이미 출석, 이미 진열 중 등) |
| 422 | 규칙 위반 (별빛 부족, 잔잔한 꿈 판매 시도 등) |
| 429 | 오늘 분류 횟수를 다 씀, 또는 서비스 전체 상한 도달 |
| 503 | AI 분류 실패, 시간 초과 (다시 시도 안내) |

## 3. 인증과 회원 (F02~F08)

이메일 인증과 회원 탈퇴를 넣기로 했습니다(2026-12-21). 메일은 Spring Mail로 보내고, 메일 계정 비밀번호는 환경 변수로만 넣습니다.

| 메서드, 경로 | 로그인 | 요청 | 응답, 규칙 |
|---|---|---|---|
| `POST /auth/email-verifications` | X | `{ "email", "purpose": "SIGNUP" \| "RECOVER" }` | `202` (구현됨). 6자리 인증번호 메일 발송(응답에 번호 없음, 10분 유효). 같은 이메일+까닭은 1분에 한 번(`429 A007`). `RECOVER`는 가입된 이메일만(`404 A005`). 메일을 못 보내면 `503 A008` |
| `POST /auth/email-verifications/confirm` | X | `{ "email", "purpose", "code" }` | `200 { "verificationToken" }` (구현됨, 30분 유효, 한 번 쓰면 사라짐). 틀리거나 시간이 지났거나 5번을 넘기면 `400 A003`(5번 넘기면 번호를 다시 받아야 함). 번호와 표는 DB에 SHA-256 해시로만 저장 |
| `POST /auth/signup` | X | `{ "nickname", "loginId", "email", "password", "verificationToken" }` | `201 { "member" }` (구현됨, `member`는 `GET /auth/me`와 같은 모양, 세션 발급). 아이디는 소문자로 바꿔 저장, `[a-z0-9_]{4,16}`. 닉네임 2~16자, 비밀번호 8자 이상 72바이트 이하(BCrypt 해시로 저장). 형식이 틀리면 `400 C001`, 표가 없거나 다른 이메일이면 `400 A004`, 아이디나 이메일이 겹치면 `409 A001`(UNIQUE). 표 쓰기, 회원, 지갑, 가입 선물 100 별빛을 한 트랜잭션으로 |
| `POST /auth/login` | X | `{ "loginIdOrEmail", "password" }` | `200 { "member" }` (구현됨). 예전 세션을 버리고 새 세션 발급(세션 고정 방지). 틀리면 어느 쪽이 틀렸는지 알리지 않고 `401 A002` |
| `POST /auth/logout` | O | 없음 | `204` (구현됨). 세션 삭제 |
| `GET /auth/me` | O | 없음 | `200 { "id", "loginId", "nickname", "hasPassword", "balance", "checkedInToday", "hasSellerNews", "profile", "flask" }` (구현됨). 헤더를 그리는 데 필요한 값을 한 번에. `profile`은 `GET /me/profile`과 같은 모양, `flask`는 꿈병에 쌓인 방울 기운 이름(데려온 순서, 오래된 것부터, 프론트 요청으로 추가). `hasSellerNews`는 마지막으로 소식을 읽은 뒤 내 방울이 데려가졌거나 고마운 마음을 받았으면 true |
| `POST /auth/recover-id` | X | `{ "verificationToken" }` (RECOVER 표) | `200 { "loginId" }` (구현됨). 아이디가 없는 소셜 회원이면 `404 A005` |
| `POST /auth/password-reset` | X | `{ "loginId", "newPassword", "verificationToken" }` (RECOVER 표) | `204` (구현됨). 표의 이메일과 아이디가 같은 회원이 아니면 `422 A006`(표는 되살아남) |
| `GET /auth/oauth2/{provider}/start` | X | `google` \| `kakao` \| `naver` (화면은 브라우저를 이 주소로 이동시키기만 함) | `302` 제공자 로그인 화면으로 (구현됨). 무작위 `state`를 세션에 저장. 제공자 설정(client-id/secret)이 없으면 `{base-url}/?socialError=unavailable`로 |
| `GET /auth/oauth2/{provider}/callback` | X | 제공자가 붙여 주는 `code`, `state` | `302` (구현됨). `state`가 세션 값과 같아야 진행(CSRF 방지, 한 번만). 성공하면 새 세션 발급 후 `{base-url}/`로, 실패하면 `?socialError=cancelled\|state\|failed\|unavailable`. 처음이면 회원(아이디, 비밀번호 없음), 지갑, 가입 선물 100 생성. 제공자가 확인한 이메일이 기존 회원과 같으면 그 회원에 연결(구글, 카카오. 네이버는 확인 여부를 알려 주지 않아 연결하지 않음). `social_account` UNIQUE(provider, provider_user_id)로 동시에 처음 로그인해도 회원은 하나 |
| `PATCH /me/nickname` | O | `{ "nickname" }` | `200 { "nickname" }` (구현됨). 앞뒤 공백을 빼고 2~16자 |
| `DELETE /me/account` | O | `{ "password"? }` | `204` (구현됨). 아이디/비밀번호 회원은 비밀번호 확인(틀리면 `422 A009`), 소셜 회원은 생략. 한 트랜잭션으로 아래 "회원 탈퇴 처리"를 하고 세션을 끊음. 같은 회원이 동시에 두 번 보내면 하나만 처리되고 나머지는 `401`. 입찰이 들어온 내 경매나 내가 최고 입찰자인 경매가 진행 중이면 `409 X008` |

### 회원 탈퇴 처리 (F39)

시안의 문구 그대로 "내 것은 지우고, 다른 사람에게 건넨 것은 그 사람 것으로 남긴다"가 기준입니다.

| 데이터 | 처리 |
|---|---|
| 회원, 프로필, 지갑, 별빛 내역, 출석, 미니게임 기록 | 삭제 |
| 내 꿈 보관함의 꿈 (`KEPT`) | 삭제 |
| 진열 중인 방울 (`ON_SALE`) | 진열 취소 후 꿈과 함께 삭제 |
| 입찰이 없는 내 경매 (`OPEN`) | 내린 뒤 꿈과 함께 삭제. 입찰이 걸려 있으면 탈퇴 자체를 막음 |
| 다른 사람이 데려간 내 꿈 (`GIVEN`) | 구매자가 계속 읽을 수 있게 꿈과 방울은 남기고, 판매자 연결(`dream.member_id`, `bubble.seller_id`, `purchase.seller_id`, `auction.seller_id`)만 NULL로 끊음 |
| 내가 데려온 꿈, 별, 꿈 효과 | 내 화면에서는 모두 사라짐. 판매자가 받은 사연과 고마운 마음은 판매자 소식으로 남기기 위해 `purchase.buyer_id`만 NULL로 끊고 별(`constellation_star`)은 삭제 |
| 흉몽 쪽지, 분류 횟수 기록, 이메일 인증 기록 | 삭제 |

탈퇴한 아이디와 이메일은 다시 가입할 수 있습니다.

## 4. 오늘의 꿈과 보관함 (F09~F13)

| 메서드, 경로 | 로그인 | 요청 | 응답, 규칙 |
|---|---|---|---|
| `POST /dreams/classifications` | X | `{ "content" }` | `200 { "fortune", "tag", "mood", "reading", "score", "grade", "keptDreamId", "classificationToken", "remainingToday" }`. 5~600자. AI로 분류하고 꿈은 저장하지 않음. `score`(길몽 점수 0~100)와 `grade`(특별관 별 등급 1~5)는 길몽이 아니면 `null`. 서울 날짜 한 사람 하루 3번(회원은 계정, 비회원은 쿠키), 넘으면 `429 D001`. IP당과 서비스 전체 하루 상한, 넘으면 `429 D002`. `remainingToday`는 오늘 남은 횟수(0이면 화면 잠금). 횟수는 `UNIQUE(날짜, 회원 또는 쿠키 ID, 칸 1~3)` 기록으로 세고 AI 실패 시 기록을 지움. AI 실패, 시간 초과는 `503`. 로그인 상태에서 같은 내용을 이미 보관했으면 `keptDreamId`를 채움. 길몽, 잔잔한 꿈이면 보관할 때 쓰는 `classificationToken`을 줌(흉몽은 `null`) |
| `POST /me/dreams` | O | `{ "content", "classificationToken" }` | `201 Dream`. AI를 다시 부르지 않고, 분류 때 받은 표의 서명을 확인해 그 결과 그대로 저장. 표가 위조됐거나, 내용이 다르거나, 24시간이 지났으면 `400`(다시 분류). `GOOD`, `CALM`만 저장. 같은 회원의 같은 내용이 있으면 기존 꿈을 `200`으로 반환(`UNIQUE(member_id, content_hash)`) |
| `GET /me/dreams?filter=ALL\|KEPT\|LISTED\|AUCTION\|GIVEN&page=0&size=20` | O | 필터, 페이지 | `200 { "dreams": [Dream], "page", "size", "hasNext", "counts": { "ALL", "KEPT", "LISTED", "AUCTION", "GIVEN" } }` 최신순 (구현됨). 각 카드에 `bubble`(진열 중이거나 데려간 지금 방울: `id, status, wish, messageToBuyer, fromAuction, createdAt`, 없으면 `null`), `auction`(진행 중 경매: `id, currentPrice, bidCount, endsAt`, 없으면 `null`), `news`(데려간 분 소식: `takenAt, price, buyerNote, review: { reactions, message, createdAt }`, 없으면 생략), `isNew`(읽은 뒤 데려가졌거나 고마운 마음을 받았으면 true) |
| `DELETE /me/dreams/{dreamId}` | O | 없음 | `204`. `KEPT`만. DB에서 실제 삭제 (진열 취소된 예전 방울 기록도 함께) |
| `POST /me/seller-news/seen` | O | 없음 | `204` (구현됨). 판매자 소식 읽은 시각을 `member_profile.seller_news_seen_at`에 남김. MY 옆 점과 카드의 NEW가 사라짐 |

분류 응답 예시:

```json
{
  "fortune": "GOOD",
  "tag": "합격 응원",
  "mood": "설렘",
  "reading": "꿈에 나온 열리는 문은 막혀 있던 길이 열리는 상징으로 풀이되곤 해요. 전체적으로 합격 응원의 기운이 느껴지는 꿈이에요.",
  "score": 82,
  "grade": 4,
  "keptDreamId": null,
  "classificationToken": "v2.MTc2NjI3...(생략).서명"
}
```

### 분류 결과 표 (classificationToken)

분류 결과는 DB에 저장하지 않습니다(BR01). 그런데 보관할 때는 사용자가 본 결과 그대로 저장해야 합니다. AI를 다시 부르면 같은 꿈도 결과가 달라질 수 있어서, 분류 응답에 서버만 아는 비밀 키로 서명(HMAC-SHA256)한 표를 붙여 주고, 보관할 때 꿈 내용과 함께 돌려받습니다.

- 표에는 발급 시각, 꿈 내용의 해시, 분류, 태그, 분위기, 풀이, 모델, 길몽 점수가 들어 있습니다. 꿈 내용 자체는 들어 있지 않습니다.
- 브라우저가 표의 값을 하나라도 바꾸면 서명이 맞지 않아 거절됩니다. 그래서 프론트가 보낸 분류 결과를 믿지 않는다는 원칙은 그대로 지켜집니다.
- 유효 시간은 24시간(`DreamPolicy.CLASSIFICATION_TOKEN_TTL`)입니다. 비회원이 분류한 뒤 로그인해서 보관해도 같은 표를 쓸 수 있습니다.
- 비밀 키는 환경 변수 `MONGSANG_DREAM_TOKEN_SECRET`로 넣고 커밋하지 않습니다. 비워 두면 서버가 켜질 때마다 무작위 키를 써서, 재시작 전에 받은 표는 쓸 수 없습니다.

`Dream` 응답:

```json
{
  "id": 1,
  "content": "문이 열리는 꿈을 꿨어요",
  "fortune": "GOOD",
  "tag": "합격 응원",
  "mood": "설렘",
  "reading": "...",
  "status": "KEPT",
  "createdAt": "2026-12-21T09:00:00",
  "updatedAt": "2026-12-21T09:00:00"
}
```

`status`는 `KEPT`(보관 중), `SEALED`(진열 중, 화면 필터 이름은 `LISTED`), `AUCTIONED`(경매 중, 필터 이름은 `AUCTION`), `GIVEN`(데려감)입니다. 보관한 꿈은 이미 AI 판별이 끝난 꿈이라 고칠 수 없고(2026-12-21 결정), 보관 중일 때만 지울 수 있습니다.

`fortune`이 `BAD`면 `tag`, `mood`는 `null`입니다. 분류는 AI가 합니다. AI는 SSAFY에서 제공하는 API 키를 씁니다(2026-12-21 결정). 서버 안에서는 `DreamClassifier` 인터페이스 뒤로 AI 호출을 숨겨, 테스트에서는 가짜 구현을 쓰고 제공자나 모델을 바꿔도 다른 코드가 영향을 받지 않게 합니다. AI 응답이 6개 태그나 3개 분류 밖의 값이면 서버가 거절하고 실패로 처리합니다.

## 5. 진열장과 데려온 꿈 (F14~F25)

| 메서드, 경로 | 로그인 | 요청 | 응답, 규칙 |
|---|---|---|---|
| `POST /bubbles` | O | `{ "dreamId"?, "content"?, "classificationToken"?, "tag", "messageToBuyer"? }` | `201 Bubble` (구현됨). 보관한 꿈이면 `dreamId`, 오늘의 꿈에서 바로 맡기면 `content`와 분류 때 받은 `classificationToken`(서버가 보관 후 진열, 프론트 요청으로 추가). 둘 중 하나만 보내야 하고 아니면 `400`. `tag`는 진열장에 보일 기운(6종 한국어 이름), `messageToBuyer` 80자. `GOOD`만(`422 B004`), `KEPT`인 꿈만. 꿈 `KEPT -> SEALED`를 조건부 UPDATE로 바꿔 중복 진열을 막음(`409 B003`). 별빛 지급 없음 |
| `GET /bubbles?tag=인연&page=0&size=20` | X | 필터(`전체`나 생략이면 모두, 모르는 기운은 `400`), 페이지 | `{ "bubbles": [{ id, tag, mood, wish, price, status, mine, takenByMe, createdAt }], "page", "size", "hasNext" }` 최신순 (구현됨). 진열 중인 방울과, 로그인했으면 내가 데려간 방울도 보임. **꿈 이야기, 풀이, 남긴 말 필드 없음** |
| `POST /bubbles/{bubbleId}/purchase` | O | `{ "buyerNote"? }` (60자, 본문 생략 가능) | `201 { "purchaseId", "bubbleId", "price", "balance" }` (구현됨). 한 트랜잭션: 방울 `ON_SALE -> SOLD` 조건부 UPDATE(0행이면 `409 B006`), purchase 생성, 두 지갑을 작은 member_id부터 잠근 뒤 구매자 차감(부족하면 `422 B002`, 전체 되돌림), 판매자 +30, 꿈 `GIVEN`, 별빛 내역 2줄. 자기 방울이면 `422 B005`, 없거나 취소된 방울은 `404 B001` |
| `POST /bubbles/{bubbleId}/withdraw` | O | 없음 | `200 { "bubbleId", "status": "WITHDRAWN" }` (구현됨). 판매자만, `ON_SALE -> WITHDRAWN` 조건부 UPDATE, 꿈 `SEALED -> KEPT`. 그사이 팔렸으면 `409 B007`, 남의 방울이나 없는 방울은 `404 B001` |
| `GET /me/purchases` | O | 없음 | `{ "purchases": [{ id, bubbleId, tag, mood, wish, status, opened, effectUntil, reviewed, fromAuction, createdAt }] }` 최신순 (구현됨, 모두 돌려줌). `status`는 `KEPT`(데려옴), `APPLIED`(효과 중), `STAR`(별이 됨). `effectUntil`은 효과 중일 때만. 볼 때 효과 24시간이 지난 꿈은 서버가 먼저 별로 바꿈 |
| `GET /me/purchases/{purchaseId}` | O | 없음 | 구매자만(남의 것이면 `404 P001`). 목록 필드 + `content`(꿈 이야기), `reading`(풀이), `messageToBuyer`(맡긴 분이 남긴 말), `buyerNote`(내가 남긴 사연) (구현됨) |
| `POST /me/purchases/{purchaseId}/open` | O | 없음 | `204` (구현됨). 봉인 연 시각 기록 (처음 한 번만, 다시 불러도 `204`) |
| `POST /me/purchases/{purchaseId}/effect` | O | 없음 | `200 { "effectUntil" }` (구현됨). 열어 본 꿈만(`422 P002`), 이미 쓴 꿈은 `409 P003`, 다른 효과가 적용 중이면 `409 P004`. 같은 회원 요청은 지갑 행 잠금으로 한 줄로 세워 효과가 둘 걸리지 않음 |
| `POST /me/purchases/{purchaseId}/release` | O | 없음 | `200 { "starId", "tag", "starCount", "needed", "completed" }` (구현됨). 효과 중인 꿈만(`409 P005`). `APPLIED -> STAR` 조건부 UPDATE + `constellation_star.purchase_id` UNIQUE로 별은 하나만. 24시간이 지난 꿈은 조회할 때 서버가 자동으로 별로 바꿈 |
| `POST /me/purchases/{purchaseId}/review` | O | `{ "reactions": ["LIKED", "HELPED"], "message"? }` (앞뒤 공백 빼고 80자) | `201 { "balance" }` (구현됨). 반응도 한마디도 없거나 모르는 반응이면 `400 C001`. 별이 된 꿈만(`422 R001`), 한 번만(`review.purchase_id` UNIQUE, 중복이면 `409 R002`). 지갑 둘을 작은 member_id부터 잠근 뒤 구매자 +10, 판매자 +10을 같은 트랜잭션으로(판매자가 탈퇴했으면 판매자 몫은 건너뜀). 보낸 뒤 수정, 삭제 API는 없음 |

반응 코드: `LIKED`(마음에 들었어요), `HELPED`(힘이 됐어요), `GOOD_THING`(좋은 일이 있었어요), `CALMED`(마음이 편해졌어요). 반응은 0개 이상 고를 수 있습니다.

## 5-1. 특별관 경매 (F28~F33)

| 메서드, 경로 | 로그인 | 요청 | 응답, 규칙 |
|---|---|---|---|
| `GET /auctions` | X | 없음 | `{ "open": [Auction], "ended": [Auction] }` (구현됨). `open`은 마감이 가까운 순(최대 100개), `ended`는 최근 낙찰/유찰 30개. **꿈 이야기, 풀이, 회원 정보 없음** |
| `POST /auctions` | O | `{ "dreamId" }` 또는 `{ "content", "classificationToken" }` | `201 Auction` (구현됨). 길몽만(`422 X002`), 보관 중인 꿈만(`409 B003`, 꿈 `KEPT -> AUCTIONED` 조건부 UPDATE). 마감 시각은 서버가 지금 + 48시간으로 정하고 바꾸지 않음 |
| `POST /auctions/{auctionId}/bids` | O | `{ "amount" }` (더할 금액이 아니라 총 입찰가) | `201 { "auction": Auction, "balance" }` (구현됨). 한 트랜잭션: 경매 행 `FOR UPDATE` -> 검사 -> 내 별빛 차감 -> 이전 최고 입찰자 환불. 마감 `409 X003`, 내 경매 `422 X005`, 이미 최고 입찰자 `409 X006`, 최소 입찰가 미만 `409 X007`(그사이 현재가가 오른 경우 포함, 목록을 다시 읽어 안내), 별빛 부족 `422 B002`, 없는 경매 `404 X001` |
| `POST /auctions/{auctionId}/cancel` | O | 없음 | `204` (구현됨). 입찰이 없고 마감 전인 내 경매만. 입찰이 있으면 `409 X004`, 마감됐으면 `409 X003`, 남의 경매면 `404 X001` |

`Auction`: `{ id, tag, mood, score, grade, startPrice, currentPrice, minimumNextBid, bidCount, status, mine, leading, endsAt, createdAt }`. `status`는 `OPEN`, `SOLD`(낙찰), `UNSOLD`(유찰), `CANCELED`(내림). `leading`은 내가 최고 입찰자(낙찰된 경매면 낙찰자)라는 뜻입니다.

자동 마감: 서버가 5초마다(`mongsang.auction.close-interval`) 마감 시각이 지난 경매를 하나씩 따로 정리합니다. 낙찰되면 팔린 방울(`bubble.auction_id`)과 `purchase`를 만들어, 봉인 열기부터 고마운 마음까지 진열장에서 데려온 꿈과 똑같이 동작합니다.

## 6. 별자리와 프로필 (F23·F24·F34·F35)

| 메서드, 경로 | 로그인 | 요청 | 응답, 규칙 |
|---|---|---|---|
| `GET /me/constellations` | O | 없음 | `200 { "constellations": [{ "tag", "name", "needed", "stars": [{ "id", "mood", "wish", "createdAt" }], "completed" }], "selectedConstellation" }` (구현됨). 기운 6종 고정 순서, 별은 오래된 순 |
| `GET /me/profile` | O | 없음 | `200 { "avatar", "hair", "hairColor", "skinTone", "eyeColor", "outfit", "outfitDetail", "accessory", "guideNpc", "selectedConstellation", "effect"? }` (구현됨). 꾸민 적 없으면 기본값. `effect`는 효과 중일 때만 `{ "purchaseId", "tag", "effectUntil" }` |
| `PUT /me/profile` | O | `{ "avatar"?, "hair"?, ..., "guideNpc"?, "selectedConstellation"? }` | `200 Profile` (구현됨). 보낸 항목만 바뀜. 값은 `MemberPolicy.PROFILE_CHOICES`(프론트 `constants/avatar.js`, `guideNpcs.js`와 같은 소문자 값)로 검증, 아니면 `400 C001`. `selectedConstellation`은 완성한 별자리의 기운 이름만(`422 S001`), `""`를 보내면 배경을 비움 |

`PATCH /me/nickname`(3장)도 구현됨: 앞뒤 공백을 뺀 2~16자, 아니면 `400 C001`.

## 7. 꿈 벽난로 (F26·F27)

로그인 회원의 쪽지는 DB에 저장해 태우기 전까지 남깁니다. 비로그인 쪽지는 브라우저에만 두고 서버를 거치지 않으며, 로그인하면 `import`로 옮깁니다.

| 메서드, 경로 | 로그인 | 요청 | 응답, 규칙 |
|---|---|---|---|
| `GET /me/nightmare-notes` | O | 없음 | `{ "notes": [{ "id", "content", "createdAt" }] }` 최신순 (구현됨) |
| `POST /me/nightmare-notes` | O | `{ "content" }` (앞뒤 공백 빼고 2~300자) | `201 { "id", "content", "createdAt" }` (구현됨). 한 회원 최대 100장, 넘으면 `409 N002` |
| `POST /me/nightmare-notes/import` | O | `{ "contents": [...] }` (최대 100개) | `201 { "imported" }` (구현됨). 로그인 전 브라우저에 접어 둔 쪽지를 계정으로 옮김. 하나라도 길이가 틀리면 아무것도 옮기지 않고 `400` |
| `DELETE /me/nightmare-notes/{noteId}` | O | 없음 | `204` (구현됨). 불에 던지면 DB에서 실제 삭제. 남의 쪽지면 `404 N001` |

## 8. 별빛 수첩 (F36~F38)

| 메서드, 경로 | 로그인 | 요청 | 응답, 규칙 |
|---|---|---|---|
| `GET /wallets/me` | O | 없음 | `{ "balance" }` (구현됨) |
| `GET /me/starlight-history?size=30` | O | size 1~100 | `{ "history": [{ "id", "at", "amount", "type", "reason" }] }` 최신순 (구현됨). `type`은 이유 코드(`SIGNUP_GIFT`, `ATTENDANCE`, `STAR_CATCHER`, `PURCHASE`, `SALE`, `REVIEW_SENT`, `REVIEW_RECEIVED`, `AUCTION_BID`, `AUCTION_REFUND`, `AUCTION_SALE`), `reason`은 화면에 그대로 보여 줄 한 줄(예: `꿈값 · 인연 방울`) |
| `GET /attendances?month=2026-12` | O | 연월 (없으면 이번 달, 형식이 틀리면 `400`) | `{ "month", "dates": ["2026-12-21"], "checkedInToday", "streak" }` (구현됨). `streak`은 오늘 출석 전이면 어제까지의 연속 일수 |
| `POST /attendances` | O | 없음 | `201 { "reward", "streak", "balance" }` (구현됨). 10 + (연속 3일째 20, 연속 7의 배수 일째 50). `UNIQUE(member_id, attend_date)`로 중복 방지, 이미 했으면 `409 W001`. 연속 일수는 어제 출석 행의 `streak + 1`로 저장 |
| `GET /me/star-catcher/today` | O | 없음 | `{ "remainingPlays" }` 오늘 남은 판 수 (구현됨, 프론트 요청으로 추가) |
| `POST /me/star-catcher/plays` | O | `{ "caughtStars" }` (0~999) | `201 { "reward", "remainingPlays", "balance" }` (구현됨). 보상 = min(20, caughtStars), 0이면 내역을 남기지 않음. 서울 날짜 하루 3판, 넘으면 `409 W002`. 같은 회원의 동시 요청은 지갑 행을 먼저 잠가(`FOR UPDATE`) 한 줄로 세운 뒤 셈 |

미니게임 점수는 브라우저에서 계산하므로 완전한 부정 방지는 어렵습니다. 한 판 상한 20과 하루 3판 제한을 서버에서 지키는 것으로 시작하고, 필요하면 게임 시작 시 세션을 발급해 30초가 지났는지 확인하는 방식을 추가합니다.

## 9. Vue 호출 흐름 예시

1. 앱 시작: `GET /auth/me`로 헤더(별빛, 출석 점, MY 점, 꿈병) 초기화. 실패(401)면 비로그인 헤더.
2. 오늘의 꿈: `POST /dreams/classifications` -> 보관 `POST /me/dreams`, 맡기기 `POST /bubbles`. 흉몽은 쪽지로 `POST /me/nightmare-notes` 또는 바로 태우기 연출.
3. 진열장: `GET /bubbles` -> `POST /bubbles/{id}/purchase` -> 배달 연출 -> `GET /me/purchases/{id}` -> 긁기 끝나면 `POST /me/purchases/{id}/open`.
4. 마이페이지: `GET /me/purchases`, `GET /me/dreams`(보면 `POST /me/seller-news/seen`), `GET /me/constellations`, `GET /me/profile`.
5. 별빛 수첩: `GET /attendances`, `GET /me/starlight-history`, 출석과 게임 응답의 `balance`로 헤더 갱신.

## 10. 구현 메모

- Controller -> Service -> Mapper, DTO는 Java `record`, 검증은 Bean Validation (`backend/CLAUDE.md`).
- 별빛이 움직이는 작업(구매, 고마운 마음, 출석, 미니게임, 가입 선물)은 잔액 변경과 별빛 내역을 같은 트랜잭션에 넣습니다.
- 두 지갑을 같이 바꿀 때(구매, 입찰, 고마운 마음)는 `member_id` 작은 쪽부터 갱신해 데드락을 피합니다.
- 경매를 바꿀 때는 경매 행 -> 지갑 -> 꿈 순서로 잠급니다. 탈퇴도 같은 순서라 마감과 겹쳐도 데드락이 없습니다.
- 공개 응답 DTO(진열장, 특별관)에는 꿈 이야기 필드를 아예 두지 않습니다.
- 꿈 이야기, 쪽지, 이메일은 로그에 남기지 않습니다. AI에 보내는 요청 본문도 마찬가지입니다.
- AI API 키는 `application-local.yml`이나 환경 변수로만 넣고 커밋하지 않습니다.
