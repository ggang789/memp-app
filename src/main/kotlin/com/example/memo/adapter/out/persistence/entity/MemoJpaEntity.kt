package com.example.memo.adapter.out.persistence.entity

import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import java.time.LocalDateTime

/**
 * 메모 JPA 엔티티 — 아웃바운드 어댑터의 영속성 모델.
 *
 * ─── 역할 ──────────────────────────────────────────────────────────────────
 * DB 테이블 "memos"와 "memo_labels"(중간 테이블)를 표현한다.
 * 도메인 모델(Memo)은 JPA를 모르고, 이 엔티티가 JPA ↔ 도메인 간 변환 경계 역할을 한다.
 * 변환(매핑)은 MemoRepositoryAdapter 클래스에서 수행한다.
 *
 * ─── 두 테이블 관계 ───────────────────────────────────────────────────────
 * memos (1) ←────── (N) memo_labels (N) ───────→ (1) labels
 *
 * 하나의 메모는 여러 라벨을 가질 수 있고,
 * 하나의 라벨은 여러 메모에 붙을 수 있다 → ManyToMany 관계.
 * memo_labels 테이블이 두 테이블 사이의 연결 고리(Join Table) 역할을 한다.
 */
@Entity
@Table(name = "memos")
class MemoJpaEntity(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // ↑ IDENTITY 전략: DB가 AUTO_INCREMENT로 ID를 생성. INSERT 후 생성된 ID를 읽어옴.
    val id: Long = 0,

    @Column(nullable = false, length = 200)
    // ↑ 제목: NOT NULL, VARCHAR(200)
    var title: String,

    @Column(columnDefinition = "TEXT")
    // ↑ columnDefinition = "TEXT": 메모 내용은 길 수 있으므로 VARCHAR 대신 TEXT 타입 사용.
    //   TEXT는 최대 65,535 bytes (MySQL 기준), H2에서는 CLOB으로 처리됨.
    var content: String,

    @Column(nullable = false, length = 20)
    // ↑ 색상은 "#ffffff" 같은 16진수 코드 문자열로 저장. 최대 7자이므로 length = 20은 여유를 둔 값.
    // MemoColor enum의 .hex 프로퍼티 값이 이 컬럼에 저장된다.
    var color: String,

    // 별도 @Column 없이 기본 컬럼으로 저장 (NULL 허용, BOOLEAN/BIT 타입)
    var pinned: Boolean = false,

    var archived: Boolean = false,

    @ManyToMany(fetch = FetchType.LAZY)
    // ↑ @ManyToMany: 메모와 라벨은 다대다 관계
    //
    // fetch = FetchType.LAZY (지연 로딩):
    //   메모를 조회할 때 라벨을 즉시 로드하지 않는다.
    //   실제로 labels 컬렉션에 접근할 때 쿼리를 실행한다.
    //   (즉시 로딩 EAGER는 예상치 못한 쿼리를 대량 발생시킬 수 있어 위험하다.)
    //
    // @ManyToMany는 기본적으로 양방향이지만, 여기서는 메모→라벨 방향만 선언한다.
    // 라벨 엔티티에서는 역방향(labels → memos)을 선언하지 않는다.
    // 단방향으로 충분하고, 양방향은 관리 포인트가 늘어 복잡해진다.
    @JoinTable(
        name = "memo_labels",
        // ↑ 연결 테이블(조인 테이블) 이름
        joinColumns = [JoinColumn(name = "memo_id")],
        // ↑ 현재 엔티티(MemoJpaEntity)의 FK 컬럼명: memo_labels.memo_id → memos.id 참조
        inverseJoinColumns = [JoinColumn(name = "label_id")],
        // ↑ 반대편 엔티티(LabelJpaEntity)의 FK 컬럼명: memo_labels.label_id → labels.id 참조
    )
    // MutableSet을 사용하는 이유:
    //   - 중복 라벨을 자동으로 방지한다 (Set의 특성)
    //   - save() 시 labels.clear() → addAll() 패턴으로 교체하므로 Mutable이 필요하다
    val labels: MutableSet<LabelJpaEntity> = mutableSetOf(),

    @CreationTimestamp
    @Column(updatable = false)
    // ↑ @CreationTimestamp: Hibernate가 INSERT 시점에 자동으로 현재 시각을 채워준다.
    // ↑ updatable = false: UPDATE 쿼리에서 이 컬럼을 제외한다 (생성 시각은 불변).
    val createdAt: LocalDateTime = LocalDateTime.now(),

    @UpdateTimestamp
    // ↑ @UpdateTimestamp: Hibernate가 INSERT/UPDATE 시점마다 자동으로 현재 시각을 갱신한다.
    // var로 선언한 이유: 업데이트 시 Hibernate가 값을 갱신해야 하므로 가변 필드.
    var updatedAt: LocalDateTime = LocalDateTime.now(),
)
