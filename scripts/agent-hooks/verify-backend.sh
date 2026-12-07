#!/usr/bin/env bash
# AI 도구가 답변을 끝내려고 할 때 실행된다 (Claude Code, Codex 공용 Stop hook).
# backend 코드가 바뀌었으면 ./mvnw verify를 돌리고, 실패하면 exit 2로 오류를 AI에게 돌려줘서 스스로 고치게 한다.
# 두 도구 모두 "exit 2 + stderr 메시지"를 "끝내지 말고 이 내용을 보고 계속하라"로 받아들인다.
# 이것이 "스스로 검증하는 하네스"의 핵심이다.

input="$(cat)"

# Stop 훅 때문에 다시 작업 중이면 한 번 더 막지 않는다 (무한 반복 방지)
if printf '%s' "$input" | grep -q '"stop_hook_active"[[:space:]]*:[[:space:]]*true'; then
  exit 0
fi

project_dir="${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel 2>/dev/null)}"
cd "$project_dir" || exit 0

# backend 아래 커밋되지 않은 변경이 없으면 검사하지 않는다
if [ -z "$(git status --porcelain -- backend/src backend/pom.xml 2>/dev/null)" ]; then
  exit 0
fi

# 통합 테스트는 Docker(Testcontainers)가 필요하다. Docker가 꺼져 있으면 코드 문제가 아니므로 막지 않고 알리기만 한다.
if ! docker info >/dev/null 2>&1; then
  echo "Docker가 꺼져 있어 backend 검증을 건너뜁니다. Docker Desktop을 켜고 ./mvnw verify를 실행해 주세요." >&2
  exit 1
fi

cd backend || exit 0
log_file="$(mktemp)"
if ./mvnw -q verify >"$log_file" 2>&1; then
  rm -f "$log_file"
  exit 0
fi

{
  echo "backend 검증(./mvnw verify)이 실패했습니다. 아래 오류를 고친 뒤 다시 끝내 주세요."
  grep -E "ERROR|FAIL|Tests run:|expected|but was|violated|^(Field|Method|Constructor|Class) <" "$log_file" | grep -v -E "Help 1|Re-run Maven|full stack trace|surefire-reports|dump files|^\[ERROR\] *$" | head -n 60
} >&2
rm -f "$log_file"
exit 2
