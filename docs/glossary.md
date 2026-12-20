# 용어집

코드, DB, API, 화면 이름은 아래 영문 이름을 그대로 씁니다. 새 용어가 생기면 여기에 먼저 추가합니다.

| 한국어 | 영문 (코드) | DB 테이블/컬럼 | 설명 |
| --- | --- | --- | --- |
| 회원 | Member | `member` | 서비스 사용자 |
| 꿈 | Dream | `dream` | 사용자가 적은 꿈 기록 |
| 꿈 본문 / 꿈 이야기 | content | `dream.content` | 꿈 내용. 방울로 팔리면 구매자만 열람 |
| 꿈의 기운 | Fortune | `dream.fortune` | 길몽/흉몽 분류 결과 |
| 길몽 | GOOD | `fortune = 'GOOD'` | 좋은 꿈 |
| 흉몽 | BAD | `fortune = 'BAD'` | 무거운 꿈 |
| 보관 | KEPT | `dream.status` | 마이페이지에 보관한 상태 |
| 봉인됨 | SEALED | `dream.status` | 방울로 만들어 진열장에 맡긴 상태 (판매 여부는 `bubble.status`) |
| 태우기 (꿈 벽난로) | burn / Fireplace | `dream.status = 'BURNED'` | 흉몽을 내려놓기 |
| 꿈 방울 | Bubble | `bubble` | 판매용으로 봉인한 길몽 |
| 방울 진열장 | Bubble Showcase | - | 판매 중 방울 목록 화면 |
| 봉인 | seal | - | 꿈 본문을 숨기고 방울로 만드는 것 |
| 태그 | tag | `bubble.tag` | 어떤 기운을 위한 꿈인지 (예: 큰 행운) |
| 방울 색 | color | `bubble.color` | 기운을 나타내는 색 |
| 꿈값 | price | `bubble.price` | 30 별빛 고정 |
| 판매자 (꿈을 맡기는 사람) | seller | `bubble.seller_id` | |
| 구매자 (데려간 사람) | buyer | `bubble.buyer_id` | |
| 구매 기록 (제안) | Purchase | `purchase` (미구현) | 판매 완료된 방울의 별도 구매 ID와 결제 금액·시각. 정가 구매 한 건당 한 행 |
| 나의 꿈병 | Bubble Jar | - | 내가 산 방울 보관함 화면 |
| 남기는 말 | messageToBuyer | `bubble.message_to_buyer` | 판매자가 구매자에게 남기는 말 (선택) |
| 후기 | Review | `review` | 구매자가 남기는 후기 |
| 별빛 | Starlight | `wallet.balance` | 서비스 포인트 |
| 지갑 | Wallet | `wallet` | 회원별 별빛 잔액 |
| 별빛 내역 | StarlightHistory | `starlight_history` | 지급/차감 기록 (원장) |
| 출석 | Attendance | `attendance` | 하루 한 번 +10 별빛 |
| 별자리 | Constellation | - | 같은 기운 길몽 별 3개 |
| 안내 NPC | Guide NPC | `member.guide_npc` | 페이지 안내 캐릭터 (루나 등) |
| 상황 메뉴 | Occasion | - | 첫 화면 NPC 대화창의 메뉴 (시험·면접 등). 고르면 어울리는 태그의 방울 진열장으로 안내 |
| 캐릭터 꾸미기 | CharacterLook | `member_character` | 머리, 옷, 소품 등 |
| 특별관 | Auction | `auction` (나중에) | 길몽 경매 |
