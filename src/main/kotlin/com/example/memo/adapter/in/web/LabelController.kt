package com.example.memo.adapter.`in`.web

import com.example.memo.adapter.`in`.web.dto.CreateLabelRequest
import com.example.memo.adapter.`in`.web.dto.LabelResponse
import com.example.memo.adapter.`in`.web.dto.UpdateLabelRequest
import com.example.memo.application.port.`in`.label.CreateLabelUseCase
import com.example.memo.application.port.`in`.label.DeleteLabelUseCase
import com.example.memo.application.port.`in`.label.GetLabelUseCase
import com.example.memo.application.port.`in`.label.UpdateLabelUseCase
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

/**
 * 라벨 관련 HTTP API를 제공하는 REST 컨트롤러 — 인바운드 어댑터.
 *
 * ─── 인바운드 어댑터(Primary Adapter)란? ─────────────────────────────────────
 * 외부(HTTP 요청)가 애플리케이션으로 들어오는 진입점이다.
 * 컨트롤러는 UseCase 인터페이스(Inbound Port)만 의존한다.
 * 구현체(LabelService)가 무엇인지 알 필요 없다.
 *
 * ─── 제공하는 API ────────────────────────────────────────────────────────────
 * GET    /api/labels       → 전체 라벨 조회
 * GET    /api/labels/{id}  → 단건 라벨 조회
 * POST   /api/labels       → 라벨 생성
 * PUT    /api/labels/{id}  → 라벨 수정
 * DELETE /api/labels/{id}  → 라벨 삭제
 *
 * ─── @RestController란? ─────────────────────────────────────────────────────
 * @Controller + @ResponseBody 의 조합이다.
 * 모든 메서드의 반환값이 자동으로 JSON으로 직렬화(serialization)되어 응답 바디에 담긴다.
 *
 * ─── 왜 UseCase 인터페이스마다 별도로 주입받나? ──────────────────────────────
 * 인터페이스 분리 원칙(ISP)에 따라 필요한 기능만 주입받는다.
 * LabelService 하나를 주입받을 수도 있지만,
 * 그러면 컨트롤러가 서비스의 모든 메서드에 접근할 수 있어 의존 범위가 넓어진다.
 */
@RestController
@RequestMapping("/api/labels")
class LabelController(
    // UseCase 인터페이스를 주입받는다. Spring이 구현체(LabelService)를 자동 주입.
    private val createLabelUseCase: CreateLabelUseCase,
    private val updateLabelUseCase: UpdateLabelUseCase,
    private val deleteLabelUseCase: DeleteLabelUseCase,
    private val getLabelUseCase: GetLabelUseCase,
) {

    /**
     * 모든 라벨 목록을 반환한다.
     * HTTP GET /api/labels → 200 OK
     *
     * map { LabelResponse.from(it) }: 도메인 객체 리스트를 응답 DTO 리스트로 변환
     */
    @GetMapping
    fun getAll(): List<LabelResponse> =
        getLabelUseCase.getAll().map { LabelResponse.from(it) }

    /**
     * 특정 ID의 라벨을 반환한다.
     * HTTP GET /api/labels/{id} → 200 OK (없으면 404 Not Found)
     *
     * @PathVariable: URL 경로의 {id} 부분을 파라미터로 추출한다.
     */
    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): LabelResponse =
        LabelResponse.from(getLabelUseCase.getById(id))

    /**
     * 새 라벨을 생성하고 반환한다.
     * HTTP POST /api/labels → 201 Created
     *
     * @ResponseStatus(HttpStatus.CREATED):
     *   성공 시 기본 200 대신 201 상태 코드를 반환한다.
     *   REST 관례: 리소스 생성 성공 시 201을 반환한다.
     *
     * @RequestBody: HTTP 요청 본문(JSON)을 CreateLabelRequest 객체로 역직렬화한다.
     * @Valid: CreateLabelRequest의 Bean Validation 어노테이션을 실행한다.
     *         검증 실패 시 MethodArgumentNotValidException → GlobalExceptionHandler → 400
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateLabelRequest): LabelResponse {
        // Request DTO → UseCase Command 변환 후 유스케이스 호출
        val label = createLabelUseCase.create(CreateLabelUseCase.Command(request.name))
        return LabelResponse.from(label)
    }

    /**
     * 특정 ID의 라벨 이름을 수정하고 반환한다.
     * HTTP PUT /api/labels/{id} → 200 OK (없으면 404 Not Found)
     */
    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: UpdateLabelRequest): LabelResponse {
        val label = updateLabelUseCase.update(UpdateLabelUseCase.Command(id, request.name))
        return LabelResponse.from(label)
    }

    /**
     * 특정 ID의 라벨을 삭제한다.
     * HTTP DELETE /api/labels/{id} → 204 No Content (없으면 404 Not Found)
     *
     * 204 No Content: 성공했지만 응답 바디가 없다는 의미.
     * REST 관례: 삭제 성공 시 204를 반환한다.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long) = deleteLabelUseCase.delete(id)
}
