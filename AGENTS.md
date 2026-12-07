# AGENTS.md (Codex 등 AI 코딩 도구용)

이 레포의 팀 규칙은 `CLAUDE.md`에 한 벌만 관리합니다. 규칙이 두 군데로 갈라지지 않도록 이 파일에는 규칙을 복사하지 않습니다.

## 작업 전에 반드시 읽을 것

1. 루트 `CLAUDE.md`: 공통 규칙, 검증 명령, 브랜치 전략
2. backend 작업이면 `backend/CLAUDE.md`, frontend 작업이면 `frontend/CLAUDE.md`
3. `docs/glossary.md`(용어), `docs/planning-summary.md`(기획), `docs/erd.md`(테이블)

`CLAUDE.md` 안의 "Claude"는 이 레포에서 일하는 AI 코딩 도구 전체를 뜻합니다. Codex도 똑같이 따릅니다.

## 반복 작업 절차

아래 문서는 Claude Code의 스킬/서브에이전트 정의지만, 절차 자체는 도구와 상관없이 그대로 따릅니다.

| 작업 | 따를 절차 |
| --- | --- |
| 새 도메인 API 만들기 | `.claude/skills/new-domain-api/SKILL.md` |
| PR/변경사항 리뷰 | `.claude/skills/review-pr/SKILL.md` |
| 테스트 작성 | `.claude/agents/test-writer.md` |
| 동시성/트랜잭션 검토 | `.claude/agents/concurrency-reviewer.md` |

## 완료 조건

backend를 바꿨다면 `cd backend && ./mvnw verify`가 통과해야 완료입니다. `.codex/hooks.json`의 Stop hook이 이 검사를 자동으로 돌립니다.
