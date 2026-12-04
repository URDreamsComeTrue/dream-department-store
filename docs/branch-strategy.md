# 브랜치 전략

팀 규모(소수 인원, 짧은 기간)에 맞춘 단순화된 Git Flow입니다.

| 브랜치 | 용도 | 누가 머지 |
| --- | --- | --- |
| `main` | 발표/배포 가능한 상태 | 마일스톤마다 `develop` -> `main` PR |
| `develop` | 기능이 모이는 통합 브랜치 | 기능 PR 리뷰 후 |
| `feature/{이슈번호}-{요약}` | 기능 개발 | 작성자 |
| `fix/{이슈번호}-{요약}` | 버그 수정 | 작성자 |
| `docs/{요약}`, `chore/{요약}` | 문서, 설정 | 작성자 |

예: `feature/12-attendance-starlight`

## 흐름

1. 이슈를 만든다 (기능 요청 또는 버그 템플릿)
2. `develop`에서 브랜치를 딴다
3. 작업 후 `./mvnw verify`(백엔드) 통과를 확인한다
4. `develop`으로 PR을 연다. PR 템플릿의 체크리스트를 채운다
5. CI(GitHub Actions)가 초록색이고 리뷰어 1명 승인이면 **Squash merge** (PR 제목이 커밋 메시지가 되므로 PR 제목도 커밋 규칙을 따른다)
6. 릴리즈(발표, 중간 점검) 때는 `develop` -> `main` PR을 열고 **Create a merge commit**으로 합친다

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
