#!/bin/bash
# guard-tests.sh
# PreToolUse hook: 기존 테스트 코드 수정을 차단한다.
#
# 허용:  새 테스트 파일 생성
# 허용:  기존 테스트 파일에 새 테스트 코드 추가
# 차단:  기존에 작성된 테스트 코드 수정 또는 삭제
# 차단:  Write 도구로 기존 테스트 파일 전체 덮어쓰기

INPUT=$(cat)

# file_path 추출
FILE_PATH=$(echo "$INPUT" | python3 -c "
import sys, json
try:
    d = json.load(sys.stdin)
    print(d.get('file_path', ''))
except:
    print('')
" 2>/dev/null)

# 테스트 디렉토리가 아니면 통과
if [[ "$FILE_PATH" != *"src/test/"* ]]; then
  exit 0
fi

# 새 파일 생성이면 통과 (아직 파일이 없음)
if [[ ! -f "$FILE_PATH" ]]; then
  exit 0
fi

# ── Write 도구 감지 ────────────────────────────────────────────────────────
# Write 도구 입력에는 old_string이 없고 content 키가 있다.
# 기존 파일을 Write로 덮어쓰면 기존 테스트 코드가 모두 사라지므로 차단.
HAS_OLD_STRING=$(echo "$INPUT" | python3 -c "
import sys, json
try:
    d = json.load(sys.stdin)
    print('yes' if 'old_string' in d else 'no')
except:
    print('no')
" 2>/dev/null)

if [[ "$HAS_OLD_STRING" == "no" ]]; then
  echo "🚫 [테스트 보호] 기존 테스트 파일을 통째로 덮어쓸 수 없습니다." >&2
  echo "   파일: $FILE_PATH" >&2
  echo "   새 테스트를 추가하려면 Edit 도구를 사용하세요." >&2
  exit 1
fi

# ── Edit 도구: old_string 내용으로 수정 vs 추가 판별 ──────────────────────
# old_string에 아래 패턴이 있으면 기존 테스트 코드를 수정하는 것 → 차단
OLD_STRING=$(echo "$INPUT" | python3 -c "
import sys, json
try:
    d = json.load(sys.stdin)
    print(d.get('old_string', ''))
except:
    print('')
" 2>/dev/null)

if echo "$OLD_STRING" | grep -qE "@Test|assertThat|assertEquals|assertThatThrownBy|verify\(|whenever\("; then
  echo "🚫 [테스트 보호] 기존 테스트 코드 수정이 차단되었습니다." >&2
  echo "   파일: $FILE_PATH" >&2
  echo "   기존 테스트 메서드를 변경하지 마세요." >&2
  echo "   새 테스트 추가는 파일 끝에 append 방식으로 허용됩니다." >&2
  exit 1
fi

# 추가(append) 작업으로 판단 → 허용
exit 0
