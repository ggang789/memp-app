package com.example.memo.adapter.`in`.web

import com.example.memo.domain.exception.LabelNotFoundException
import com.example.memo.domain.exception.MemoNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * 전역 예외 처리기 — 인바운드 어댑터의 일부.
 *
 * ─── @RestControllerAdvice란? ─────────────────────────────────────────────────
 * @ControllerAdvice + @ResponseBody 의 조합이다.
 * 애플리케이션 전체에서 발생하는 예외를 한 곳에서 처리한다.
 * 각 컨트롤러마다 try-catch를 작성하지 않아도 된다.
 *
 * ─── 왜 이 클래스가 필요한가? ───────────────────────────────────────────────
 * 도메인 예외(MemoNotFoundException)는 Spring, HTTP를 전혀 모른다.
 * 이 클래스가 도메인 예외를 가로채어 HTTP 응답 형태로 변환해 준다.
 *
 * 관심사 분리:
 *   - 도메인 예외: "어떤 문제가 발생했는가" (순수 비즈니스 의미)
 *   - 예외 핸들러: "그 문제를 HTTP로 어떻게 표현하는가" (기술적 관심사)
 *
 * ─── ProblemDetail이란? ─────────────────────────────────────────────────────
 * RFC 7807 표준 오류 응답 형식이다. Spring 6(Boot 3.x)부터 지원한다.
 * JSON 응답:
 *   {
 *     "type": "about:blank",
 *     "title": "Not Found",
 *     "status": 404,
 *     "detail": "Memo not found: id=999"
 *   }
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    /**
     * 메모 또는 라벨을 찾지 못했을 때 HTTP 404 Not Found를 반환한다.
     *
     * @ExceptionHandler: 처리할 예외 타입을 지정한다.
     * 배열로 여러 예외를 한 번에 처리할 수 있다.
     *
     * 도메인 예외(MemoNotFoundException, LabelNotFoundException)는
     * RuntimeException을 상속하므로 공통 타입인 RuntimeException으로 받을 수 있다.
     */
    @ExceptionHandler(MemoNotFoundException::class, LabelNotFoundException::class)
    fun handleNotFound(ex: RuntimeException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.message ?: "Not found")

    /**
     * 비즈니스 규칙 위반(잘못된 입력) 시 HTTP 400 Bad Request를 반환한다.
     *
     * 예: 이미 존재하는 라벨 이름으로 생성 시도, 유효하지 않은 값 전달
     * (도메인/서비스 레이어에서 require() 실패 시 IllegalArgumentException 발생)
     */
    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(ex: IllegalArgumentException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.message ?: "Bad request")

    /**
     * Bean Validation 실패 시 HTTP 400 Bad Request를 반환한다.
     *
     * MethodArgumentNotValidException: @Valid 어노테이션이 붙은 Request DTO의
     * 검증이 실패할 때 Spring MVC가 자동으로 던지는 예외다.
     *
     * 여러 필드가 동시에 검증 실패할 수 있으므로 모든 에러를 수집해 하나의 메시지로 합친다.
     *   예: "title: 크기가 0에서 200 사이여야 합니다, name: 공백일 수 없습니다"
     */
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ProblemDetail {
        // bindingResult.fieldErrors: 필드별 검증 오류 목록
        // joinToString: 리스트를 ", "로 연결한 하나의 문자열로 변환
        val detail = ex.bindingResult.fieldErrors.joinToString(", ") {
            "${it.field}: ${it.defaultMessage}"
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail)
    }
}
