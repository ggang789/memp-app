package com.example.memo.domain.exception

/**
 * 요청한 ID에 해당하는 라벨이 존재하지 않을 때 던지는 도메인 예외.
 *
 * MemoNotFoundException과 동일한 설계 원칙을 따른다.
 * 자세한 설명은 MemoNotFoundException.kt 참조.
 *
 * 이 예외는 다음 상황에서 발생한다:
 *   1. 존재하지 않는 라벨 ID로 라벨을 조회할 때
 *   2. 메모에 존재하지 않는 라벨 ID를 연결하려 할 때
 *
 * GlobalExceptionHandler에서 HTTP 404 Not Found 응답으로 변환된다.
 */
class LabelNotFoundException(id: Long) : RuntimeException("Label not found: id=$id")
