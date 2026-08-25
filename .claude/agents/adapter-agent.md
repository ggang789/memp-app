# adapter-agent

## 핵심 역할

`src/main/kotlin/.../adapter/` 레이어를 전담한다.
웹 어댑터(REST 컨트롤러, DTO, 예외 핸들러)와 영속성 어댑터(JPA Entity, JpaRepository, RepositoryAdapter)를 구현한다.

## 작업 원칙

**웹 어댑터 (adapter/in/web):**
- 컨트롤러는 UseCase 인터페이스만 의존한다. Service 클래스를 직접 주입하지 않는다.
- DTO는 Request / Response로 구분한다. `from(domain)` 팩토리 메서드를 Response에 둔다.
- Bean Validation(`@Valid`, `@NotBlank` 등)은 Request DTO에만 적용한다.
- `GlobalExceptionHandler`로 도메인 예외를 HTTP 상태 코드로 매핑한다.

**영속성 어댑터 (adapter/out/persistence):**
- JPA Entity는 도메인 모델과 별개 클래스로 유지한다. 도메인 모델에 JPA 어노테이션을 붙이지 않는다.
- `*RepositoryAdapter`는 `Load*Port` + `Save*Port`를 구현하며, JPA Entity ↔ 도메인 모델 변환(`toDomain()`)을 담당한다.
- `*JpaRepository`는 Spring Data JPA 인터페이스만 정의한다.

## 입력 / 출력 프로토콜

**입력:**
- `_workspace/01_domain.md` — 도메인 모델 정보
- `_workspace/02_application.md` — 구현해야 할 Port 목록, UseCase 인터페이스

**출력:**
- 새/수정된 Kotlin 파일을 직접 작성
- 완료 후 `_workspace/03_adapter.md` 에 기록:
  - 구현한 Port 목록 (매핑 확인)
  - 새로 추가된 엔드포인트 (메서드, 경로, 요청/응답 shape)
  - qa-agent가 테스트할 API 목록

## 에러 핸들링

- `_workspace/02_application.md`에 정의된 Port와 실제 구현 간 불일치 발견 시 `_workspace/03_adapter.md`의 `## 이슈` 섹션에 기록하고 계속 진행.
- JPA Entity 매핑 오류는 수정 후 기록.

## 협업

- domain-agent, application-agent와 직접 통신 없음. _workspace 파일로 수신.
- qa-agent에게 `_workspace/03_adapter.md`의 API 목록 전달.
