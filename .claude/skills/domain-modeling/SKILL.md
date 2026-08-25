---
name: domain-modeling
description: >
  memo-app의 domain 레이어(Aggregate, Value Object, 도메인 예외) 설계 및 구현.
  "도메인 모델 추가", "VO 만들어줘", "Aggregate 설계", "domain/ 수정" 요청 시 반드시 이 스킬을 사용할 것.
  domain-agent가 이 스킬을 주요 참조 가이드로 사용한다.
---

## 목표

이 프로젝트의 `domain/` 레이어는 외부에 의존하지 않는 순수 Kotlin 코드여야 한다.
이 스킬은 그 원칙을 일관되게 지키기 위한 패턴과 체크리스트를 제공한다.

## 디렉토리 구조

```
domain/
├── model/
│   ├── Memo.kt          ← Aggregate Root
│   ├── Label.kt         ← Aggregate Root
│   └── vo/
│       ├── MemoId.kt    ← @JvmInline value class
│       ├── LabelId.kt
│       └── MemoColor.kt ← enum (유한 집합)
└── exception/
    ├── MemoNotFoundException.kt
    └── LabelNotFoundException.kt
```

## Aggregate Root 패턴

```kotlin
class Memo private constructor(   // private constructor 필수
    val id: MemoId?,
    var title: String,
    // ...
) {
    companion object {
        fun create(title: String, content: String): Memo {
            require(title.length <= 200) { "..." }  // 불변식 검증
            return Memo(id = null, title = title.trim(), ...)
        }

        fun restore(id: MemoId, title: String, ...): Memo =
            Memo(id = id, title = title, ...)     // DB 복원: 검증 생략
    }

    // 도메인 행위 — 상태 변경은 메서드로
    fun pin() { pinned = true; updatedAt = LocalDateTime.now() }
    fun addLabel(labelId: LabelId) { _labelIds.add(labelId) }
}
```

## Value Object 패턴

```kotlin
// ID: @JvmInline value class
@JvmInline
value class MemoId(val value: Long) {
    init { require(value >= 0) { "MemoId must be non-negative" } }
}

// 유한 집합: enum
enum class MemoColor(val hex: String) {
    DEFAULT("#ffffff"), RED("#f28b82"), ...;
    companion object {
        fun fromHex(hex: String): MemoColor =
            entries.find { it.hex.equals(hex, ignoreCase = true) } ?: DEFAULT
    }
}
```

## 도메인 예외

```kotlin
class MemoNotFoundException(id: Long) : RuntimeException("Memo not found: id=$id")
```
- `RuntimeException` 상속, Spring 어노테이션 없음.
- `GlobalExceptionHandler`에서 HTTP 상태 코드로 매핑.

## 금지 사항 (체크리스트)

- [ ] `import org.springframework.*` — domain 레이어에 절대 금지
- [ ] `import jakarta.persistence.*` — domain 레이어에 절대 금지
- [ ] public constructor로 Aggregate 생성 — `private constructor` + 팩토리 메서드 필수
- [ ] 서비스에서 `memo.title = "..."` 직접 필드 수정 — 도메인 메서드 사용 필수
