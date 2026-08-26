package com.example.memo.adapter.out.persistence

import com.example.memo.adapter.out.persistence.entity.LabelJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

/**
 * 라벨 JPA 레포지토리 — Spring Data JPA가 자동으로 구현체를 생성한다.
 *
 * ─── Spring Data JPA란? ──────────────────────────────────────────────────────
 * JpaRepository<엔티티 타입, ID 타입> 인터페이스를 상속하면,
 * Spring이 런타임에 프록시 구현체를 자동으로 생성하고 스프링 빈으로 등록한다.
 *
 * 코드를 작성하지 않아도 아래 메서드가 자동 제공된다:
 *   - save(entity): 저장 또는 수정 (id가 0이면 INSERT, 0이 아니면 UPDATE)
 *   - findById(id): Optional<LabelJpaEntity> 반환
 *   - findAll(): 전체 목록
 *   - deleteById(id): 삭제
 *   - count(): 전체 건수
 *   기타 다수...
 *
 * ─── 메서드 이름 쿼리(Method Name Query)란? ─────────────────────────────────
 * Spring Data JPA는 메서드 이름을 파싱하여 JPQL을 자동 생성한다.
 * 구현 코드를 작성하지 않아도 메서드 이름만으로 쿼리가 결정된다.
 *
 * ─── 이 레포지토리의 역할 ─────────────────────────────────────────────────────
 * 헥사고날 아키텍처에서 이 인터페이스는 순수 JPA 기술 세부 사항이다.
 * 도메인/애플리케이션 레이어는 이 인터페이스를 직접 알지 못한다.
 * LabelRepositoryAdapter가 이 레포지토리를 사용하여 포트(LoadLabelPort/SaveLabelPort)를 구현한다.
 */
interface LabelJpaRepository : JpaRepository<LabelJpaEntity, Long> {

    /**
     * 이름으로 라벨 존재 여부를 확인한다.
     *
     * 메서드 이름 규칙:
     *   existsBy → EXISTS 쿼리
     *   Name     → name 컬럼을 기준으로
     * 생성 JPQL: SELECT CASE WHEN COUNT(l) > 0 THEN TRUE ELSE FALSE END FROM LabelJpaEntity l WHERE l.name = :name
     *
     * 사용 용도: 라벨 생성 시 이름 중복 여부 사전 검증 (LabelService에서 호출)
     */
    fun existsByName(name: String): Boolean

    /**
     * ID 집합에 해당하는 라벨 목록을 한 번에 조회한다.
     *
     * 메서드 이름 규칙:
     *   findBy    → SELECT ... FROM
     *   Id        → id 컬럼을 기준으로
     *   In        → IN (:ids) 조건
     * 생성 JPQL: SELECT l FROM LabelJpaEntity l WHERE l.id IN :ids
     *
     * Set<Long>을 받는 이유:
     *   메모의 labelIds가 Set<LabelId>이므로, 여기에 대응되는 Set<Long>을 받는다.
     *   IN 쿼리는 한 번의 SELECT로 N개의 라벨을 한꺼번에 가져와 N+1 문제를 방지한다.
     *
     *   N+1 문제란? 라벨 ID가 5개일 때:
     *     - 나쁜 방법: findById()를 5번 호출 → 5개의 SELECT 쿼리 발생 (N+1)
     *     - 좋은 방법: findByIdIn()으로 한 번에 조회 → 1개의 SELECT 쿼리
     */
    fun findByIdIn(ids: Set<Long>): List<LabelJpaEntity>

    /**
     * memo_labels 중간 테이블에서 특정 라벨을 참조하는 행을 모두 삭제한다.
     * 라벨 삭제 전 FK 제약 위반을 막기 위해 LabelRepositoryAdapter.delete()에서 먼저 호출한다.
     */
    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM memo_labels WHERE label_id = :labelId", nativeQuery = true)
    fun deleteMemoLabelsByLabelId(@Param("labelId") labelId: Long)
}
