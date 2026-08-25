---
name: adapter-impl
description: >
  memo-app의 adapter 레이어(REST 컨트롤러, JPA 어댑터) 구현.
  "컨트롤러 추가", "API 만들어줘", "JPA 어댑터 수정", "adapter/ 구현" 요청 시 반드시 이 스킬을 사용할 것.
  adapter-agent가 이 스킬을 주요 참조 가이드로 사용한다.
---

## 목표

어댑터는 외부 세계(HTTP, DB)와 애플리케이션 사이의 번역자다.
도메인·애플리케이션 레이어는 어댑터를 모른다. 어댑터만 포트를 안다.

## 웹 어댑터 (adapter/in/web)

### 컨트롤러

```kotlin
@RestController
@RequestMapping("/api/memos")
class MemoController(
    private val createMemoUseCase: CreateMemoUseCase,  // ← UseCase 인터페이스 주입
    // Service 직접 주입 금지
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateMemoRequest): MemoResponse {
        val memo = createMemoUseCase.create(
            CreateMemoUseCase.Command(...)
        )
        return MemoResponse.from(memo, labels)
    }
}
```

### DTO 구조

```kotlin
// Request: Bean Validation 적용
data class CreateMemoRequest(
    @field:Size(max = 200) val title: String = "",
    val content: String = "",
    val colorHex: String = "#ffffff",
    val labelIds: Set<Long> = emptySet(),
)

// Response: from() 팩토리 메서드
data class MemoResponse(val id: Long, ...) {
    companion object {
        fun from(memo: Memo, labels: List<LabelResponse>) = MemoResponse(
            id = memo.id!!.value,
            ...
        )
    }
}
```

### 예외 매핑

`GlobalExceptionHandler`에 도메인 예외 → HTTP 상태 코드 매핑을 추가한다:

```kotlin
@ExceptionHandler(MemoNotFoundException::class)
fun handleNotFound(ex: RuntimeException): ProblemDetail =
    ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.message ?: "Not found")
```

## 영속성 어댑터 (adapter/out/persistence)

### 파일 역할 분리

| 파일 | 역할 |
|------|------|
| `*JpaEntity.kt` | JPA 어노테이션 보유. 도메인 모델과 별개 클래스 |
| `*JpaRepository.kt` | Spring Data JPA 인터페이스. 쿼리 메서드만 |
| `*RepositoryAdapter.kt` | Port 구현체. JPA Entity ↔ 도메인 모델 변환 |

### RepositoryAdapter 패턴

```kotlin
@Component
class MemoRepositoryAdapter(
    private val memoJpaRepository: MemoJpaRepository,
) : LoadMemoPort, SaveMemoPort {

    override fun findById(id: Long): Memo? =
        memoJpaRepository.findById(id).map { it.toDomain() }.orElse(null)

    override fun save(memo: Memo): Memo {
        val entity = ... // 도메인 → JPA Entity 변환
        return memoJpaRepository.save(entity).toDomain()
    }

    // 변환 함수: private extension function
    private fun MemoJpaEntity.toDomain(): Memo = Memo.restore(
        id = MemoId(id), title = title, ...
    )
}
```

## 금지 사항 (체크리스트)

- [ ] 컨트롤러에서 `*Service` 직접 주입 — UseCase 인터페이스만 허용
- [ ] JpaEntity에 도메인 로직 — 단순 데이터 컨테이너여야 함
- [ ] 도메인 모델에 JPA 어노테이션 추가
- [ ] RepositoryAdapter에서 도메인 Port 없이 JpaRepository 직접 노출
