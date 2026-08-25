package com.example.memo.adapter.out.persistence

import com.example.memo.adapter.out.persistence.entity.MemoJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

/**
 * 메모 JPA 레포지토리 — Spring Data JPA 기반 쿼리 인터페이스.
 *
 * ─── LabelJpaRepository와의 차이 ─────────────────────────────────────────────
 * LabelJpaRepository는 메서드 이름 쿼리만 사용했지만,
 * MemoJpaRepository는 @Query 어노테이션으로 JPQL을 직접 작성한다.
 * 메서드 이름으로 표현하기 복잡한 쿼리(DISTINCT, JOIN FETCH, 다중 조건)가 필요하기 때문이다.
 *
 * ─── JPQL(Java Persistence Query Language)이란? ──────────────────────────────
 * 테이블/컬럼 이름 대신 엔티티 클래스/필드 이름을 사용하는 SQL 유사 언어.
 * Hibernate가 JPQL을 실제 SQL(H2, MySQL 등)로 변환한다.
 *
 * 예) JPQL: SELECT m FROM MemoJpaEntity m WHERE m.title = :title
 *     SQL:  SELECT * FROM memos WHERE title = ?
 *
 * 테이블명/컬럼명 대신 클래스명/필드명을 사용하므로
 * DB 스키마가 바뀌어도 엔티티 클래스만 수정하면 된다.
 */
interface MemoJpaRepository : JpaRepository<MemoJpaEntity, Long> {

    /**
     * 키워드로 메모를 검색한다 (제목, 내용, 라벨명 모두 검색).
     *
     * ─── JPQL 분석 ─────────────────────────────────────────────────────────
     * SELECT DISTINCT m       → 중복 없이 메모 조회 (JOIN으로 라벨 수만큼 row가 늘어나므로 DISTINCT 필요)
     * FROM MemoJpaEntity m    → 메모 엔티티 m으로 별칭
     * LEFT JOIN FETCH m.labels l → 라벨을 OUTER JOIN으로 함께 로드
     *
     * LEFT JOIN vs INNER JOIN:
     *   - INNER JOIN: 라벨이 없는 메모는 결과에서 제외됨 (부적절)
     *   - LEFT JOIN:  라벨이 없는 메모도 결과에 포함됨 (올바름)
     *
     * FETCH:
     *   @ManyToMany(fetch = LAZY)로 설정했으므로 기본적으로 지연 로딩.
     *   FETCH 키워드를 사용하면 한 쿼리에서 메모와 라벨을 한꺼번에 로드한다.
     *   FETCH 없으면: 메모 로드 후 labels에 접근할 때 추가 SELECT 발생 (N+1 문제)
     *   FETCH 있으면: JOIN으로 한 번에 로드 (1개 쿼리)
     *
     * WHERE 조건:
     *   LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
     *   → 대소문자 구분 없이 제목에 키워드가 포함되면 true
     *   OR LOWER(m.content) LIKE ...   → 내용에 포함되면 true
     *   OR LOWER(l.name) LIKE ...      → 라벨명에 포함되면 true
     *
     * :keyword → Spring Data JPA가 메서드 파라미터 `keyword`를 이 자리에 바인딩
     */
    @Query("""
        SELECT DISTINCT m FROM MemoJpaEntity m LEFT JOIN FETCH m.labels l
        WHERE LOWER(m.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
           OR LOWER(m.content) LIKE LOWER(CONCAT('%', :keyword, '%'))
           OR LOWER(l.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
    """)
    fun search(keyword: String): List<MemoJpaEntity>

    /**
     * 전체 메모를 라벨과 함께 조회한다.
     *
     * ─── 왜 기본 findAll()을 사용하지 않나? ────────────────────────────────
     * JpaRepository.findAll()은 메모만 조회한다.
     * 이후 각 메모의 labels에 접근하면 N개의 추가 SELECT가 발생한다 (N+1 문제).
     *
     * LEFT JOIN FETCH m.labels: 단일 쿼리로 메모 + 라벨을 한꺼번에 조회.
     * SELECT m FROM ... (DISTINCT 없음): 라벨 개수만큼 row가 중복될 수 있지만,
     * Hibernate가 영속성 컨텍스트에서 자동으로 중복을 제거한다.
     *
     * ─── 실제 발생하는 SQL ──────────────────────────────────────────────────
     * SELECT m.*, l.* FROM memos m LEFT JOIN memo_labels ml ON m.id = ml.memo_id
     *                               LEFT JOIN labels l ON ml.label_id = l.id
     */
    @Query("SELECT m FROM MemoJpaEntity m LEFT JOIN FETCH m.labels")
    fun findAllWithLabels(): List<MemoJpaEntity>
}
