package com.example.memo.application.port.`in`.label

import com.example.memo.domain.model.Label

/**
 * 라벨 이름 수정 유스케이스 — Inbound Port.
 */
interface UpdateLabelUseCase {

    /**
     * 라벨 수정 입력 데이터.
     *
     * @property id   수정할 라벨의 식별자
     * @property name 변경할 새 이름
     */
    data class Command(val id: Long, val name: String)

    /**
     * 라벨 이름을 수정하고 저장한 후 반환한다.
     *
     * @param command 수정 데이터
     * @return 수정 완료된 라벨 도메인 객체
     * @throws com.example.memo.domain.exception.LabelNotFoundException 해당 ID의 라벨이 없을 때
     */
    fun update(command: Command): Label
}
