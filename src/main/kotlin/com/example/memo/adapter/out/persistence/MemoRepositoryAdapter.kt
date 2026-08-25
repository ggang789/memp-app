package com.example.memo.adapter.out.persistence

import com.example.memo.adapter.out.persistence.entity.LabelJpaEntity
import com.example.memo.adapter.out.persistence.entity.MemoJpaEntity
import com.example.memo.application.port.out.memo.LoadMemoPort
import com.example.memo.application.port.out.memo.SaveMemoPort
import com.example.memo.domain.model.Memo
import com.example.memo.domain.model.vo.LabelId
import com.example.memo.domain.model.vo.MemoColor
import com.example.memo.domain.model.vo.MemoId
import org.springframework.stereotype.Component

/**
 * 메모 아웃바운드 어댑터 — 메모 도메인 모델과 JPA 사이의 변환기.
 *
 * ─── LabelRepositoryAdapter와의 차이 ─────────────────────────────────────────
 * 메모는 라벨과 ManyToMany 관계를 가진다.
 * 따라서 MemoRepositoryAdapter는:
 *   1. LabelJpaRepository도 함께 주입받아 라벨 엔티티를 조회한다
 *   2. 메모 저장 시 labels 컬렉션을 명시적으로 교체한다
 *
 * 라벨 저장은 별도의 LabelRepositoryAdapter가 담당하므로
 * 메모 저장 시 라벨은 '참조(연결)'만 업데이트한다.
 *
 * ─── 의존성 방향 ──────────────────────────────────────────────────────────────
 *
 *   [Application]                       [Adapter]                [DB]
 *   MemoService
 *     ↓ uses                           MemoRepositoryAdapter
 *   LoadMemoPort ←─── (구현) ──────────: LoadMemoPort
 *   SaveMemoPort ←─── (구현) ──────────: SaveMemoPort          MemoJpaRepository
 *                                                               LabelJpaRepository
 */
@Component
class MemoRepositoryAdapter(
    private val memoJpaRepository: MemoJpaRepository,
    // 메모 저장 시 연결된 라벨 엔티티를 조회하기 위해 라벨 레포지토리도 주입받는다.
    private val labelJpaRepository: LabelJpaRepository,
) : LoadMemoPort, SaveMemoPort {

    /**
     * ID로 단건 메모를 조회한다.
     * 없으면 null 반환 → MemoService에서 MemoNotFoundException으로 변환.
     */
    override fun findById(id: Long): Memo? =
        memoJpaRepository.findById(id).map { it.toDomain() }.orElse(null)

    /**
     * 전체 메모를 라벨과 함께 조회한다.
     *
     * findAllWithLabels()를 사용하는 이유:
     *   기본 findAll()은 LAZY 설정된 labels를 로드하지 않는다.
     *   이후 toDomain()에서 labels에 접근하면 N+1 쿼리가 발생한다.
     *   findAllWithLabels()는 JOIN FETCH로 메모와 라벨을 한 번에 로드한다.
     */
    override fun findAll(): List<Memo> =
        memoJpaRepository.findAllWithLabels().map { it.toDomain() }

    /**
     * 메모 내용으로 검색한다.
     * 실제로는 search() JPQL이 제목/내용/라벨명을 모두 검색하므로
     * searchByContent와 search가 동일한 쿼리를 실행한다.
     */
    override fun searchByContent(keyword: String): List<Memo> =
        memoJpaRepository.search(keyword).map { it.toDomain() }

    /**
     * 라벨명으로 검색한다.
     * search() JPQL이 라벨명도 포함하여 검색하므로 동일한 메서드를 호출한다.
     */
    override fun searchByLabel(labelName: String): List<Memo> =
        memoJpaRepository.search(labelName).map { it.toDomain() }

    /**
     * 키워드로 통합 검색한다 (제목 + 내용 + 라벨명).
     */
    override fun search(keyword: String): List<Memo> =
        memoJpaRepository.search(keyword).map { it.toDomain() }

    /**
     * 메모를 저장한다 (신규 생성 또는 수정).
     *
     * ─── 핵심 로직: 라벨 엔티티 연결 ───────────────────────────────────────────
     *
     * Step 1. 도메인 메모의 labelIds(Set<LabelId>)를 실제 라벨 엔티티로 변환
     *   memo.labelIds.map { it.value }: LabelId → Long
     *   .toSet(): List → Set (IN 쿼리 파라미터로 사용)
     *   labelJpaRepository.findByIdIn(...): IN 쿼리로 라벨 엔티티 한 번에 로드
     *   .toMutableSet(): MutableSet<LabelJpaEntity> (entity.labels에 addAll 하기 위해)
     *
     * Step 2. 신규 vs 수정 판별
     *   memo.id == null → 신규: 새 MemoJpaEntity 생성
     *   memo.id != null → 수정: DB에서 기존 엔티티 로드 후 모든 필드 갱신
     *
     * ─── 라벨 교체 패턴 ─────────────────────────────────────────────────────
     *   entity.labels.clear()     → 기존 라벨 연결 모두 제거
     *   entity.labels.addAll(...) → 새 라벨 연결 모두 추가
     *
     *   이 패턴은 "전체 교체(replace-all)" 전략이다.
     *   ManyToMany에서 개별 추가/삭제보다 구현이 단순하고,
     *   UpdateMemoUseCase.Command.labelIds가 항상 최종 상태 전체를 전달하므로 적합하다.
     *
     * ─── also 스코프 함수 ─────────────────────────────────────────────────────
     *   .also { entity -> ... }:
     *   체이닝 문법으로 엔티티를 받아 수정 작업을 수행하고 동일 엔티티를 반환한다.
     *   val로 선언한 변수를 수정할 때 가독성 있게 사용한다.
     */
    override fun save(memo: Memo): Memo {
        // Step 1: labelIds → 라벨 엔티티 목록으로 변환
        val labelEntities = labelJpaRepository.findByIdIn(memo.labelIds.map { it.value }.toSet())
            .toMutableSet()

        val entity = if (memo.id != null) {
            // 수정: 기존 엔티티 로드 (없으면 새 엔티티 생성 — 방어적 코딩)
            memoJpaRepository.findById(memo.id.value).orElseGet {
                MemoJpaEntity(
                    title = memo.title,
                    content = memo.content,
                    color = memo.color.hex,
                    pinned = memo.pinned,
                    archived = memo.archived,
                )
            }.also { entity ->
                // 모든 필드 최신 도메인 값으로 갱신
                entity.title = memo.title
                entity.content = memo.content
                entity.color = memo.color.hex       // MemoColor enum → hex String
                entity.pinned = memo.pinned
                entity.archived = memo.archived
                // 라벨 전체 교체: 기존 연결 제거 후 새 연결 추가
                entity.labels.clear()
                entity.labels.addAll(labelEntities)
            }
        } else {
            // 신규: MemoJpaEntity 직접 생성
            MemoJpaEntity(
                title = memo.title,
                content = memo.content,
                color = memo.color.hex,
                pinned = memo.pinned,
                archived = memo.archived,
                labels = labelEntities,
            )
        }
        // DB에 저장 후 저장된 엔티티(DB에서 id 부여 완료)를 도메인 객체로 변환하여 반환
        return memoJpaRepository.save(entity).toDomain()
    }

    /**
     * ID로 메모를 삭제한다.
     * ManyToMany 관계의 memo_labels 중간 테이블 레코드도 자동으로 삭제된다.
     * (JPA cascade 설정이 없어도 JOIN TABLE은 FK 관계상 자동 삭제됨)
     */
    override fun delete(id: Long) = memoJpaRepository.deleteById(id)

    /**
     * MemoJpaEntity를 Memo 도메인 객체로 변환하는 확장 함수.
     *
     * ─── 각 필드 변환 ──────────────────────────────────────────────────────────
     *
     * MemoId(id):
     *   Long → MemoId Value Object 래핑
     *   도메인 경계 안으로 들어오는 즉시 원시 타입을 VO로 감싼다
     *
     * MemoColor.fromHex(color):
     *   DB에 저장된 hex 문자열("#fff475" 등)을 MemoColor enum으로 변환
     *   알 수 없는 hex 값이면 MemoColor.DEFAULT(흰색) 반환 (방어적)
     *
     * labels.map { LabelId(it.id) }.toSet():
     *   MutableSet<LabelJpaEntity> → Set<LabelId>
     *   도메인 모델 Memo는 Label 객체 전체가 아닌 LabelId(식별자)만 보유한다.
     *   이는 Aggregate 경계 원칙: 다른 Aggregate(Label)를 직접 참조하지 않는다.
     *
     * Memo.restore():
     *   DB에서 복원할 때 사용하는 팩토리 메서드.
     *   create()와 달리 createdAt/updatedAt을 외부에서 주입받는다.
     *
     * this 키워드:
     *   확장 함수 내에서 this는 MemoJpaEntity 인스턴스를 가리킨다.
     */
    private fun MemoJpaEntity.toDomain(): Memo = Memo.restore(
        id = MemoId(id),
        title = title,
        content = content,
        color = MemoColor.fromHex(color),                      // String → enum
        pinned = pinned,
        archived = archived,
        labelIds = labels.map { LabelId(it.id) }.toSet(),      // Entity → VO Set
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
