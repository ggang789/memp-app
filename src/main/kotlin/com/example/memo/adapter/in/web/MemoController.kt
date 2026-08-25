package com.example.memo.adapter.`in`.web

import com.example.memo.adapter.`in`.web.dto.CreateMemoRequest
import com.example.memo.adapter.`in`.web.dto.LabelResponse
import com.example.memo.adapter.`in`.web.dto.MemoResponse
import com.example.memo.adapter.`in`.web.dto.UpdateMemoRequest
import com.example.memo.application.port.`in`.label.GetLabelUseCase
import com.example.memo.application.port.`in`.memo.CreateMemoUseCase
import com.example.memo.application.port.`in`.memo.DeleteMemoUseCase
import com.example.memo.application.port.`in`.memo.GetMemoUseCase
import com.example.memo.application.port.`in`.memo.UpdateMemoUseCase
import com.example.memo.domain.model.Memo
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

/**
 * 메모 관련 HTTP API를 제공하는 REST 컨트롤러 — 인바운드 어댑터.
 *
 * ─── 제공하는 API ────────────────────────────────────────────────────────────
 * GET    /api/memos         → 전체 메모 조회 (쿼리 파라미터 q로 검색 가능)
 * GET    /api/memos/{id}    → 단건 메모 조회
 * POST   /api/memos         → 메모 생성
 * PUT    /api/memos/{id}    → 메모 수정
 * DELETE /api/memos/{id}    → 메모 삭제
 *
 * ─── 왜 GetLabelUseCase도 주입받나? ──────────────────────────────────────────
 * 메모 응답(MemoResponse)에는 연결된 라벨의 이름이 포함되어야 한다.
 * 그런데 도메인 모델 Memo는 LabelId(식별자)만 보유하고 Label 객체는 없다.
 * (Aggregate 경계 원칙: 다른 Aggregate를 직접 참조하지 않는다.)
 *
 * 따라서 컨트롤러에서 GetLabelUseCase로 라벨 목록을 가져와 합쳐 응답한다.
 * 이것은 컨트롤러 레이어에서 이루어지는 "뷰 모델 조립(View Model Assembly)" 이다.
 */
@RestController
@RequestMapping("/api/memos")
class MemoController(
    private val createMemoUseCase: CreateMemoUseCase,
    private val updateMemoUseCase: UpdateMemoUseCase,
    private val deleteMemoUseCase: DeleteMemoUseCase,
    private val getMemoUseCase: GetMemoUseCase,
    private val getLabelUseCase: GetLabelUseCase,
) {

    /**
     * 메모 목록을 조회하거나 검색한다.
     * HTTP GET /api/memos          → 전체 목록
     * HTTP GET /api/memos?q=키워드  → 검색 결과
     *
     * @RequestParam(required = false): q 파라미터는 선택적이다. 없으면 null.
     *
     * isNullOrBlank(): null이거나 빈 문자열이면 true.
     *   - q가 없거나 빈 문자열이면 전체 조회
     *   - q에 검색어가 있으면 검색 실행
     */
    @GetMapping
    fun getAll(@RequestParam(required = false) q: String?): List<MemoResponse> {
        val memos = if (q.isNullOrBlank()) getMemoUseCase.getAll()
                    else getMemoUseCase.search(q)
        // 각 메모를 응답 DTO로 변환 (라벨 정보 포함)
        return memos.map { it.toResponse() }
    }

    /**
     * 특정 ID의 메모를 조회한다.
     * HTTP GET /api/memos/{id} → 200 OK (없으면 404)
     */
    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): MemoResponse =
        getMemoUseCase.getById(id).toResponse()

    /**
     * 새 메모를 생성하고 반환한다.
     * HTTP POST /api/memos → 201 Created
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateMemoRequest): MemoResponse {
        val memo = createMemoUseCase.create(
            // Request DTO의 각 필드를 Command 객체로 변환
            CreateMemoUseCase.Command(
                title = request.title,
                content = request.content,
                colorHex = request.colorHex,
                labelIds = request.labelIds,
            )
        )
        return memo.toResponse()
    }

    /**
     * 특정 ID의 메모를 수정하고 반환한다.
     * HTTP PUT /api/memos/{id} → 200 OK (없으면 404)
     *
     * PUT은 리소스 전체를 교체하는 HTTP 메서드다.
     * 따라서 수정하지 않는 필드도 현재 값을 그대로 전달해야 한다.
     */
    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: UpdateMemoRequest): MemoResponse {
        val memo = updateMemoUseCase.update(
            UpdateMemoUseCase.Command(
                id = id,                       // URL 경로에서 가져온 ID
                title = request.title,
                content = request.content,
                colorHex = request.colorHex,
                pinned = request.pinned,
                archived = request.archived,
                labelIds = request.labelIds,
            )
        )
        return memo.toResponse()
    }

    /**
     * 특정 ID의 메모를 삭제한다.
     * HTTP DELETE /api/memos/{id} → 204 No Content (없으면 404)
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long) = deleteMemoUseCase.delete(id)

    /**
     * Memo 도메인 객체를 MemoResponse DTO로 변환하는 확장 함수.
     *
     * ─── 확장 함수(Extension Function)란? ───────────────────────────────────
     * 기존 클래스(Memo)를 수정하지 않고 새 메서드를 추가하는 Kotlin 기능이다.
     * this는 Memo 인스턴스를 가리킨다.
     *
     * ─── private으로 선언한 이유 ────────────────────────────────────────────
     * 이 변환 로직은 MemoController 내부에서만 필요하다.
     * 외부에 노출하면 다른 클래스에서도 이 함수를 호출할 수 있게 되어
     * 의존성이 불필요하게 넓어진다.
     *
     * ─── 라벨 조회 최적화 메모 ────────────────────────────────────────────────
     * 현재 구현은 응답마다 전체 라벨 목록을 조회한 뒤 필터링한다.
     * 메모 수와 라벨 수가 많아지면 성능 저하가 발생할 수 있다.
     * 개선 방향: 라벨 목록을 캐싱하거나, 한 번만 조회해 여러 메모에 재사용.
     */
    private fun Memo.toResponse(): MemoResponse {
        // this.labelIds가 비어있으면 라벨 조회 없이 빈 리스트 반환 (불필요한 DB 조회 방지)
        val labelList = if (labelIds.isEmpty()) emptyList()
        else getLabelUseCase.getAll()
            // 현재 메모의 labelIds에 해당하는 라벨만 필터링
            .filter { label -> labelIds.any { lid -> lid.value == label.id!!.value } }
            .map { LabelResponse.from(it) }

        return MemoResponse.from(this, labelList)
    }
}
