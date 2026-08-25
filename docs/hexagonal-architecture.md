# 헥사고날 아키텍처 (Hexagonal Architecture)

> 이 문서는 memo-app의 실제 코드를 기준으로 헥사고날 아키텍처의 구조와 원칙을 설명합니다.

---

## 목차

1. [개념과 목표](#1-개념과-목표)
2. [전체 구조 개요](#2-전체-구조-개요)
3. [도메인 레이어 (Domain Layer)](#3-도메인-레이어-domain-layer)
4. [애플리케이션 레이어 (Application Layer)](#4-애플리케이션-레이어-application-layer)
5. [포트 (Ports)](#5-포트-ports)
6. [어댑터 (Adapters)](#6-어댑터-adapters)
7. [의존성 방향과 규칙](#7-의존성-방향과-규칙)
8. [요청 흐름 전체 추적](#8-요청-흐름-전체-추적)
9. [DDD와의 결합](#9-ddd와의-결합)
10. [자주 하는 실수](#10-자주-하는-실수)

---

## 1. 개념과 목표

헥사고날 아키텍처(Hexagonal Architecture)는 Alistair Cockburn이 제안한 아키텍처 패턴으로,
**포트와 어댑터 아키텍처(Ports and Adapters)**라고도 부른다.

### 핵심 아이디어

애플리케이션의 **비즈니스 로직(도메인)**을 외부 세계(HTTP, DB, UI, 메시지 브로커 등)로부터
완전히 격리시킨다. 외부와의 연결은 오직 **포트(인터페이스)**를 통해서만 이루어지며,
실제 연결 구현체는 **어댑터**가 담당한다.

```
외부 세계 ─── Adapter ─── Port(Interface) ─── Application ─── Domain
   (HTTP)       (Controller)  (UseCase)          (Service)      (Memo, Label)
   (DB)         (JPA Adapter) (Load/SavePort)
```

### 이 구조가 필요한 이유

| 문제 상황 | 헥사고날 아키텍처의 해결 |
|----------|----------------------|
| JPA 어노테이션이 도메인 모델에 섞임 | 도메인 모델과 JPA Entity를 별개 클래스로 분리 |
| 테스트할 때 DB가 항상 필요함 | 포트를 Mock으로 교체하면 도메인 로직만 단위 테스트 가능 |
| DB를 MySQL로 바꾸면 도메인도 수정해야 함 | 어댑터만 교체하면 됨. 도메인·애플리케이션 코드 무변경 |
| 컨트롤러가 서비스 내부를 직접 알고 있음 | 컨트롤러는 UseCase 인터페이스만 앎. 구현체 교체 가능 |

---

## 2. 전체 구조 개요

### 패키지 구조

```
com.example.memo/
│
├── domain/                          ← 핵심. 외부 의존성 제로
│   ├── model/
│   │   ├── Memo.kt                  (Aggregate Root)
│   │   ├── Label.kt                 (Aggregate Root)
│   │   └── vo/
│   │       ├── MemoId.kt            (Value Object)
│   │       ├── LabelId.kt           (Value Object)
│   │       └── MemoColor.kt         (Value Object - enum)
│   └── exception/
│       ├── MemoNotFoundException.kt
│       └── LabelNotFoundException.kt
│
├── application/                     ← 유스케이스 조율
│   ├── port/
│   │   ├── in/                      ← Inbound Port (UseCase 인터페이스)
│   │   │   ├── memo/
│   │   │   │   ├── CreateMemoUseCase.kt
│   │   │   │   ├── UpdateMemoUseCase.kt
│   │   │   │   ├── DeleteMemoUseCase.kt
│   │   │   │   └── GetMemoUseCase.kt
│   │   │   └── label/
│   │   │       ├── CreateLabelUseCase.kt
│   │   │       ├── UpdateLabelUseCase.kt
│   │   │       ├── DeleteLabelUseCase.kt
│   │   │       └── GetLabelUseCase.kt
│   │   └── out/                     ← Outbound Port (Repository 인터페이스)
│   │       ├── memo/
│   │       │   ├── LoadMemoPort.kt
│   │       │   └── SaveMemoPort.kt
│   │       └── label/
│   │           ├── LoadLabelPort.kt
│   │           └── SaveLabelPort.kt
│   └── service/
│       ├── MemoService.kt           (UseCase 구현 + Port 호출)
│       └── LabelService.kt
│
└── adapter/                         ← 외부와의 연결
    ├── in/
    │   └── web/                     ← Primary Adapter (HTTP 요청 수신)
    │       ├── MemoController.kt
    │       ├── LabelController.kt
    │       ├── GlobalExceptionHandler.kt
    │       └── dto/
    │           ├── MemoDto.kt
    │           └── LabelDto.kt
    └── out/
        └── persistence/             ← Secondary Adapter (DB 접근)
            ├── MemoRepositoryAdapter.kt
            ├── LabelRepositoryAdapter.kt
            ├── MemoJpaRepository.kt
            ├── LabelJpaRepository.kt
            └── entity/
                ├── MemoJpaEntity.kt
                └── LabelJpaEntity.kt
```

### 레이어별 역할 한 줄 요약

| 레이어 | 역할 | Spring 어노테이션 |
|--------|------|------------------|
| **Domain** | 비즈니스 규칙, 상태 변경 행위 | 없음 (순수 Kotlin) |
| **Application** | 유스케이스 조율, 트랜잭션 경계 | `@Service`, `@Transactional` |
| **Adapter (In)** | HTTP 요청 수신 → UseCase 호출 | `@RestController` |
| **Adapter (Out)** | UseCase 요청 → DB 접근 | `@Component` |

---

## 3. 도메인 레이어 (Domain Layer)

도메인 레이어는 이 시스템의 심장부다. **Spring도, JPA도, HTTP도 모른다.**
오직 비즈니스 규칙과 상태만 표현한다.

### 3-1. Aggregate Root

Aggregate는 하나의 일관성 단위다. 외부에서는 Aggregate Root를 통해서만 내부 상태를 변경할 수 있다.

```kotlin
// Memo.kt
class Memo private constructor(        // ① private constructor — 직접 생성 금지
    val id: MemoId?,                   // ② Value Object로 감싼 ID
    var title: String,
    var content: String,
    var color: MemoColor,              // ② Value Object (enum)
    var pinned: Boolean,
    var archived: Boolean,
    private val _labelIds: MutableSet<LabelId>,  // ③ 내부 상태는 private
    val createdAt: LocalDateTime,
    var updatedAt: LocalDateTime,
) {
    // ④ 외부에는 불변 뷰만 노출
    val labelIds: Set<LabelId> get() = _labelIds.toSet()

    companion object {
        // ⑤ 팩토리 메서드 create() — 새 메모 생성 (불변식 검증 포함)
        fun create(title: String, content: String, color: MemoColor = MemoColor.DEFAULT): Memo {
            val now = LocalDateTime.now()
            return Memo(id = null, title = title.trim(), ...)
        }

        // ⑥ 팩토리 메서드 restore() — DB에서 복원 (검증 생략, id 존재)
        fun restore(id: MemoId, title: String, ...): Memo =
            Memo(id = id, title = title, ...)
    }

    // ⑦ 도메인 행위 — 상태 변경은 메서드로만
    fun pin() {
        pinned = true
        updatedAt = LocalDateTime.now()   // updatedAt 자동 갱신
    }

    fun archive() {
        archived = true
        pinned = false                    // 보관 시 고정 해제 — 비즈니스 규칙
        updatedAt = LocalDateTime.now()
    }

    fun addLabel(labelId: LabelId) {
        _labelIds.add(labelId)
        updatedAt = LocalDateTime.now()
    }
}
```

**핵심 포인트:**

- `create()`: 새로 만들 때 사용. `require()`로 불변식을 검증한다.
- `restore()`: DB에서 꺼낼 때 사용. 이미 저장된 데이터이므로 검증 불필요.
- 비즈니스 규칙(보관 시 고정 해제)이 메서드 안에 캡슐화되어 있다.
- 서비스에서 `memo.pinned = true`처럼 필드를 직접 바꾸지 않는다.

### 3-2. Value Object

값 객체는 식별자 대신 값 자체가 동등성의 기준인 객체다.

**ID — @JvmInline value class:**

```kotlin
// MemoId.kt
@JvmInline
value class MemoId(val value: Long) {
    init {
        require(value >= 0) { "MemoId must be non-negative" }
    }
}
```

`Long` 대신 `MemoId`를 사용하면 컴파일 타임에 `MemoId`와 `LabelId`를 혼동하는 실수를 방지한다.
`@JvmInline`으로 런타임 오버헤드 없이 `Long`과 동일하게 동작한다.

```kotlin
// 이 코드는 컴파일 에러 — LabelId를 MemoId 자리에 넣을 수 없다
fun findMemo(id: MemoId): Memo?
findMemo(LabelId(1L))  // Type mismatch!
```

**유한 집합 — enum:**

```kotlin
// MemoColor.kt
enum class MemoColor(val hex: String) {
    DEFAULT("#ffffff"),
    RED("#f28b82"),
    YELLOW("#fff475"),
    ...;

    companion object {
        // 문자열 "#fff475" → MemoColor.YELLOW 로 변환
        // 알 수 없는 값이면 DEFAULT 반환 (예외 없이 안전하게 처리)
        fun fromHex(hex: String): MemoColor =
            entries.find { it.hex.equals(hex, ignoreCase = true) } ?: DEFAULT
    }
}
```

### 3-3. 도메인 예외

```kotlin
// MemoNotFoundException.kt
class MemoNotFoundException(id: Long) : RuntimeException("Memo not found: id=$id")
```

Spring 어노테이션 없는 순수 Kotlin 클래스. `GlobalExceptionHandler`에서 HTTP 404로 매핑한다.

---

## 4. 애플리케이션 레이어 (Application Layer)

애플리케이션 레이어는 **"무엇을 할 것인가"를 정의하고 조율**한다.
도메인 객체의 메서드를 호출하고, 포트를 통해 외부(DB 등)와 통신하며, 트랜잭션 경계를 설정한다.

### 4-1. Application Service

```kotlin
// MemoService.kt
@Service
@Transactional                          // ① 기본: 쓰기 트랜잭션
class MemoService(
    private val loadMemoPort: LoadMemoPort,     // ② 인터페이스 주입 (구현체 모름)
    private val saveMemoPort: SaveMemoPort,
    private val loadLabelPort: LoadLabelPort,
) : CreateMemoUseCase,                  // ③ UseCase 인터페이스 구현
    UpdateMemoUseCase,
    DeleteMemoUseCase,
    GetMemoUseCase {

    override fun create(command: CreateMemoUseCase.Command): Memo {
        validateLabelIds(command.labelIds)          // 유효성 검증

        val memo = Memo.create(                     // 도메인 팩토리 메서드 호출
            title = command.title,
            content = command.content,
            color = MemoColor.fromHex(command.colorHex),
        )
        command.labelIds.forEach { memo.addLabel(LabelId(it)) }  // 도메인 행위 호출

        return saveMemoPort.save(memo)              // 포트를 통해 저장 (DB 모름)
    }

    override fun update(command: UpdateMemoUseCase.Command): Memo {
        val memo = loadMemoPort.findById(command.id)    // 포트를 통해 조회
            ?: throw MemoNotFoundException(command.id)  // 없으면 도메인 예외

        memo.update(...)         // 도메인 행위
        if (command.pinned) memo.pin() else memo.unpin()

        return saveMemoPort.save(memo)
    }

    @Transactional(readOnly = true)    // ④ 읽기 전용 트랜잭션 (성능 최적화)
    override fun getAll(): List<Memo> = loadMemoPort.findAll()
}
```

**핵심 포인트:**

- `MemoService`는 `LoadMemoPort`, `SaveMemoPort` 인터페이스를 주입받는다. JPA를 모른다.
- `Memo.create()`, `memo.pin()` 등 도메인 메서드를 호출해 상태를 바꾼다. 직접 필드를 수정하지 않는다.
- 읽기 전용 메서드에 `@Transactional(readOnly = true)`를 붙여 DB 최적화를 유도한다.

---

## 5. 포트 (Ports)

포트는 **인터페이스**다. 애플리케이션 레이어가 외부와 소통하는 계약서 역할을 한다.
크게 **인바운드 포트(Inbound Port)**와 **아웃바운드 포트(Outbound Port)**로 나뉜다.

### 5-1. 인바운드 포트 (Inbound Port / UseCase)

외부(HTTP 요청)가 애플리케이션을 호출하는 진입점이다.
컨트롤러는 이 인터페이스만 알면 된다.

```kotlin
// CreateMemoUseCase.kt
interface CreateMemoUseCase {

    // Command 객체: 여러 파라미터를 하나로 묶음
    // HTTP 파라미터, gRPC 필드 등 외부 표현과 분리된 애플리케이션 입력 모델
    data class Command(
        val title: String,
        val content: String,
        val colorHex: String,
        val labelIds: Set<Long>,
    )

    fun create(command: Command): Memo
}
```

**Command 객체를 쓰는 이유:**
- 메서드 파라미터가 늘어나도 인터페이스 시그니처가 변하지 않는다.
- HTTP Request DTO와 UseCase 입력 모델을 분리할 수 있다.
- 향후 Validation 어노테이션을 Command에 추가해도 UseCase 인터페이스는 영향 없다.

### 5-2. 아웃바운드 포트 (Outbound Port / Repository Interface)

애플리케이션이 외부(DB)를 호출하는 출구다.
애플리케이션 레이어에 인터페이스가 정의되고, 구현은 어댑터 레이어에 있다.

```kotlin
// LoadMemoPort.kt — 읽기 포트
interface LoadMemoPort {
    fun findById(id: Long): Memo?
    fun findAll(): List<Memo>
    fun search(keyword: String): List<Memo>
}

// SaveMemoPort.kt — 쓰기 포트
interface SaveMemoPort {
    fun save(memo: Memo): Memo
    fun delete(id: Long)
}
```

**읽기/쓰기를 분리하는 이유 (CQRS 방향):**
- 읽기 전용 트랜잭션에 `LoadMemoPort`만 주입하면 실수로 `save()`를 호출하는 것을 방지한다.
- 읽기와 쓰기의 DB 전략을 독립적으로 바꿀 수 있다.

### 5-3. 포트 위치 규칙

```
application/
└── port/
    ├── in/    ← 인바운드 포트: "애플리케이션이 외부에게 제공하는 기능"
    │          ← UseCase 인터페이스가 여기 있음
    └── out/   ← 아웃바운드 포트: "애플리케이션이 외부에 요청하는 기능"
               ← Repository 인터페이스가 여기 있음
```

---

## 6. 어댑터 (Adapters)

어댑터는 **포트의 실제 구현체**다. 외부 기술(HTTP, JPA)을 포트 인터페이스에 맞게 변환한다.
크게 **인바운드 어댑터(Primary Adapter)**와 **아웃바운드 어댑터(Secondary Adapter)**로 나뉜다.

### 6-1. 인바운드 어댑터 — REST 컨트롤러

HTTP 요청을 받아 UseCase를 호출한다.

```kotlin
// MemoController.kt
@RestController
@RequestMapping("/api/memos")
class MemoController(
    // ① UseCase 인터페이스를 주입받는다. MemoService를 직접 주입하지 않는다.
    private val createMemoUseCase: CreateMemoUseCase,
    private val getMemoUseCase: GetMemoUseCase,
    ...
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateMemoRequest): MemoResponse {
        // ② HTTP Request DTO → UseCase Command 변환
        val memo = createMemoUseCase.create(
            CreateMemoUseCase.Command(
                title = request.title,
                content = request.content,
                colorHex = request.colorHex,
                labelIds = request.labelIds,
            )
        )
        // ③ 도메인 모델 → HTTP Response DTO 변환
        return MemoResponse.from(memo, labels)
    }
}
```

**DTO 구조:**

```kotlin
// Request DTO: HTTP 입력 모델. Bean Validation 적용.
data class CreateMemoRequest(
    @field:Size(max = 200) val title: String = "",
    val content: String = "",
    val colorHex: String = "#ffffff",
    val labelIds: Set<Long> = emptySet(),
)

// Response DTO: HTTP 출력 모델. from() 팩토리 메서드로 도메인 모델에서 변환.
data class MemoResponse(
    val id: Long,
    val title: String,
    ...
) {
    companion object {
        fun from(memo: Memo, labels: List<LabelResponse>) = MemoResponse(
            id = memo.id!!.value,   // Value Object 언래핑
            title = memo.title,
            ...
        )
    }
}
```

**예외 매핑 — GlobalExceptionHandler:**

도메인 예외가 컨트롤러 밖으로 나가면 이 핸들러가 HTTP 응답으로 변환한다.

```kotlin
@RestControllerAdvice
class GlobalExceptionHandler {
    @ExceptionHandler(MemoNotFoundException::class)
    fun handleNotFound(ex: RuntimeException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.message ?: "Not found")
}
```

도메인 예외(`MemoNotFoundException`)는 Spring을 전혀 모른다. HTTP 상태 코드로의 매핑은
어댑터 레이어(`GlobalExceptionHandler`)에서만 이루어진다.

### 6-2. 아웃바운드 어댑터 — JPA 영속성

아웃바운드 어댑터는 3개의 파일로 역할이 분리된다.

| 파일 | 역할 |
|------|------|
| `MemoJpaEntity.kt` | JPA 어노테이션 보유. 도메인 모델과 별개 클래스. |
| `MemoJpaRepository.kt` | Spring Data JPA 인터페이스. 쿼리 메서드만 선언. |
| `MemoRepositoryAdapter.kt` | `LoadMemoPort` + `SaveMemoPort` 구현체. 변환 담당. |

**JPA Entity (도메인 모델과 분리):**

```kotlin
// MemoJpaEntity.kt — JPA 어노테이션 전담
@Entity
@Table(name = "memos")
class MemoJpaEntity(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false, length = 200)
    var title: String,

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "memo_labels", ...)
    val labels: MutableSet<LabelJpaEntity> = mutableSetOf(),

    @CreationTimestamp
    val createdAt: LocalDateTime = LocalDateTime.now(),
    ...
)
```

도메인 모델(`Memo.kt`)과 JPA Entity(`MemoJpaEntity.kt`)는 **별개의 클래스**다.
`Memo`에는 `@Entity`, `@Column` 같은 JPA 어노테이션이 없다.

**Repository Adapter (포트 구현 + 변환):**

```kotlin
// MemoRepositoryAdapter.kt
@Component
class MemoRepositoryAdapter(
    private val memoJpaRepository: MemoJpaRepository,
    private val labelJpaRepository: LabelJpaRepository,
) : LoadMemoPort, SaveMemoPort {   // ← 포트 인터페이스 구현

    override fun findById(id: Long): Memo? =
        memoJpaRepository.findById(id)
            .map { it.toDomain() }   // JPA Entity → 도메인 모델 변환
            .orElse(null)

    override fun save(memo: Memo): Memo {
        val entity = buildEntity(memo)           // 도메인 모델 → JPA Entity 변환
        return memoJpaRepository.save(entity).toDomain()
    }

    // 변환 함수: private extension function
    private fun MemoJpaEntity.toDomain(): Memo = Memo.restore(
        id = MemoId(id),
        title = title,
        color = MemoColor.fromHex(color),
        labelIds = labels.map { LabelId(it.id) }.toSet(),
        ...
    )
}
```

`toDomain()`은 JPA Entity를 도메인 모델로 변환한다. `Memo.restore()`를 사용해
도메인 팩토리 메서드를 통해서만 도메인 객체를 만든다.

---

## 7. 의존성 방향과 규칙

헥사고날 아키텍처에서 **의존성은 항상 바깥에서 안으로** 흐른다.

```
adapter/in  →  application  →  domain
adapter/out →  application  →  domain
               (Port 통해)
```

어댑터가 포트(인터페이스)에 의존하고, 포트의 구현체(어댑터)를 Spring이 주입한다.
이것이 **의존성 역전 원칙(DIP)**의 핵심이다.

```
[MemoController]         [MemoService]           [MemoRepositoryAdapter]
   implements              implements                  implements
[컨트롤러 없음]       [CreateMemoUseCase]         [LoadMemoPort, SaveMemoPort]
                          (Port In)                     (Port Out 구현)

                     MemoService가 주입받는 것:
                     LoadMemoPort ← 인터페이스 (application/port/out)
                                   ↑ 구현체는 MemoRepositoryAdapter (adapter/out)
```

### 의존성 규칙 요약

| 레이어 | 의존 가능한 대상 | 의존 금지 대상 |
|--------|----------------|--------------|
| **Domain** | 없음 (순수 Kotlin) | Spring, JPA, 다른 레이어 전부 |
| **Application** | Domain, Port 인터페이스 | Adapter (Controller, JPA) |
| **Adapter (In)** | Application Port In (UseCase) | Domain 직접 조작, Adapter Out |
| **Adapter (Out)** | Application Port Out, Domain | Adapter In (Controller) |

---

## 8. 요청 흐름 전체 추적

`POST /api/memos` — 메모 생성 요청을 처음부터 끝까지 따라가보자.

```
① HTTP POST /api/memos {"title": "학습 메모", "colorHex": "#fff475", "labelIds": [1]}
        ↓
② MemoController.create(request: CreateMemoRequest)
   - @Valid로 입력값 검증 (title 200자 이하 등)
   - CreateMemoRequest → CreateMemoUseCase.Command 변환
        ↓
③ CreateMemoUseCase.create(command)          ← 인바운드 포트 호출
        ↓
④ MemoService.create(command)               ← 포트 구현체 (서비스)
   - loadLabelPort.findByIds([1]) 호출      → LoadLabelPort 아웃바운드 포트
   - Memo.create("학습 메모", ...) 호출     → 도메인 팩토리 메서드
   - memo.addLabel(LabelId(1)) 호출        → 도메인 행위
   - saveMemoPort.save(memo) 호출           → SaveMemoPort 아웃바운드 포트
        ↓
⑤ LabelRepositoryAdapter.findByIds([1])    ← 아웃바운드 포트 구현체
   - labelJpaRepository.findByIdIn([1])    → Spring Data JPA
   - LabelJpaEntity → Label (toDomain)
        ↓
⑥ MemoRepositoryAdapter.save(memo)         ← 아웃바운드 포트 구현체
   - Memo → MemoJpaEntity 변환
   - memoJpaRepository.save(entity)        → Spring Data JPA → H2 DB INSERT
   - MemoJpaEntity → Memo (toDomain)
        ↓
⑦ MemoService → 저장된 Memo 반환
        ↓
⑧ MemoController
   - Memo → MemoResponse 변환 (from())
        ↓
⑨ HTTP 201 Created {"id": 1, "title": "학습 메모", ...}
```

각 단계에서 **변환**이 일어난다:

```
HTTP JSON  →  Request DTO  →  Command  →  Domain Model  →  JPA Entity  →  DB
           ←  Response DTO ←           ←  Domain Model  ←  JPA Entity  ←
```

---

## 9. DDD와의 결합

이 프로젝트는 헥사고날 아키텍처와 DDD(Domain-Driven Design)를 함께 사용한다.

### DDD 개념이 코드에 반영된 위치

| DDD 개념 | 코드 위치 | 예시 |
|----------|----------|------|
| **Aggregate Root** | `domain/model/*.kt` | `Memo`, `Label` |
| **Value Object** | `domain/model/vo/` | `MemoId`, `MemoColor` |
| **Factory Method** | Aggregate의 `companion object` | `Memo.create()`, `Memo.restore()` |
| **Domain Event** | (미구현, 확장 가능) | `MemoCreated`, `MemoArchived` |
| **Repository** | `application/port/out/` | `LoadMemoPort`, `SaveMemoPort` |
| **Application Service** | `application/service/` | `MemoService` |

### Aggregate의 경계

`Memo`는 `LabelId`(식별자)만 보유하고, `Label` 객체를 직접 보유하지 않는다.
이는 두 Aggregate가 서로 독립적으로 유지되도록 하기 위한 DDD의 **Aggregate 경계** 설계다.

```kotlin
// 잘못된 설계 — Memo가 Label Aggregate를 직접 소유
class Memo(val labels: MutableSet<Label>)   // ← Aggregate 경계 위반

// 올바른 설계 — Memo는 LabelId(식별자)만 참조
class Memo(private val _labelIds: MutableSet<LabelId>)  // ← Aggregate 경계 준수
```

---

## 10. 자주 하는 실수

### ❌ 도메인 모델에 JPA 어노테이션 추가

```kotlin
// 잘못됨
@Entity
class Memo(
    @Id val id: Long,
    @Column var title: String,
)
```

도메인 모델이 JPA에 종속된다. DB를 MongoDB로 바꾸면 도메인도 바꿔야 한다.
→ **JPA Entity는 별도 클래스(`MemoJpaEntity`)로 분리한다.**

---

### ❌ 컨트롤러에서 Service 직접 주입

```kotlin
// 잘못됨
class MemoController(
    private val memoService: MemoService,  // 구현체 직접 주입
)
```

서비스 내부 구현이 바뀌면 컨트롤러도 영향을 받는다.
→ **UseCase 인터페이스를 주입한다.**

```kotlin
// 올바름
class MemoController(
    private val createMemoUseCase: CreateMemoUseCase,
    private val getMemoUseCase: GetMemoUseCase,
)
```

---

### ❌ 서비스에서 도메인 필드 직접 수정

```kotlin
// 잘못됨
fun pinMemo(id: Long) {
    val memo = loadMemoPort.findById(id)!!
    memo.pinned = true          // 필드 직접 수정
    memo.updatedAt = LocalDateTime.now()
    saveMemoPort.save(memo)
}
```

비즈니스 규칙(보관 시 고정 해제 등)이 서비스에 흩어진다.
→ **도메인 메서드를 호출한다.**

```kotlin
// 올바름
fun pinMemo(id: Long) {
    val memo = loadMemoPort.findById(id)!!
    memo.pin()                  // 도메인 행위 — updatedAt도 memo 안에서 처리
    saveMemoPort.save(memo)
}
```

---

### ❌ 도메인 레이어에 Spring import

```kotlin
// 잘못됨
package com.example.memo.domain.model

import org.springframework.stereotype.Component  // ← 금지
```

도메인이 Spring에 종속된다. Spring 없이 순수 Kotlin으로 테스트할 수 없게 된다.
→ **domain/ 패키지에는 Spring, JPA import가 없어야 한다.**
