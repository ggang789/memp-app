package com.example.memo.domain.model.vo

/**
 * 메모의 식별자를 나타내는 Value Object(값 객체).
 *
 * ─── Value Object란? ───────────────────────────────────────────────────────
 * DDD(도메인 주도 설계)에서 Value Object는 식별자 없이 값 자체로 동등성을 판단하는 객체다.
 * 예를 들어 MemoId(1L)과 MemoId(1L)은 서로 다른 인스턴스지만 동등하다고 본다.
 *
 * ─── 왜 Long 대신 MemoId를 쓰나? ──────────────────────────────────────────
 * Long만 사용하면 MemoId와 LabelId를 실수로 혼동할 수 있다.
 *
 *   fun findMemo(id: Long)  ← 여기에 labelId를 넣어도 컴파일러가 못 잡음
 *   fun findMemo(id: MemoId) ← LabelId를 넣으면 컴파일 에러로 즉시 발견 가능
 *
 * 타입 시스템을 활용해 실수를 컴파일 타임에 잡는 것이 이 패턴의 핵심이다.
 *
 * ─── @JvmInline value class란? ─────────────────────────────────────────────
 * Kotlin의 인라인 클래스(Inline Class)는 런타임에서는 감싼 타입(Long)과 동일하게 동작한다.
 * 즉, MemoId 객체를 새로 할당하는 비용이 없다. JVM 바이트코드 수준에서 Long으로 처리된다.
 * @JvmInline 어노테이션은 Java 상호운용성을 위해 필요하다.
 */
@JvmInline
value class MemoId(val value: Long) {

    /**
     * 인스턴스 생성 시 반드시 실행되는 검증 블록.
     *
     * require()는 조건이 false이면 IllegalArgumentException을 던진다.
     * DB의 AUTO_INCREMENT ID는 항상 양수(0 포함)이므로 음수를 허용하지 않는다.
     *
     * 이처럼 Value Object 내부에서 유효성 검증을 수행하면,
     * 애플리케이션 어디에서 MemoId를 만들든 항상 유효한 값만 존재할 수 있다.
     */
    init {
        require(value >= 0) { "MemoId must be non-negative" }
    }
}
