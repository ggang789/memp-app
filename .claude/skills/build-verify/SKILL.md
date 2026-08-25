---
name: build-verify
description: >
  memo-app 빌드 검증 및 API 스모크 테스트.
  "빌드 확인", "API 테스트", "동작 확인", "서버 기동해서 확인" 요청 시 반드시 이 스킬을 사용할 것.
  qa-agent가 이 스킬을 참조한다.
---

## 목표

코드가 컴파일되고, 서버가 뜨고, API가 기대대로 응답하는지 확인한다.
파일 존재 확인이나 코드 읽기만으로는 충분하지 않다. 실제로 실행한다.

## 환경

```
프로젝트 루트: /Users/dltpwls88/Documents/seajin/workspace/test-ai/memo-app
JAVA_HOME: ~/.sdkman/candidates/java/21.0.7-amzn
포트: 8080
```

## Step 1 — 빌드

```bash
cd {프로젝트루트}
JAVA_HOME=~/.sdkman/candidates/java/21.0.7-amzn ./gradlew build --no-daemon -q 2>&1 | tail -5
```

빌드 실패 시: 오류 전문을 기록하고 Step 2는 건너뛴다.

## Step 2 — 서버 기동

```bash
# 기존 프로세스 정리
pkill -f "memo-app" 2>/dev/null; sleep 1

# 백그라운드 기동
JAVA_HOME=~/.sdkman/candidates/java/21.0.7-amzn \
  ./gradlew bootRun --no-daemon > /tmp/memo-qa.log 2>&1 &

# 준비 대기 (최대 20초)
for i in $(seq 1 20); do
  curl -sf http://localhost:8080/api/labels > /dev/null 2>&1 && echo "ready:${i}s" && break
  sleep 1
done
```

## Step 3 — API 스모크 테스트

각 엔드포인트에 대해 다음 3개 케이스를 확인한다:

```bash
# 1) 정상 요청 → 200/201
curl -sf -X POST http://localhost:8080/api/{resource} \
  -H "Content-Type: application/json" \
  -d '{유효한 페이로드}' | jq '.id'   # id 필드 존재 확인

# 2) 잘못된 입력 → 400
curl -sw "%{http_code}" -o /dev/null -X POST http://localhost:8080/api/{resource} \
  -H "Content-Type: application/json" -d '{}'

# 3) 없는 ID → 404
curl -sw "%{http_code}" -o /dev/null http://localhost:8080/api/{resource}/99999
```

## Step 4 — 헥사고날 경계 검사

```bash
# domain에 Spring import 없어야 함
grep -r "import org.springframework" src/main/kotlin/com/example/memo/domain/ \
  && echo "VIOLATION" || echo "OK"

# 컨트롤러에 Service 직접 주입 없어야 함
grep -r "private val.*Service" src/main/kotlin/com/example/memo/adapter/in/web/ \
  && echo "VIOLATION" || echo "OK"

# JPA Entity에 도메인 import 없어야 함
grep -r "import com.example.memo.domain" \
  src/main/kotlin/com/example/memo/adapter/out/persistence/entity/ \
  && echo "VIOLATION" || echo "OK"
```

## 결과 기록

`_workspace/04_qa.md`에 아래 형식으로 기록:

```markdown
## 빌드
- 결과: 성공 / 실패
- 오류: (실패 시 전문)

## API 테스트
| 엔드포인트 | 케이스 | 기대 | 실제 | 결과 |
|-----------|--------|------|------|------|
| POST /api/memos | 정상 | 201 | 201 | PASS |

## 헥사고날 경계
- domain Spring import: OK / VIOLATION
- controller Service 직접주입: OK / VIOLATION

## 발견된 이슈
- (없으면 "없음")
```
