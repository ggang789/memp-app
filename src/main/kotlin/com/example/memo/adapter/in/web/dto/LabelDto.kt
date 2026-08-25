package com.example.memo.adapter.`in`.web.dto

import com.example.memo.domain.model.Label
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

/**
 * 라벨 생성 API 요청 데이터 전송 객체 (Request DTO).
 *
 * ─── DTO(Data Transfer Object)란? ────────────────────────────────────────────
 * 레이어 간 데이터를 전달하기 위한 단순 데이터 컨테이너 객체다.
 * 비즈니스 로직을 포함하지 않으며, 오직 데이터를 담고 옮기는 역할만 한다.
 *
 * ─── Request DTO의 역할 ───────────────────────────────────────────────────────
 * 1. HTTP 요청 JSON을 Kotlin 객체로 역직렬화(deserialization)한다.
 * 2. Bean Validation으로 입력값을 검증한다.
 * 3. 유효한 데이터를 UseCase Command로 변환한다.
 *
 * ─── Bean Validation 어노테이션 ─────────────────────────────────────────────
 * @field: 접두어는 어노테이션을 코틀린 프로퍼티의 backing field에 적용한다는 의미.
 * (Kotlin data class의 프로퍼티는 생성자 파라미터이므로 이 접두어가 필요하다.)
 *
 * @NotBlank : null이 아니고, 공백만으로 구성되지 않은 문자열이어야 함
 * @Size(max) : 문자열 최대 길이 제한
 *
 * @Valid 어노테이션을 컨트롤러의 @RequestBody 파라미터에 붙여야 이 검증이 실행된다.
 * 검증 실패 시 MethodArgumentNotValidException이 발생하고,
 * GlobalExceptionHandler에서 400 Bad Request로 변환된다.
 */
data class CreateLabelRequest(
    @field:NotBlank
    @field:Size(max = 50)
    val name: String,
)

/**
 * 라벨 수정 API 요청 데이터 전송 객체 (Request DTO).
 */
data class UpdateLabelRequest(
    @field:NotBlank
    @field:Size(max = 50)
    val name: String,
)

/**
 * 라벨 API 응답 데이터 전송 객체 (Response DTO).
 *
 * ─── Response DTO의 역할 ─────────────────────────────────────────────────────
 * 1. 도메인 모델(Label)을 API 응답 형태로 변환한다.
 * 2. 도메인 모델의 내부 구조(Value Object 등)를 클라이언트에게 노출하지 않는다.
 *    예: label.id는 LabelId 타입이지만, 응답에서는 Long으로 평탄화한다.
 * 3. 향후 API 응답 형태를 변경할 때 도메인 모델을 수정하지 않아도 된다.
 *
 * ─── from() 팩토리 메서드 패턴 ────────────────────────────────────────────────
 * Response DTO는 직접 생성하지 않고 from() 메서드를 통해 도메인 모델로부터 변환한다.
 * 변환 로직이 DTO 안에 캡슐화되어 컨트롤러 코드가 간결해진다.
 */
data class LabelResponse(
    val id: Long,
    val name: String,
) {
    companion object {
        /**
         * 라벨 도메인 객체를 응답 DTO로 변환하는 팩토리 메서드.
         *
         * label.id!!.value : LabelId(Value Object)에서 Long 값 추출.
         * !! (not-null assertion) : 응답 시점에는 항상 id가 존재하므로 null이 절대 아님.
         *
         * @param label 변환할 라벨 도메인 객체
         * @return HTTP 응답용 LabelResponse
         */
        fun from(label: Label) = LabelResponse(
            id = label.id!!.value,
            name = label.name,
        )
    }
}
