package com.example.memo.application.port.`in`.label

import com.example.memo.domain.model.Label

/**
 * 라벨 생성 유스케이스 — Inbound Port.
 *
 * 라벨 이름 중복 검사를 포함한다.
 * 동일한 이름의 라벨이 이미 존재하면 IllegalArgumentException을 던진다.
 */
interface CreateLabelUseCase {

    /**
     * 라벨 생성 입력 데이터.
     *
     * @property name 생성할 라벨 이름
     */
    data class Command(val name: String)

    /**
     * 새 라벨을 생성하고 저장한 후 반환한다.
     *
     * @param command 라벨 생성 데이터
     * @return 저장 완료된 라벨 도메인 객체 (id 포함)
     * @throws IllegalArgumentException 동일한 이름의 라벨이 이미 존재할 때
     */
    fun create(command: Command): Label
}
