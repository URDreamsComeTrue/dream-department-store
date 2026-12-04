# GitHub 협업 규칙

브랜치 흐름과 커밋 메시지는 `branch-strategy.md`에 있고, 이 문서는 GitHub 레포 설정을 정리합니다.

## 1. 머지 방식

| PR 방향 | 머지 방식 | 이유 |
| --- | --- | --- |
| `feature/*`, `fix/*` -> `develop` | **Squash and merge** | 작업 중 커밋("오타 수정", "테스트 다시")을 하나로 합쳐 develop 히스토리를 "기능 1개 = 커밋 1개"로 깔끔하게 유지 |
| `develop` -> `main` | **Create a merge commit** | 어떤 기능 묶음이 언제 main에 들어갔는지 릴리즈 단위로 남김. squash하면 develop과 main의 히스토리가 갈라져 다음 릴리즈 때 충돌이 생김 |

- Rebase merge는 끈다. 두 가지 방식만 쓰면 헷갈리지 않는다.
- squash 커밋 메시지는 **PR 제목**이 되므로, PR 제목을 `feat: 출석 시 별빛 10 지급`처럼 커밋 규칙대로 쓴다.
- 머지된 브랜치는 자동 삭제한다.

## 2. 브랜치 보호 (main, develop)

| 규칙 | 이유 |
| --- | --- |
| PR 없이 직접 push 금지 | 모든 변경이 리뷰와 CI를 거치게 |
| 승인 1명 이상 | 최소 한 명은 코드를 읽고 이해한 상태로 합치기 |
| 새 커밋이 올라오면 이전 승인 무효화 | 승인 후 몰래(실수로) 바뀐 코드가 그대로 머지되는 것 방지 |
| CI(`verify`) 통과 필수 | 테스트, 포맷, 계층 규칙이 깨진 코드가 develop에 못 들어오게 |
| 머지 전 base 브랜치 최신화 필수 | 다른 PR과 합쳐졌을 때 깨지는 것 방지 |
| force push, 브랜치 삭제 금지 | 공용 히스토리 보호 |

`main`은 `develop`에서 오는 릴리즈 PR만 받는다. (GitHub 설정으로 강제할 수 없어서 팀 약속으로 지킨다)

> 참고: GitHub Free 조직에서는 private 레포에 브랜치 보호를 걸 수 없어서, 이 레포는 public으로 운영한다. 그래서 비밀번호, 토큰, 개인정보는 절대 커밋하지 않는다.

적용된 ruleset 이름은 `protect-main-develop`이다. 위 규칙에 더해 "리뷰 대화를 모두 Resolve해야 머지"가 켜져 있다.

## 3. 라벨

| 라벨 | 용도 |
| --- | --- |
| `feat`, `fix`, `refactor`, `docs`, `test`, `chore` | 작업 종류 (커밋 type과 같음) |
| `backend`, `frontend` | 작업 위치 |
| `release` | develop -> main 릴리즈 PR |
| `bug` | 버그 제보 이슈 (기본 라벨) |

## 4. PR 사이드바 규칙

| 항목 | 규칙 | 자동화 |
| --- | --- | --- |
| Assignees | PR 작성자 (끝까지 책임지고 머지하는 사람) | `pr-auto-setup` 워크플로가 자동 지정 |
| Reviewers | 작성자(Assignee)를 뺀 다른 팀원 1명 (2인 프로젝트) | `pr-auto-setup`이 `TEAM_MEMBERS` 목록에서 자동 요청. Draft PR은 Ready for review로 바꿀 때 요청 |
| Labels | 작업 종류 1개 + 작업 위치 | PR 제목의 type(`feat:` 등)과 바뀐 폴더로 자동 지정, 틀리면 직접 수정 |
| Development | 관련 이슈 연결. PR 본문의 `closes #이슈번호`로 머지 시 이슈 자동 종료 | PR 템플릿 |
| Milestone | 스프린트/주차를 쓰기로 하면 지정 (선택) | - |
| Projects | 칸반 보드를 쓰기로 하면 지정 (선택) | - |

- 아직 작업 중이면 Draft PR로 올리고, 리뷰 받을 준비가 되면 "Ready for review"로 바꾼다.
- 리뷰어는 리뷰 요청을 받으면 하루 안에 확인하는 것을 목표로 한다.
- 리뷰 댓글은 작성자가 반영하거나 답한 뒤 Resolve한다. 모든 대화가 Resolve되어야 머지할 수 있다.

## 5. CODEOWNERS

`.github/CODEOWNERS`에 경로별 담당자를 적으면 그 경로를 바꾼 PR에 담당자가 리뷰어로 자동 지정된다.
지금은 하네스 파일(.claude, .github, pom.xml, 아키텍처 테스트)만 하네스 담당으로 지정했고, 도메인 담당이 정해지면 주석을 풀어 채운다.

## 6. 팀원 권한

- 팀원은 Organization의 레포에 **Write** 권한으로 초대한다. (PR 생성, 브랜치 push, 리뷰 가능 / 레포 설정 변경 불가)
- 레포 설정을 바꿀 사람(Admin)은 최소로 둔다.

## 7. 설정 위치 (Admin만)

| 설정 | 위치 |
| --- | --- |
| 머지 방식, 브랜치 자동 삭제 | Settings > General > Pull Requests |
| 기본 브랜치 | Settings > General > Default branch |
| 브랜치 보호 | Settings > Rules > Rulesets (또는 Settings > Branches) |
| 팀원 초대 | Settings > Collaborators and teams |
