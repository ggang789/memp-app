package com.example.memo.adapter.out.persistence

import com.example.memo.adapter.out.persistence.entity.LabelJpaEntity
import com.example.memo.application.port.out.label.LoadLabelPort
import com.example.memo.application.port.out.label.SaveLabelPort
import com.example.memo.domain.model.Label
import com.example.memo.domain.model.vo.LabelId
import org.springframework.stereotype.Component

/**
 * 라벨 아웃바운드 어댑터 — 포트와 JPA 사이의 변환기.
 *
 * ─── 헥사고날 아키텍처에서의 위치 ───────────────────────────────────────────────
 *
 *   [Application Layer]              [Adapter Layer]               [DB]
 *   LabelService
 *     ↓ uses                         LabelRepositoryAdapter
 *   LoadLabelPort (인터페이스) ←────── : LoadLabelPort              H2
 *   SaveLabelPort (인터페이스) ←────── : SaveLabelPort          LabelJpaRepository
 *
 * LabelService는 LoadLabelPort/SaveLabelPort 인터페이스만 알고,
 * LabelRepositoryAdapter가 실제로 존재하는지조차 모른다.
 * Spring의 의존성 주입(DI)이 런타임에 구현체를 연결한다.
 *
 * ─── 왜 @Repository가 아닌 @Component인가? ──────────────────────────────────
 * @Repository는 DAO(Data Access Object) 역할을 나타내며 스프링이 예외를 변환한다.
 * 그러나 이 클래스는 도메인 관점에서 "포트 구현체"이지 단순 DAO가 아니다.
 * @Component를 사용해도 스프링 빈으로 등록되며, 기능적으로 동일하다.
 * 의미론적으로 "어댑터"임을 표현하기 위해 @Component를 선택했다.
 *
 * ─── 두 포트를 하나의 클래스에 구현하는 이유 ────────────────────────────────
 * LoadLabelPort(조회)와 SaveLabelPort(저장/삭제)를 분리한 이유:
 *   UseCase마다 필요한 포트만 주입받아 의존 범위를 최소화하기 위함이다.
 *   그러나 실제 구현은 동일한 JpaRepository를 사용하므로 하나의 어댑터 클래스로 합쳤다.
 *   (구현의 편의와 인터페이스 분리 원칙을 동시에 달성)
 */
@Component
class LabelRepositoryAdapter(
    // LabelJpaRepository 인터페이스를 주입받는다.
    // Spring Data JPA가 런타임에 이 인터페이스의 구현체를 자동 생성하여 주입한다.
    private val jpaRepository: LabelJpaRepository,
) : LoadLabelPort, SaveLabelPort {

    /**
     * ID로 단건 라벨을 조회한다.
     *
     * jpaRepository.findById(id):
     *   Optional<LabelJpaEntity>를 반환한다. (Java Optional — null 안전 래퍼)
     *
     * .map { it.toDomain() }:
     *   Optional 안에 값이 있으면 toDomain()으로 변환.
     *   값이 없으면 (Optional.empty) 그대로 빈 Optional.
     *
     * .orElse(null):
     *   Optional에 값이 있으면 꺼내고, 없으면 null 반환.
     *   Kotlin nullable 타입(Label?)으로 대응.
     *
     * 반환 타입이 Label?인 이유:
     *   포트 인터페이스(LoadLabelPort)의 findById() 반환 타입이 Label?이다.
     *   없으면 null을 반환하고 서비스에서 예외 처리를 담당한다.
     */
    override fun findById(id: Long): Label? =
        jpaRepository.findById(id).map { it.toDomain() }.orElse(null)

    /**
     * 전체 라벨 목록을 조회한다.
     *
     * jpaRepository.findAll(): List<LabelJpaEntity>
     * .map { it.toDomain() }: 각 엔티티를 도메인 객체로 변환
     */
    override fun findAll(): List<Label> =
        jpaRepository.findAll().map { it.toDomain() }

    /**
     * ID 집합에 해당하는 라벨 목록을 조회한다.
     *
     * 메모 저장 시 labelIds를 라벨 엔티티로 변환할 때 사용된다.
     * findByIdIn()으로 한 번의 IN 쿼리로 여러 라벨을 가져온다.
     */
    override fun findByIds(ids: Set<Long>): List<Label> =
        jpaRepository.findByIdIn(ids).map { it.toDomain() }

    /**
     * 이름으로 라벨 존재 여부를 확인한다.
     * 라벨 이름 중복을 방지하기 위해 LabelService에서 호출한다.
     */
    override fun existsByName(name: String): Boolean =
        jpaRepository.existsByName(name)

    /**
     * 라벨을 저장한다 (신규 생성 또는 수정).
     *
     * ─── 신규 vs 수정 판별 로직 ──────────────────────────────────────────────
     * label.id가 null이면 → 신규 생성 (LabelJpaEntity를 새로 생성)
     * label.id가 있으면  → 수정 (기존 엔티티를 DB에서 로드 후 이름 변경)
     *
     * ─── 왜 기존 엔티티를 로드한 뒤 수정하나? ────────────────────────────────
     * JPA 영속성 컨텍스트(Persistence Context)가 관리하는 엔티티를 수정해야
     * Hibernate가 변경 사항을 추적하여 UPDATE 쿼리를 자동 생성한다.
     * 새 엔티티 객체를 만들어 save()하면 MERGE 동작으로 처리되지만,
     * 기존 엔티티를 로드 후 수정하는 패턴이 더 명확하고 안전하다.
     *
     * orElseGet { LabelJpaEntity(name = label.name) }:
     *   findById()가 빈 Optional을 반환하면 (이미 삭제된 경우 등)
     *   새 엔티티를 생성한다 (방어적 코딩).
     *
     * .also { it.name = label.name }:
     *   also는 객체 자체를 반환하면서 블록 내에서 부수 작업을 수행하는 Kotlin 스코프 함수.
     *   엔티티의 이름을 도메인 객체의 이름으로 갱신한 뒤 엔티티를 반환한다.
     */
    override fun save(label: Label): Label {
        val entity = if (label.id != null) {
            jpaRepository.findById(label.id.value).orElseGet { LabelJpaEntity(name = label.name) }
                .also { it.name = label.name }
        } else {
            LabelJpaEntity(name = label.name)
        }
        // jpaRepository.save(): id가 0이면 INSERT, 0이 아니면 MERGE(UPDATE)
        return jpaRepository.save(entity).toDomain()
    }

    /**
     * ID로 라벨을 삭제한다.
     * 없는 ID면 Spring Data JPA가 EmptyResultDataAccessException을 던지지만,
     * 서비스 레이어에서 먼저 존재 여부를 확인하므로 일반적으로 안전하다.
     */
    override fun delete(id: Long) {
        jpaRepository.deleteMemoLabelsByLabelId(id)
        jpaRepository.deleteById(id)
    }

    /**
     * LabelJpaEntity를 Label 도메인 객체로 변환하는 확장 함수.
     *
     * ─── 변환 방향 ───────────────────────────────────────────────────────────
     * DB → 도메인: LabelJpaEntity.toDomain() → Label
     * 도메인 → DB: save() 내부에서 LabelJpaEntity를 직접 생성
     *
     * Label.restore(): 팩토리 메서드로 이미 존재하는 라벨을 복원할 때 사용.
     *   create()와 달리 이름 유효성 검사를 다시 하지 않는다.
     *   (이미 DB에 저장된 유효한 데이터이므로)
     *
     * LabelId(id): Long 원시 타입을 LabelId Value Object로 래핑한다.
     *   헥사고날 아키텍처에서 도메인 경계 안으로 들어오는 순간 원시 타입을 VO로 변환한다.
     */
    private fun LabelJpaEntity.toDomain(): Label =
        Label.restore(id = LabelId(id), name = name)
}
