#!/bin/bash
# guard-architecture.sh
# PreToolUse hook: 헥사고날 아키텍처 의존성 방향을 강제한다.
#
# 규칙:
#   domain/     → Spring, JPA import 금지
#   application/ → JPA import 금지
#   adapter/in/web/ (Controller) → @Transactional 금지

INPUT=$(cat)

FILE_PATH=$(echo "$INPUT" | python3 -c "
import sys, json
try:
    d = json.load(sys.stdin)
    print(d.get('file_path', ''))
except:
    print('')
" 2>/dev/null)

# Kotlin 소스 파일이 아니면 통과
if [[ "$FILE_PATH" != *.kt ]]; then
  exit 0
fi

# 추가될 내용 추출 (Edit → new_string, Write → content)
NEW_CONTENT=$(echo "$INPUT" | python3 -c "
import sys, json
try:
    d = json.load(sys.stdin)
    print(d.get('new_string', d.get('content', '')))
except:
    print('')
" 2>/dev/null)

# ── domain/ 레이어: Spring, JPA import 금지 ────────────────────────────────
if [[ "$FILE_PATH" == *"/domain/"* ]]; then
  if echo "$NEW_CONTENT" | grep -qE "^import org\.springframework\.|^import jakarta\.persistence\."; then
    MATCH=$(echo "$NEW_CONTENT" | grep -E "^import org\.springframework\.|^import jakarta\.persistence\." | head -1)
    echo "🚫 [아키텍처 경계] domain 레이어에 Spring/JPA import가 허용되지 않습니다." >&2
    echo "   파일: $FILE_PATH" >&2
    echo "   위반: $MATCH" >&2
    echo "   이유: domain은 외부 기술(Spring, JPA)에 의존하면 안 됩니다." >&2
    exit 1
  fi
fi

# ── application/ 레이어: JPA import 금지 ──────────────────────────────────
if [[ "$FILE_PATH" == *"/application/"* ]]; then
  if echo "$NEW_CONTENT" | grep -qE "^import jakarta\.persistence\."; then
    MATCH=$(echo "$NEW_CONTENT" | grep -E "^import jakarta\.persistence\." | head -1)
    echo "🚫 [아키텍처 경계] application 레이어에 JPA import가 허용되지 않습니다." >&2
    echo "   파일: $FILE_PATH" >&2
    echo "   위반: $MATCH" >&2
    echo "   이유: JPA는 adapter/out/persistence 레이어의 구현 세부 사항입니다." >&2
    exit 1
  fi
fi

# ── Controller: @Transactional 금지 ───────────────────────────────────────
if [[ "$FILE_PATH" == *"/adapter/in/web/"* ]] && [[ "$FILE_PATH" == *"Controller.kt" ]]; then
  if echo "$NEW_CONTENT" | grep -qE "^\s*@Transactional"; then
    echo "🚫 [아키텍처 경계] Controller에 @Transactional을 사용할 수 없습니다." >&2
    echo "   파일: $FILE_PATH" >&2
    echo "   이유: 트랜잭션 경계는 Service(application) 레이어에서 관리해야 합니다." >&2
    exit 1
  fi
fi

exit 0
