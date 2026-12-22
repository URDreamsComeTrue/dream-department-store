# 브랜치 전략

팀 규모(소수 인원, 짧은 기간)에 맞춘 단순화된 Git Flow입니다.

| 브랜치 | 용도 | 누가 머지 |
| --- | --- | --- |
| `main` | 발표/배포 가능한 상태 | 마일스톤마다 `develop` -> `main` PR |
| `develop` | 기능이 모이는 통합 브랜치 | 기능 PR 리뷰 후 |
| `feature/{요약}` | 기능 개발 | 작성자 |
| `fix/{요약}` | 버그 수정 | 작성자 |
| `docs/{요약}`, `chore/{요약}` | 문서, 설정 | 작성자 |
| `refactor/{요약}`, `test/{요약}` | 리팩터링, 테스트만 추가 | 작성자 |

- `{요약}`은 영어 소문자, 숫자, `-`만 씁니다. 예: `feature/attendance-starlight`, `fix/bubble-double-purchase`
- GitHub 이슈는 쓰지 않습니다. 작업 설명은 PR 본문에 씁니다.
- AI 도구가 기본으로 만드는 브랜치(`claude/...`, `codex/...`)로 PR을 열지 않습니다. push 전에 위 규칙대로 이름을 바꿉니다.
- PR을 열면 `branch-name-check` CI가 브랜치 이름을 검사합니다. 규칙에 맞지 않으면 실패합니다.

## 흐름

1. `develop`에서 위 규칙대로 브랜치를 딴다
2. 작업 후 `./mvnw verify`(백엔드), `npm run lint && npm run test`(프론트) 통과를 확인한다
3. `develop`으로 PR을 연다. PR 템플릿을 채운다
4. CI(GitHub Actions)가 초록색이고 리뷰어 1명 승인이면 **Squash merge** (PR 제목이 커밋 메시지가 되므로 PR 제목도 커밋 규칙을 따른다)
5. 릴리즈(발표, 중간 점검) 때는 `develop` -> `main` PR을 열고 **Create a merge commit**으로 합친다

## 커밋 메시지

```
<type>: <한국어 요약>

feat: 출석 시 별빛 10 지급
fix: 방울 동시 구매 시 중복 판매 수정
test: 방울 구매 동시성 테스트 추가
docs: ERD 초안 수정
refactor / chore / style
```

## GitHub 설정

머지 방식, 브랜치 보호, 라벨, CODEOWNERS는 `docs/github-collaboration.md`를 봅니다.
