#!/usr/bin/env bash
# Claude가 파일을 수정한 직후 실행된다 (PostToolUse).
# 수정한 파일이 backend의 .java 파일이면 Spotless로 포맷을 맞춘다.
# 포맷 실패는 작업을 막지 않는다 (exit 0). 최종 검사는 Stop 훅과 CI가 한다.

input="$(cat)"
# jq 없이 file_path 값만 뽑는다 (Windows Git Bash에도 jq가 없을 수 있음)
file_path="$(printf '%s' "$input" | sed -n 's/.*"file_path"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -n 1)"

case "$file_path" in
  *backend/*.java) ;;
  *) exit 0 ;;
esac

cd "$CLAUDE_PROJECT_DIR/backend" || exit 0
./mvnw -q spotless:apply >/dev/null 2>&1 || echo "spotless:apply failed; run ./mvnw spotless:apply manually" >&2
exit 0
