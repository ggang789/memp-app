---
name: feature-dev
description: >
  memo-app에 새 기능을 헥사고날 아키텍처(domain → application → adapter) 순서로 구현하는 오케스트레이터.
  "기능 추가", "새 기능 만들어줘", "~을 구현해줘", "API 추가", "다시 실행", "재실행",
  "이전 결과 기반으로 수정", "기능 업데이트" 요청 시 반드시 이 스킬을 사용할 것.
  단순 질문이나 단일 파일 수정은 직접 응답 가능.
---

## 실행 모드: 하이브리드

- **Phase 1 (domain + application)**: 에이전트 팀 — domain-agent ↔ application-agent 협업
- **Phase 2 (adapter)**: 서브 에이전트 — adapter-agent 독립 실행
- **Phase 3 (QA)**: 서브 에이전트 — qa-agent 독립 실행

에이전트 정의 파일: `.claude/agents/`
모든 Agent 호출: `model: "opus"` 적용

---

## Phase 0: 컨텍스트 확인

`_workspace/` 존재 여부와 사용자 요청 유형을 파악한다:

- `_workspace/` 없음 → **초기 실행** (Phase 1부터)
- `_workspace/` 있음 + "다시", "수정", "보완" → **부분 재실행** (해당 Phase만)
- `_workspace/` 있음 + 새 기능 요청 → `_workspace/`를 `_workspace_prev/`로 이동 후 **새 실행**

---

## Phase 1: 도메인 + 애플리케이션 (에이전트 팀)

**실행 모드:** 에이전트 팀

두 에이전트를 팀으로 구성한다. domain-agent가 먼저 도메인 모델을 설계하고,
application-agent가 포트 인터페이스를 설계한다. 불명확한 부분은 SendMessage로 직접 협의한다.

**오케스트레이터 지시:**

1. domain-agent에게 기능 요구사항 전달, 도메인 모델 설계 및 구현 요청
2. domain-agent 완료 후 (`_workspace/01_domain.md` 생성) application-agent 작업 시작
3. application-agent에게 `_workspace/01_domain.md` 경로 전달, UseCase·Port 인터페이스 설계 요청
4. 양 에이전트 모두 완료 확인 후 Phase 2로 이동

**데이터 전달:**
- domain-agent → `_workspace/01_domain.md`
- application-agent → `_workspace/02_application.md`

---

## Phase 2: 어댑터 구현 (서브 에이전트)

**실행 모드:** 서브 에이전트

adapter-agent를 서브 에이전트로 호출한다.

**입력:** `_workspace/01_domain.md`, `_workspace/02_application.md`
**지시:**
- `adapter-impl` 스킬을 참조하여 웹 어댑터, JPA 어댑터를 구현한다.
- 완료 후 `_workspace/03_adapter.md`를 작성한다.

**데이터 전달:** `_workspace/03_adapter.md`

---

## 테스트 작성 규칙 (모든 Phase 공통)

**기존 테스트 파일(`src/test/` 하위)은 절대 수정하거나 삭제하지 않는다.**
새 기능에 대한 테스트가 필요하면 반드시 **새 파일**을 추가한다.

이유: 기존 테스트는 이미 검증된 동작의 계약이다. 임의로 수정하면 회귀를 탐지할 수 없게 된다.
기존 테스트를 변경해야 할 상황(예: 인터페이스 변경으로 컴파일 에러)이 생기면
작업을 중단하고 사용자에게 상황을 설명하고 명시적 승인을 받은 후 진행한다.

> 이 규칙은 `.claude/hooks/guard-tests.sh`로 기술적으로도 강제된다.

---

## Phase 3: QA 검증 (서브 에이전트)

**실행 모드:** 서브 에이전트

qa-agent를 서브 에이전트로 호출한다.

**입력:** `_workspace/03_adapter.md`
**지시:**
- `build-verify` 스킬을 참조하여 빌드 검증 + API 스모크 테스트를 수행한다.
- 완료 후 `_workspace/04_qa.md`를 작성한다.

---

## Phase 4: 결과 종합 및 보고

1. `_workspace/04_qa.md` 읽기
2. 사용자에게 요약 보고:
   - 구현된 기능 목록
   - 추가/수정된 파일 목록
   - QA 결과 (빌드 성공 여부, API 테스트 통과율)
   - 발견된 이슈 (있을 경우)
3. 이슈가 있으면 수정 방향 제안 및 재실행 여부 확인

---

## 에러 핸들링

- Phase 1 블로킹: domain-agent와 application-agent가 합의하지 못하면 오케스트레이터가 중재한다.
- Phase 2 실패: `_workspace/03_adapter.md`의 이슈 섹션을 확인하고 필요 시 adapter-agent를 재호출한다.
- Phase 3 빌드 실패: qa-agent 보고서의 오류 메시지를 기반으로 adapter-agent 또는 application-agent에 수정 요청.

---

## 테스트 시나리오

**정상 흐름:**
1. "메모에 이미지 URL 필드를 추가해줘" 요청
2. domain-agent: Memo 도메인에 `imageUrl: String?` 추가
3. application-agent: 유스케이스 Command에 `imageUrl` 추가
4. adapter-agent: DTO, JPA Entity에 필드 추가
5. qa-agent: 빌드 성공 + POST `/api/memos` 응답에 `imageUrl` 존재 확인

**에러 흐름:**
1. "메모에 첨부파일 기능 추가" 요청 → 빌드 실패
2. qa-agent가 컴파일 오류 보고
3. 오케스트레이터가 오류 원인 분석 후 해당 에이전트 재호출
