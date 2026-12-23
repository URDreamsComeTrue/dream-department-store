<div align="center">

<img src="docs/images/cover.png" alt="꿈백화점: 좋은 꿈은 나누고, 무거운 꿈은 태워 보내는 곳" width="100%">

# 꿈백화점 (Dream Department Store)

**꿈을 기록하면 AI가 풀이해 주고, 좋은 꿈은 필요한 사람에게 건네고, 무거운 꿈은 벽난로에 태워 보내는 픽셀아트 웹 서비스**

[서비스 바로가기](https://santalog.cloud) · [기획 요약](docs/planning-summary.md) · [API 명세](docs/api-spec.md) · [ERD](docs/erd.md)

![Java](https://img.shields.io/badge/Java_21-437291?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot_4.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![MyBatis](https://img.shields.io/badge/MyBatis-B3282D?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL_8.4-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Vue](https://img.shields.io/badge/Vue_3-4FC08D?style=flat-square&logo=vuedotjs&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat-square&logo=docker&logoColor=white)

</div>

## 소개

삼국유사에는 언니 보희의 꿈을 비단 치마로 산 문희가 왕비가 되는 이야기가 나옵니다. 꿈백화점은 이 "꿈을 사고파는" 이야기에서 출발했습니다.

- 좋은 꿈(길몽)은 **꿈 방울**에 봉인해 시험, 면접, 이사처럼 중요한 날을 앞둔 사람에게 건넵니다.
- 무거운 꿈(흉몽)은 쪽지에 적어 벽난로에 태웁니다. 쪽지는 어디에도 저장하지 않습니다.
- 거래에는 현금이 아니라 출석과 미니게임으로 모으는 **별빛**을 씁니다. 판매자와 구매자는 서로 누구인지 알 수 없습니다.

SSAFY 최종 프로젝트로, 두 명이 2026년 11월 18일부터 12월 23일까지 만들었습니다.

## 주요 기능

화면은 예시 데이터로 찍은 것입니다.

| 오늘의 꿈 | 방울 진열장 |
| :---: | :---: |
| <img src="docs/images/dream.png" alt="오늘의 꿈 화면: AI가 길몽으로 분류하고 풀이를 보여 준다" width="420"> | <img src="docs/images/bubble-showcase.png" alt="방울 진열장 화면: 기운별 꿈 방울 목록" width="420"> |
| 꿈을 적으면 AI가 길몽, 잔잔한 꿈, 흉몽으로 나누고 풀이를 줍니다. 비회원도 하루 3번 쓸 수 있습니다. | 길몽을 30 별빛에 주고받습니다. 기운과 분위기만 보이고, 방울 하나는 한 사람만 데려갑니다. |
| **봉인 열기** | **특별관 경매** |
| <img src="docs/images/bubble-opened.png" alt="데려온 꿈의 봉인을 열어 이야기를 읽는 창" width="420"> | <img src="docs/images/auction.png" alt="특별관 화면: 별 등급이 붙은 꿈 방울 경매 목록" width="420"> |
| 꿈 이야기는 데려간 사람만 읽습니다. 마음에 들면 24시간 동안 내 캐릭터에 꿈의 기운을 적용합니다. | AI가 매긴 점수로 별 등급이 붙은 길몽을 48시간 동안 경매합니다. 더 높은 입찰이 나오면 맡긴 별빛을 바로 돌려받습니다. |
| **꿈 벽난로** | **마이페이지** |
| <img src="docs/images/fireplace.png" alt="꿈 벽난로 화면: 흉몽 쪽지를 불에 태운다" width="420"> | <img src="docs/images/my-page.png" alt="마이페이지 화면: 데려온 꿈과 꿈의 기운이 적용된 캐릭터" width="420"> |
| 흉몽을 쪽지에 적어 불에 던집니다. 로그인하지 않아도 됩니다. | 데려온 꿈, 내 꿈 보관함, 별자리, 캐릭터 꾸미기를 모아 봅니다. 기운을 다 쓴 꿈은 별이 되어 별자리를 채웁니다. |

이 밖에 별빛 수첩(출석 달력, 별빛 잡기 미니게임, 별빛 내역), 판매자에게 익명으로 감사를 전하는 고마운 마음, Google, 카카오, 네이버 로그인, 회원 탈퇴가 있습니다. 전체 규칙은 [기능 명세서](docs/functional-spec.md)에 있습니다.

## 구조

```mermaid
flowchart LR
    user[브라우저] --> fe["frontend<br/>Vue 3, Pinia"]
    fe -->|"/api (세션 쿠키)"| be["backend<br/>Spring Boot, MyBatis"]
    be --> db[(MySQL 8.4)]
    be -->|꿈 분류와 풀이| ai["Claude<br/>(SSAFY GMS 경유)"]
    be -->|소셜 로그인| oauth["Google, 카카오, 네이버"]
```

백엔드는 `dream`(꿈), `bubble`(진열장과 데려온 꿈), `auction`(경매), `wallet`(별빛), `member`(회원) 도메인으로 나누고, 도메인마다 `Controller -> Service -> Mapper` 방향으로만 호출합니다. 이 규칙은 ArchUnit 테스트가 검사합니다.

| 구분 | 기술 |
| --- | --- |
| 백엔드 | Java 21, Spring Boot 4.1, MyBatis, Maven |
| 프론트엔드 | Vue 3, Vite, Vue Router, Pinia |
| 데이터베이스 | MySQL 8.4 |
| AI | Claude API (Anthropic Java SDK) |
| 테스트 | JUnit 5, Mockito, Testcontainers, ArchUnit, Vitest |
| 배포 | Docker, GitHub Actions, AWS EC2 |

## 신경 써서 만든 부분

### 방울 하나는 한 사람만

두 사람이 같은 방울을 동시에 눌러도 한 명만 성공해야 합니다. 먼저 조회하고 나중에 바꾸면 둘 다 통과할 수 있어서, "아직 진열 중일 때만" 바꾸는 UPDATE를 씁니다. 바뀐 행이 0이면 이미 팔린 방울입니다.

```sql
UPDATE bubble SET status = 'SOLD', buyer_id = ? WHERE id = ? AND status = 'ON_SALE'
```

방울 판매, 별빛 차감과 지급, 구매 기록은 한 트랜잭션이라 별빛이 모자라면 방울도 진열장으로 돌아갑니다. 하루 한 번 출석 같은 규칙은 DB의 `UNIQUE` 제약으로 막고, 동시에 요청을 보내는 테스트로 확인합니다.

### 탈퇴와 구매가 서로를 기다리던 데드락

판매자가 탈퇴하는 순간 누군가 그 방울을 사면 가끔 데드락이 났습니다. 탈퇴가 진열 중인 방울을 한 번에 거두면서 MySQL이 옆 빈틈(gap)까지 잠근 것이 원인이었습니다. 방울을 id 순서대로 하나씩 거두도록 바꿨고, 같은 테스트에서 30번 중 2번 나던 데드락이 90번 반복하는 동안 나오지 않았습니다. ([PR 33](https://github.com/URDreamsComeTrue/dream-department-store/pull/33))

### AI 응답을 그대로 믿지 않기

- 정해진 JSON 형식으로만 받고, 분류와 점수 범위를 서버가 다시 검사합니다.
- 분류 결과에 서버가 서명한 표를 붙입니다. 보관할 때 이 표를 확인하므로 AI를 다시 부르지 않고도 결과가 바뀌지 않았는지 알 수 있습니다.
- 횟수를 먼저 확보한 뒤 AI를 부르고, 실패하면 되돌려 줍니다.

### 스스로 검증하는 AI 개발 환경

Claude Code와 Codex를 함께 썼습니다. 팀 규칙은 [CLAUDE.md](CLAUDE.md) 한 곳에 두고, AI가 백엔드 코드를 고치고 작업을 끝내려 하면 [hook](scripts/agent-hooks)이 전체 테스트를 돌립니다. 실패하면 오류를 돌려줘 AI가 다시 고치게 합니다. PR은 GitHub Actions 검사를 거칩니다.

## 실행하기

### 화면만 빠르게 보기

백엔드와 DB 없이 브라우저 안의 목업 서버로 실행합니다. Node.js 22.18 이상이 필요합니다.

```bash
cd frontend
npm ci
npm run dev:mock
```

http://localhost:5173 을 열고 `test_buyer` / `test1234`로 로그인합니다.

### 전체 실행하기

Java 21, Node.js 22.18 이상, Docker가 필요합니다.

**1. MySQL 켜기**

```bash
cp .env.example .env          # .env의 비밀번호 두 개를 바꿉니다
docker compose -f compose.yaml up -d mysql
```

테이블은 `backend/src/main/resources/schema.sql`로 만들어집니다.

**2. 백엔드 켜기**

```bash
cd backend
cp src/main/resources/application-local.example.yml src/main/resources/application-local.yml
```

`application-local.yml`의 DB 비밀번호를 `.env`의 `MYSQL_PASSWORD`와 똑같이 적은 뒤 실행합니다. `demo`를 함께 켜면 체험 계정(`test_buyer` / `test1234`)이 들어갑니다.

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local,demo
```

AI 키와 소셜 로그인 키는 비워 둬도 서버가 켜집니다. 키가 없으면 꿈 분류와 소셜 로그인만 동작하지 않습니다.

**3. 프론트엔드 켜기**

```bash
cd frontend
npm ci
npm run dev
```

> [!CAUTION]
> `.env`와 `application-local.yml`은 커밋하지 않습니다. `docker compose down`은 DB 데이터를 남기지만, `docker compose down -v`는 모두 지웁니다.

### 테스트

```bash
cd backend && ./mvnw verify                      # Docker가 켜져 있어야 합니다
cd frontend && npm run lint && npm run test
```

2026년 12월 23일 기준 백엔드 377개, 프론트엔드 287개 테스트가 있습니다.

## 폴더와 문서

```
backend/    Spring Boot API 서버
frontend/   Vue 웹 클라이언트
docs/       기획, 명세, ERD, 협업 규칙
scripts/    AI 도구가 함께 쓰는 hook
terraform/  AWS 설정
```

| 문서 | 내용 |
| --- | --- |
| [기획 요약](docs/planning-summary.md) | 화면, 꿈의 흐름, 거래 규칙, 결정 기록 |
| [기능 명세서](docs/functional-spec.md) | 기능별 동작과 예외 |
| [API 명세서](docs/api-spec.md) | 요청과 응답 형식 |
| [ERD](docs/erd.md) | 테이블 관계와 설계 이유 |
| [용어집](docs/glossary.md) | 꿈 방울, 별빛 같은 용어의 영문 이름 |
| [브랜치 전략](docs/branch-strategy.md) | 브랜치, 커밋, PR 규칙 |

## 팀

| [서지민](https://github.com/seoj1min) | [김효연](https://github.com/koryeon) |
| --- | --- |
| 백엔드 기능 개발, 개발 환경과 CI, AI 하네스 | 프론트엔드 개발, 로컬 DB 환경, 배포 자동화 |

기획과 화면 디자인은 함께 했습니다.
