package com.example.memo.application.port.`in`.label

import com.example.memo.domain.model.Label

/**
 * 라벨 조회 유스케이스 — Inbound Port.
 *
 * 단건 조회와 전체 조회를 제공한다.
 * 라벨 검색은 메모 검색(GetMemoUseCase.search)에서 함께 처리하므로 별도 메서드가 없다.
 */
interface GetLabelUseCase {

    /**
     * 특정 ID의 라벨을 조회한다.
     *
     * @param id 조회할 라벨 식별자
     * @return 해당 라벨 도메인 객체
     * @throws com.example.memo.domain.exception.LabelNotFoundException 해당 ID의 라벨이 없을 때
     */
    fun getById(id: Long): Label

    /**
     * 저장된 모든 라벨을 조회한다.
     *
     * 사이드바 라벨 목록, 메모 편집 시 라벨 선택 UI 등에서 사용한다.
     *
     * @return 전체 라벨 목록 (없으면 빈 리스트)
     */
    fun getAll(): List<Label>
}
