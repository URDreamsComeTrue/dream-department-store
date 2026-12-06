#!/usr/bin/env bash
# AI 도구가 파일을 수정한 직후 실행된다 (Claude Code, Codex 공용 PostToolUse hook).
# 수정 내용에 backend의 .java 파일이 있으면 Spotless로 포맷을 맞춘다.
# - Claude Code: 입력 JSON의 tool_input.file_path에 파일 경로가 온다.
# - Codex: apply_patch의 tool_input.command에 "*** Update File: backend/..." 형태로 경로가 온다.
# 그래서 특정 필드를 뽑지 않고 입력 전체에서 backend/ 아래 .java 경로가 있는지만 본다.
# 포맷 실패는 작업을 막지 않는다 (exit 0). 최종 검사는 Stop hook과 CI가 한다.

input="$(cat)"
if ! printf '%s' "$input" | grep -q -E 'backend/[^"[:space:]]*\.java'; then
  exit 0
fi

project_dir="${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel 2>/dev/null)}"
cd "$project_dir/backend" 2>/dev/null || exit 0
./mvnw -q spotless:apply >/dev/null 2>&1 || echo "spotless:apply failed; run ./mvnw spotless:apply manually" >&2
exit 0
