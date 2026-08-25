package com.example.memo.adapter.`in`.web.dto

import com.example.memo.domain.model.Memo
import jakarta.validation.constraints.Size
import java.time.LocalDateTime

/**
 * 메모 생성 API 요청 데이터 전송 객체 (Request DTO).
 *
 * ─── 기본값(default value)을 설정한 이유 ──────────────────────────────────────
 * 제목이 없는 메모, 내용만 있는 메모 등 Google Keep처럼 유연하게 허용한다.
 * 클라이언트가 일부 필드를 생략해도 기본값이 채워지므로 400 에러가 발생하지 않는다.
 *
 *   예) { "content": "내용만 있는 메모" }  →  title="", colorHex="#ffffff", labelIds={}
 *
 * @field:Size(max = 200) 만 검증하고 @NotBlank는 없다.
 * 제목이 비어있어도 괜찮지만(메모 내용으로 충분), 200자를 초과하면 안 된다.
 */
data class CreateMemoRequest(
    @field:Size(max = 200)
    val title: String = "",

    val content: String = "",

    /** 배경색 16진수 코드. 기본값: 흰색 */
    val colorHex: String = "#ffffff",

    /** 연결할 라벨 ID 집합. 기본값: 빈 집합 (라벨 없음) */
    val labelIds: Set<Long> = emptySet(),
)

/**
 * 메모 수정 API 요청 데이터 전송 객체 (Request DTO).
 *
 * 생성과 달리 pinned, archived 필드가 추가된다.
 * 메모를 생성할 때는 항상 미고정/미보관 상태이지만,
 * 수정 시에는 고정 상태와 보관 상태를 함께 전달한다.
 */
data class UpdateMemoRequest(
    @field:Size(max = 200)
    val title: String = "",

    val content: String = "",

    val colorHex: String = "#ffffff",

    /** 상단 고정 여부. true이면 메모 목록 최상단에 고정 */
    val pinned: Boolean = false,

    /** 보관 여부. true이면 보관함으로 이동 */
    val archived: Boolean = false,

    val labelIds: Set<Long> = emptySet(),
)

/**
 * 메모 API 응답 데이터 전송 객체 (Response DTO).
 *
 * ─── 도메인 모델과의 차이 ─────────────────────────────────────────────────────
 * 도메인 모델(Memo)과 응답 DTO(MemoResponse)는 별개의 클래스다.
 *
 * 도메인 모델에는:
 *   - labelIds (LabelId Value Object의 Set)만 있다.
 *
 * 응답 DTO에는:
 *   - labels (LabelResponse 목록): 클라이언트는 라벨 이름도 알아야 하므로
 *     컨트롤러에서 라벨 정보를 별도 조회해 채워 넣는다.
 *
 * 이처럼 도메인 모델은 도메인 관심사(Aggregate 경계)에 집중하고,
 * 응답 형태는 클라이언트 필요에 맞게 자유롭게 조정할 수 있다.
 */
data class MemoResponse(
    val id: Long,
    val title: String,
    val content: String,

    /** 배경색 16진수 코드 (예: "#fff475") */
    val colorHex: String,

    val pinned: Boolean,
    val archived: Boolean,

    /** 연결된 라벨 목록 (ID + 이름 포함) */
    val labels: List<LabelResponse>,

    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
) {
    companion object {
        /**
         * 메모 도메인 객체와 라벨 응답 목록을 합쳐 응답 DTO를 생성하는 팩토리 메서드.
         *
         * memo.color.hex : MemoColor enum의 hex 프로퍼티 (String)
         *   예) MemoColor.YELLOW.hex == "#fff475"
         *
         * @param memo   변환할 메모 도메인 객체
         * @param labels 연결된 라벨의 응답 DTO 목록
         * @return HTTP 응답용 MemoResponse
         */
        fun from(memo: Memo, labels: List<LabelResponse>) = MemoResponse(
            id = memo.id!!.value,     // MemoId Value Object에서 Long 추출
            title = memo.title,
            content = memo.content,
            colorHex = memo.color.hex, // MemoColor enum에서 hex String 추출
            pinned = memo.pinned,
            archived = memo.archived,
            labels = labels,
            createdAt = memo.createdAt,
            updatedAt = memo.updatedAt,
        )
    }
}
