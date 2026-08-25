package com.example.memo.application.port.out.label

import com.example.memo.domain.model.Label

/**
 * 라벨 조회를 위한 Outbound Port.
 *
 * 설계 원칙은 LoadMemoPort.kt 참조.
 * 구현체: adapter/out/persistence/LabelRepositoryAdapter.kt
 */
interface LoadLabelPort {

    /**
     * ID로 라벨을 조회한다.
     *
     * @param id 조회할 라벨 식별자
     * @return 라벨 도메인 객체, 없으면 null
     */
    fun findById(id: Long): Label?

    /**
     * 모든 라벨을 조회한다.
     *
     * @return 전체 라벨 목록
     */
    fun findAll(): List<Label>

    /**
     * 여러 ID로 라벨을 한 번에 조회한다.
     *
     * 메모 생성/수정 시 labelIds를 검증할 때 사용한다.
     * N번 쿼리 대신 IN 절 하나로 한 번에 조회해 성능을 최적화한다.
     *
     * @param ids 조회할 라벨 식별자 집합
     * @return 해당하는 라벨 목록 (없는 ID는 결과에 포함되지 않음)
     */
    fun findByIds(ids: Set<Long>): List<Label>

    /**
     * 해당 이름의 라벨이 이미 존재하는지 확인한다.
     *
     * 라벨 생성 시 중복 이름 검사에 사용한다.
     * findByName()으로 전체 객체를 조회하는 것보다 존재 여부만 확인하는 것이 효율적이다.
     *
     * @param name 확인할 라벨 이름
     * @return 해당 이름의 라벨이 존재하면 true
     */
    fun existsByName(name: String): Boolean
}
