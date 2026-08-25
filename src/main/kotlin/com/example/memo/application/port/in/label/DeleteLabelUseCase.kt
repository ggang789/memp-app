package com.example.memo.application.port.`in`.label

/**
 * 라벨 삭제 유스케이스 — Inbound Port.
 *
 * 라벨을 삭제하면 해당 라벨과 메모의 연결(memo_labels 테이블)도 함께 제거된다.
 * JPA의 cascade 또는 DB의 외래키 설정에 의해 자동으로 처리된다.
 */
interface DeleteLabelUseCase {

    /**
     * 해당 ID의 라벨을 영구 삭제한다.
     *
     * @param id 삭제할 라벨의 식별자
     * @throws com.example.memo.domain.exception.LabelNotFoundException 해당 ID의 라벨이 없을 때
     */
    fun delete(id: Long)
}
