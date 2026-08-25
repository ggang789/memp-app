package com.example.memo.adapter.out.persistence.entity

import jakarta.persistence.*

/**
 * 라벨 JPA 엔티티 — 아웃바운드 어댑터의 영속성 모델.
 *
 * ─── JPA 엔티티(Entity)란? ────────────────────────────────────────────────────
 * JPA(Java Persistence API)가 관리하는 데이터베이스 테이블과 1:1로 매핑되는 클래스다.
 * Hibernate가 이 클래스를 읽어 DDL(CREATE TABLE ...)을 자동 생성한다.
 *
 * ─── 도메인 모델(Label)과의 차이 ─────────────────────────────────────────────
 * Label (도메인 모델):
 *   - 헥사고날 아키텍처의 핵심 — Spring, JPA를 전혀 모른다
 *   - 비즈니스 규칙을 포함한다 (이름 공백 불허 등)
 *   - Value Object인 LabelId를 포함한다
 *
 * LabelJpaEntity (영속성 모델):
 *   - JPA 어노테이션만 포함 — 비즈니스 로직 없음
 *   - 데이터베이스 컬럼과 1:1 매핑
 *   - Long 타입의 원시 ID (Value Object 없음)
 *
 * 두 모델을 분리하는 이유: 도메인 모델이 영속성 기술(JPA)에 오염되지 않도록 보호.
 * 예를 들어 DB를 MongoDB로 교체해도 도메인 모델은 변경 없이 유지된다.
 *
 * ─── data class가 아닌 일반 class를 사용하는 이유 ────────────────────────────
 * JPA 스펙은 엔티티에 인수 없는 기본 생성자(no-arg constructor)를 요구한다.
 * Kotlin data class는 equals/hashCode를 id 기반이 아닌 모든 프로퍼티 기반으로 구현하는데,
 * 이는 JPA 영속성 컨텍스트(1차 캐시)와 충돌을 일으킬 수 있다.
 * (Hibernate 프록시는 서브클래싱을 이용하는데, data class는 상속에 비우호적이다.)
 * 따라서 JPA 엔티티는 일반 class로 정의하는 것이 관례다.
 */
@Entity
@Table(name = "labels")
// ↑ @Entity: 이 클래스가 JPA 관리 엔티티임을 선언
// ↑ @Table(name = "labels"): 매핑할 DB 테이블 이름 지정. 생략하면 클래스명(LabelJpaEntity)이 테이블명이 됨.
class LabelJpaEntity(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // ↑ @Id: 이 필드가 기본 키(Primary Key)임을 선언
    // ↑ @GeneratedValue(IDENTITY): DB의 AUTO_INCREMENT 전략을 사용
    //   H2에서는 SEQUENCE 방식으로 동작하며, INSERT 후 생성된 ID를 자동으로 읽어온다.
    //   val이지만 id = 0 기본값을 두는 이유: DB에 저장 전(transient 상태)에는 아직 ID가 없으므로 0으로 초기화.
    val id: Long = 0,

    @Column(unique = true, nullable = false, length = 50)
    // ↑ @Column: DB 컬럼 설정
    //   unique = true    → labels 테이블에서 name은 유일해야 한다 (UNIQUE 제약)
    //   nullable = false → NOT NULL 제약 (이름이 없는 라벨은 불가)
    //   length = 50      → VARCHAR(50) 생성
    // var로 선언한 이유: 라벨 이름은 수정 가능하므로 가변(mutable) 필드로 선언
    var name: String,
)
