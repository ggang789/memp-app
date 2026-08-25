package com.example.memo.domain.exception

/**
 * 요청한 ID에 해당하는 메모가 존재하지 않을 때 던지는 도메인 예외.
 *
 * ─── 도메인 예외의 특징 ────────────────────────────────────────────────────
 * 이 클래스는 Spring, HTTP, JPA 등 어떤 외부 프레임워크도 import하지 않는다.
 * 순수한 Kotlin 예외 클래스로, 도메인 레이어의 독립성을 유지한다.
 *
 * ─── RuntimeException을 상속하는 이유 ─────────────────────────────────────
 * Java/Kotlin에서 예외는 Checked Exception과 Unchecked Exception으로 나뉜다.
 *   - Checked Exception (Exception 상속): 반드시 try-catch 또는 throws 선언 필요
 *   - Unchecked Exception (RuntimeException 상속): 선택적으로 처리
 *
 * 도메인 예외는 RuntimeException을 상속한다.
 * 호출하는 모든 곳에서 try-catch를 강제하면 코드가 지저분해지기 때문이다.
 * 대신 @RestControllerAdvice(GlobalExceptionHandler)에서 일괄 처리한다.
 *
 * ─── HTTP 상태 코드와의 연결 ────────────────────────────────────────────────
 * 이 예외 자체는 HTTP를 전혀 모른다.
 * adapter/in/web/GlobalExceptionHandler.kt 에서
 * 이 예외를 잡아 HTTP 404 Not Found 응답으로 변환한다.
 * 이것이 헥사고날 아키텍처에서 관심사를 분리하는 방식이다.
 */
class MemoNotFoundException(id: Long) : RuntimeException("Memo not found: id=$id")
