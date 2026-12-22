# 용어집

코드, DB, API, 화면 이름은 아래 영문 이름을 그대로 씁니다. 새 용어가 생기면 여기에 먼저 추가합니다.
기준 화면은 `꿈백화점_1221.html`(2026-12-21, 1차 초안에 회원 탈퇴 추가)입니다. "(제안)"은 아직 스키마에 없고 정책 확정 후 만드는 것입니다.

## 회원과 별빛

| 한국어 | 영문 (코드) | DB 테이블/컬럼 | 설명 |
| --- | --- | --- | --- |
| 회원 | Member | `member` | 서비스 사용자 |
| 아이디 | loginId | `member.login_id` | 영문 소문자, 숫자, 밑줄 4~16자 |
| 닉네임 | nickname | `member.nickname` | 2~16자 |
| 회원 탈퇴 | leave | - | 계정과 내 데이터를 지우는 것. 남에게 건넨 꿈은 남김 (방울의 진열 취소 `withdraw`와 다른 말) |
| 별빛 | Starlight | `wallet.balance` | 서비스 포인트 |
| 지갑 | Wallet | `wallet` | 회원별 별빛 잔액 |
| 별빛 내역 | StarlightHistory | `starlight_history` | 지급/차감 기록 (원장). 별빛 수첩에 최근 30건 표시 |
| 가입 선물 | SIGNUP_GIFT | `starlight_history.reason` | 새 회원에게 주는 100 별빛 |
| 출석 | Attendance | `attendance` | 하루 한 번 +10 별빛, 연속 3일째 +20, 7의 배수 일째 +50 |
| 별빛 잡기 | StarCatcher | `star_catcher_play` (제안) | 30초 미니게임, 하루 3판, 한 판 최대 +20 |

## 꿈과 분류

| 한국어 | 영문 (코드) | DB 테이블/컬럼 | 설명 |
| --- | --- | --- | --- |
| 꿈 | Dream | `dream` | 사용자가 보관한 꿈 기록 (길몽, 잔잔한 꿈만 저장) |
| 꿈 이야기 | content | `dream.content` | 꿈 본문. 진열장에 맡기면 데려간 사람만 열람 |
| 꿈 풀이 | reading | `dream.reading` | AI가 분류와 함께 만드는 짧은 풀이. 앞날을 단정하지 않음 |
| 꿈 분류기 | DreamClassifier | - | AI(SSAFY 제공 키) 호출을 감싸는 서버 인터페이스. 테스트에서는 가짜 구현 사용 |
| 길흉 분류 | Fortune | `dream.fortune` | 분류 결과: `GOOD`, `CALM`, `BAD` |
| 길몽 | GOOD | `fortune = 'GOOD'` | 좋은 기운이 담긴 꿈. 보관, 맡기기 가능 |
| 잔잔한 꿈 | CALM | `fortune = 'CALM'` | 길흉이 뚜렷하지 않은 꿈. 보관만 가능 |
| 흉몽 | BAD | - | 무거운 꿈. DB `dream`에 저장하지 않음 |
| 기운 (태그) | tag | `dream.tag`, `bubble.tag` | 어떤 기운의 꿈인지. 합격 응원, 새출발, 인연, 풍요, 건강, 태몽 6종 |
| 기운 색 | color | - | 태그마다 정해진 색. 코드 상수 한 곳에서 관리 |
| 분위기 | mood | `dream.mood` | 꿈의 분위기 한 단어 (설렘, 맑음 등) |
| 보관 중 | KEPT | `dream.status` | 내 꿈 보관함에 있는 상태 |
| 봉인됨 | SEALED | `dream.status` | 진열장에 올라간 상태 |
| 경매 중 | AUCTIONED | `dream.status` | 특별관 경매에 올라간 상태 |
| 건네짐 | GIVEN | `dream.status` | 누군가 데려간 상태 |
| 내 꿈 보관함 | Dream Cabinet | - | 마이페이지에서 내가 보관하거나 맡긴 꿈 목록 |
| 꿈 벽난로 | Fireplace | - | 흉몽 쪽지를 태우는 화면 |
| 흉몽 쪽지 | NightmareNote | `nightmare_note` (제안) | 태우기 전까지 남겨 두는 흉몽 메모. 로그인 회원은 DB, 비로그인은 브라우저 |
| 태우기 | burn | - | 흉몽 쪽지를 불에 던져 없애기 (DB에서 실제 삭제) |

## 진열장과 거래

| 한국어 | 영문 (코드) | DB 테이블/컬럼 | 설명 |
| --- | --- | --- | --- |
| 꿈 방울 | Bubble | `bubble` | 진열장에 맡긴(판매 중인) 길몽 |
| 방울 진열장 | Bubble Showcase | - | 판매 중 방울 목록 화면 |
| 맡기기 | seal / list | - | 꿈을 봉인해 진열장에 올리는 것 (판매 등록) |
| 진열 취소 | withdraw | `bubble.status = 'WITHDRAWN'` | 아직 안 팔린 방울을 내리는 것. 꿈은 보관함으로 돌아감 |
| 소원 문구 | wish | - | 태그별 고정 문구 ("오래 준비한 날을 앞둔 당신에게" 등). 코드 상수 |
| 꿈값 | price | `bubble.price` | 30 별빛 고정 |
| 판매자 (맡긴 분) | seller | `bubble.seller_id` | |
| 구매자 (데려간 분) | buyer | `bubble.buyer_id` | |
| 맡긴 분이 남긴 말 | messageToBuyer | `bubble.message_to_buyer` | 판매자가 구매자에게 남기는 말 (선택, 80자, 봉인을 연 사람만 봄) |
| 데려가기 | purchase | - | 꿈값을 치르고 방울을 사는 것 |
| 구매 기록 | Purchase | `purchase` (제안) | 데려온 꿈 한 건. 봉인 열기, 꿈 효과, 별, 고마운 마음 상태를 가짐 |
| 앞둔 날 사연 | buyerNote | `purchase.buyer_note` (제안) | 구매자가 판매자에게 남기는 사연 (선택, 60자) |
| 봉인 열기 | open | `purchase.opened_at` (제안) | 긁거나 바로 열어서 꿈 이야기를 읽는 것 |
| 나의 꿈병 | Bubble Jar | - | 데려온 방울이 쌓이는 병. 헤더 미니 꿈병과 마이페이지 큰 꿈병 |
| 꿈 효과 | DreamEffect | `purchase.effect_until` (제안) | 데려온 꿈을 적용하면 24시간 캐릭터에 나타나는 기운 |
| 별로 놓아주기 | release | - | 꿈 효과를 끝내고 별로 만드는 것 |
| 고마운 마음 (후기) | Review | `review` | 꿈이 별이 된 뒤 구매자가 보내는 반응과 감사 한마디. 구매자, 판매자 각 +10 |
| 반응 | reaction | `review_reaction` (제안) | 마음에 들었어요, 힘이 됐어요, 좋은 일이 있었어요, 마음이 편해졌어요 (여러 개 선택) |
| 감사 한마디 | message | `review.message` | 선택, 80자, 익명 |
| 판매자 소식 | seller news | - | 맡긴 꿈에 데려감, 감사 도착이 생기면 MY 메뉴에 점 표시 |

## 별자리와 마이페이지

| 한국어 | 영문 (코드) | DB 테이블/컬럼 | 설명 |
| --- | --- | --- | --- |
| 별 | ConstellationStar | `constellation_star` (제안) | 데려온 꿈이 별이 되면 생기는 별 하나 |
| 별자리 | Constellation | - | 기운별 별자리 모양 (왕관자리 7, 날개자리 7, 하트자리 8, 복주머니자리 8, 새싹자리 8, 초승달자리 8). 모양의 별을 모두 채우면 완성 |
| 캐릭터 배경 별자리 | selectedConstellation | `member_profile.selected_constellation` (제안) | 완성한 별자리 중 캐릭터 배경으로 고른 것 |
| 캐릭터 꾸미기 | CharacterLook | `member_profile` (제안) | 캐릭터(여/남), 머리 모양, 머리 색, 피부색, 눈 색, 옷, 옷 장식, 소품 |
| 안내 NPC | Guide NPC | `member_profile.guide_npc` (제안) | 페이지 안내 캐릭터: 루나, 별냥이, 달토끼, 꿈부엉이 |
| 상황 메뉴 | Occasion | - | 첫 화면 NPC 대화창의 메뉴 (시험·면접 등 6개). 고르면 어울리는 태그를 안내 |

## 특별관

| 한국어 | 영문 (코드) | DB 테이블/컬럼 | 설명 |
| --- | --- | --- | --- |
| 특별관 | Auction Hall | - | 길몽 경매 화면 |
| 경매 | Auction | `auction` | 특별관에 올라간 길몽 하나. 48시간 동안 열림 |
| 입찰 | Bid | `bid` | 총 입찰가를 적어 맡기는 것 |
| 총 입찰가 | amount | `bid.amount` | 현재가에 더할 금액이 아니라 낼 금액 전체 |
| 길몽 점수 | score | `dream.score`, `auction.score` | AI가 분류할 때 함께 매기는 0~100점 |
| 별 등급 | grade | - | 점수로 정하는 1~5성. 코드가 계산 |
| 시작가 | startPrice | `auction.start_price` | 별 등급 x 20 별빛 |
| 현재가 | currentPrice | `auction.highest_bid` | 지금 최고 입찰가. 입찰이 없으면 시작가 |
| 입찰금 맡기기 (예치) | AUCTION_BID | `starlight_history.reason` | 입찰하는 순간 총 입찰가가 지갑에서 빠지는 것 |
| 입찰금 돌려받기 | AUCTION_REFUND | `starlight_history.reason` | 더 높은 입찰이 나와 전액 돌려받는 것 |
| 낙찰 | SOLD | `auction.status` | 최고 입찰자가 꿈을 데려가는 것. 판매자는 낙찰금 전액(`AUCTION_SALE`)을 받음 |
| 유찰 | UNSOLD | `auction.status` | 입찰 없이 마감되어 꿈이 보관함으로 돌아가는 것 |
| 경매 내리기 | cancel | `auction.status = 'CANCELED'` | 입찰이 없을 때 판매자가 거두는 것 |
