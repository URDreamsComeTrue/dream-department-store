# 몽상백화점 (SSAFY 최종 프로젝트)

꿈을 기록하고, 길몽/흉몽으로 분류하고, 길몽을 "꿈 방울"로 사고파는 픽셀아트 웹 서비스입니다.
기능을 만들기 전에 아래 문서를 먼저 읽으세요.

| 문서 | 내용 |
| --- | --- |
| `docs/planning-summary.md` | 기획 요약, 핵심 비즈니스 규칙 |
| `docs/PROJECT_FUNCTIONAL_SPEC.md` | 기능 명세서: 화면(Sxx), 기능(Fxx), 업무 규칙(BRxx), 수용 테스트(ACxx) |
| `docs/API_SPEC_Java21_Spring_Vue.md` | API 명세서: 엔드포인트, 요청/응답, 오류 코드 |
| `docs/glossary.md` | 용어집 (코드에 쓰는 영문 이름) |
| `docs/erd.md` | 테이블 초안 |

명세서 두 개는 기존 문서보다 나중에 작성되어 용어(예: `Listing`과 `Bubble`)와 일부 규칙이 아직 맞춰지지 않았습니다. 문서끼리 내용이 다르면 임의로 하나를 고르지 말고, 다른 부분을 짚어서 사람에게 먼저 확인합니다.

## 레포 구조 (모노레포)

```
backend/    Spring Boot API 서버 (Java 21, Maven, MyBatis, MySQL)  -> backend/CLAUDE.md
frontend/   Vue 웹 클라이언트                                        -> frontend/CLAUDE.md
docs/       기획 요약, 기능/API 명세서, 용어집, ERD 초안, 브랜치 전략
.claude/    Claude Code 팀 설정 (권한, hooks, 스킬, 서브에이전트)
.codex/     Codex 팀 설정 (hooks)
scripts/agent-hooks/  두 도구가 같이 쓰는 hook 스크립트
.github/    CI, PR/이슈 템플릿
```

AI 코딩 도구는 Claude Code와 Codex를 함께 씁니다. 규칙은 이 `CLAUDE.md`에만 쓰고, `AGENTS.md`(Codex용)는 여기를 가리키기만 합니다. 규칙을 바꿀 때는 `CLAUDE.md`만 고칩니다.

backend 작업이면 `backend/CLAUDE.md`, frontend 작업이면 `frontend/CLAUDE.md`의 규칙을 반드시 따릅니다.

## 모든 작업에 공통으로 지키는 규칙

1. 작업 전에 무엇을, 왜 하는지 한국어로 설명하고 시작합니다. 팀원 대부분이 백엔드 입문자입니다.
2. 이름이 같은 파일이나 클래스를 새로 만들지 않습니다. 만들기 전에 `git ls-files | grep -i <이름>`으로 확인합니다.
3. 용어는 `docs/glossary.md`의 영문 이름을 그대로 씁니다. (예: 꿈 방울 = `Bubble`, 별빛 = `Starlight`)
4. 로그는 로거로만 남깁니다. backend는 SLF4J(`System.out`, `printStackTrace` 금지), frontend는 커밋 전에 `console.log`를 지웁니다. 로그 메시지에는 이모티콘을 쓰지 않습니다.
5. 코드를 바꿨으면 관련 테스트를 추가하거나 고치고, 아래 검증 명령이 통과한 뒤에 완료라고 말합니다.
6. 비밀번호, 토큰, DB 접속 정보는 커밋하지 않습니다. `.env`, `application-local.yml`은 git에 올리지 않습니다.
7. 비즈니스 규칙(꿈값 30 별빛, 출석 +10 등)은 기획이 바뀔 수 있으므로 상수 한 곳에 모아 둡니다.

## 검증 명령

| 대상 | 명령 | 하는 일 |
| --- | --- | --- |
| backend 전체 | `cd backend && ./mvnw verify` | 포맷 검사, 컴파일, 단위/통합 테스트, 아키텍처 규칙 |
| backend 포맷 자동 수정 | `cd backend && ./mvnw spotless:apply` | 코드 스타일 자동 정리 |
| backend 테스트 하나 | `cd backend && ./mvnw test -Dtest=클래스명` | 특정 테스트만 실행 |
| frontend | `cd frontend && npm run lint && npm run test` | 린트, 단위 테스트 |

통합 테스트는 Testcontainers로 MySQL을 띄우므로 Docker가 켜져 있어야 합니다.

## 브랜치와 PR

`docs/branch-strategy.md`를 따릅니다. 요약하면 `main`(배포) / `develop`(통합) / `feature/{이슈번호}-{요약}` 이고, PR은 `develop`으로 보냅니다.
