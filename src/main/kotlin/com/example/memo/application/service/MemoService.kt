package com.example.memo.application.service

import com.example.memo.application.port.`in`.memo.*
import com.example.memo.application.port.out.label.LoadLabelPort
import com.example.memo.application.port.out.memo.LoadMemoPort
import com.example.memo.application.port.out.memo.SaveMemoPort
import com.example.memo.domain.exception.LabelNotFoundException
import com.example.memo.domain.exception.MemoNotFoundException
import com.example.memo.domain.model.Memo
import com.example.memo.domain.model.vo.LabelId
import com.example.memo.domain.model.vo.MemoColor
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 메모 관련 유스케이스를 구현하는 애플리케이션 서비스.
 *
 * ─── 이 서비스가 아는 것 ─────────────────────────────────────────────────────
 * - 도메인 모델: Memo, Label, MemoColor, LabelId 등
 * - 포트 인터페이스: LoadMemoPort, SaveMemoPort, LoadLabelPort
 * - 도메인 예외: MemoNotFoundException, LabelNotFoundException
 *
 * ─── 이 서비스가 모르는 것 ─────────────────────────────────────────────────
 * - JPA, H2, Hibernate 등 DB 기술 → LoadMemoPort 뒤에 숨겨짐
 * - HTTP, Spring MVC, RestController → UseCase 인터페이스 뒤에 숨겨짐
 *
 * 이것이 헥사고날 아키텍처에서 서비스 레이어를 외부 기술로부터 격리하는 방식이다.
 */
@Service
@Transactional
class MemoService(
    // Outbound Port 인터페이스를 주입받는다.
    // Spring은 런타임에 구현체(MemoRepositoryAdapter)를 자동으로 찾아 주입한다.
    private val loadMemoPort: LoadMemoPort,
    private val saveMemoPort: SaveMemoPort,
    private val loadLabelPort: LoadLabelPort,  // 메모의 라벨 검증에 필요
) : CreateMemoUseCase, UpdateMemoUseCase, DeleteMemoUseCase, GetMemoUseCase {

    /**
     * 새 메모를 생성한다.
     *
     * 처리 순서:
     *   1. 요청에 포함된 labelId들이 모두 실제 존재하는지 검증
     *   2. 도메인 팩토리 메서드로 Memo 객체 생성
     *   3. 도메인 행위 메서드로 라벨 연결
     *   4. 포트를 통해 저장
     */
    override fun create(command: CreateMemoUseCase.Command): Memo {
        // 1단계: 라벨 ID 유효성 검증
        // 존재하지 않는 라벨 ID가 포함되어 있으면 LabelNotFoundException 발생
        validateLabelIds(command.labelIds)

        // 2단계: 도메인 객체 생성
        // Memo.create()는 팩토리 메서드로 id=null, 초기값이 설정된 Memo를 반환
        // MemoColor.fromHex()로 String("#fff475") → MemoColor.YELLOW 변환
        val memo = Memo.create(
            title = command.title,
            content = command.content,
            color = MemoColor.fromHex(command.colorHex),
        )

        // 3단계: 라벨 연결 (도메인 행위 메서드 호출)
        // Long → LabelId(Value Object)로 변환 후 도메인 메서드에 전달
        command.labelIds.forEach { memo.addLabel(LabelId(it)) }

        // 4단계: 저장 및 반환
        // 저장 후 DB가 부여한 id가 채워진 Memo 객체를 반환
        return saveMemoPort.save(memo)
    }

    /**
     * 기존 메모를 수정한다.
     *
     * 처리 순서:
     *   1. 해당 ID 메모 조회 (없으면 예외)
     *   2. 라벨 ID 유효성 검증
     *   3. 도메인 행위 메서드로 상태 변경
     *   4. 저장
     */
    override fun update(command: UpdateMemoUseCase.Command): Memo {
        // 1단계: 메모 조회 — 없으면 MemoNotFoundException 발생
        val memo = loadMemoPort.findById(command.id)
            ?: throw MemoNotFoundException(command.id)

        // 2단계: 라벨 ID 유효성 검증
        validateLabelIds(command.labelIds)

        // 3단계: 도메인 행위 메서드로 상태 변경
        // memo.update(): 제목, 내용, 색상을 한 번에 변경 + updatedAt 자동 갱신
        memo.update(
            title = command.title,
            content = command.content,
            color = MemoColor.fromHex(command.colorHex),
        )

        // 라벨 목록 전체 교체 (기존 라벨 삭제 후 새 라벨 연결)
        memo.replaceLabels(command.labelIds.map { LabelId(it) }.toSet())

        // 고정 상태 변경 (true/false에 따라 pin() 또는 unpin() 호출)
        // 도메인 메서드를 통해 updatedAt이 자동으로 갱신된다
        if (command.pinned) memo.pin() else memo.unpin()

        // 보관 상태 변경 (archive()는 내부적으로 pinned=false도 처리한다)
        if (command.archived) memo.archive() else memo.unarchive()

        // 4단계: 변경된 메모 저장
        return saveMemoPort.save(memo)
    }

    /**
     * 메모를 삭제한다.
     *
     * 삭제 전 존재 여부를 확인해 명확한 에러 메시지를 제공한다.
     */
    override fun delete(id: Long) {
        loadMemoPort.findById(id) ?: throw MemoNotFoundException(id)
        saveMemoPort.delete(id)
    }

    /**
     * ID로 메모를 조회한다.
     * @Transactional(readOnly = true): 읽기 전용 트랜잭션 (성능 최적화)
     */
    @Transactional(readOnly = true)
    override fun getById(id: Long): Memo =
        loadMemoPort.findById(id) ?: throw MemoNotFoundException(id)

    /**
     * 모든 메모를 조회한다.
     */
    @Transactional(readOnly = true)
    override fun getAll(): List<Memo> = loadMemoPort.findAll()

    /**
     * 키워드로 메모를 검색한다 (제목 + 본문 + 라벨 이름 통합 검색).
     */
    @Transactional(readOnly = true)
    override fun search(keyword: String): List<Memo> = loadMemoPort.search(keyword)

    /**
     * 메모 생성/수정 시 라벨 ID 목록을 검증하는 내부 헬퍼 메서드.
     *
     * 검증 전략:
     *   1. 요청된 ID 목록으로 DB에서 라벨을 한 번에 조회 (IN 쿼리)
     *   2. 조회된 ID와 요청 ID를 비교
     *   3. 조회되지 않은 ID = 존재하지 않는 라벨 → 예외 발생
     *
     * 왜 id를 하나씩 검증하지 않나?
     *   라벨이 10개라면 10번 DB를 조회하는 것보다
     *   IN 쿼리로 한 번에 조회하는 것이 훨씬 효율적이다 (N+1 문제 방지).
     *
     * private 메서드: 서비스 내부에서만 사용하는 헬퍼 함수이므로 외부에 노출하지 않는다.
     */
    private fun validateLabelIds(labelIds: Set<Long>) {
        // 라벨이 없으면 검증 불필요
        if (labelIds.isEmpty()) return

        // LoadLabelPort.findByIds()로 존재하는 라벨만 조회
        val found = loadLabelPort.findByIds(labelIds)

        // 조회된 라벨들의 ID 집합
        // it.id!!.value: LabelId(Value Object)에서 Long 값을 추출
        // !! : not-null assertion (id가 null이 아님을 보장; restore()로 복원된 객체는 항상 id가 있다)
        val foundIds = found.map { it.id!!.value }.toSet()

        // 요청 ID에서 조회된 ID를 빼면 존재하지 않는 ID만 남는다
        // Set의 minus(-) 연산: 차집합
        val missing = labelIds - foundIds

        if (missing.isNotEmpty()) throw LabelNotFoundException(missing.first())
    }
}
