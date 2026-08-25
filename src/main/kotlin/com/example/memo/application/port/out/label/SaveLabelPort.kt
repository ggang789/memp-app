package com.example.memo.application.port.out.label

import com.example.memo.domain.model.Label

/**
 * 라벨 저장/삭제를 위한 Outbound Port.
 *
 * 설계 원칙은 SaveMemoPort.kt 참조.
 * 구현체: adapter/out/persistence/LabelRepositoryAdapter.kt
 */
interface SaveLabelPort {

    /**
     * 라벨을 저장(신규 생성 또는 수정)한다.
     *
     * @param label 저장할 라벨 도메인 객체
     * @return 저장된 라벨 도메인 객체 (id 포함)
     */
    fun save(label: Label): Label

    /**
     * 해당 ID의 라벨을 DB에서 삭제한다.
     *
     * 라벨 삭제 시 메모와의 연결(memo_labels 테이블)도 JPA cascade 설정에 따라 제거된다.
     *
     * @param id 삭제할 라벨의 DB 식별자
     */
    fun delete(id: Long)
}
