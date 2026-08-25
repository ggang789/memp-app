package com.example.memo.application.port.`in`.memo

import com.example.memo.domain.model.Memo

/**
 * 메모 조회 유스케이스 — Inbound Port.
 *
 * 단건 조회, 전체 조회, 검색을 하나의 인터페이스로 묶는다.
 * 읽기 전용 유스케이스이므로 상태를 변경하지 않는다.
 */
interface GetMemoUseCase {

    /**
     * 특정 ID의 메모를 조회한다.
     *
     * @param id 조회할 메모 식별자
     * @return 해당 메모 도메인 객체
     * @throws com.example.memo.domain.exception.MemoNotFoundException 해당 ID의 메모가 없을 때
     */
    fun getById(id: Long): Memo

    /**
     * 저장된 모든 메모를 조회한다.
     *
     * @return 전체 메모 목록 (없으면 빈 리스트)
     */
    fun getAll(): List<Memo>

    /**
     * 키워드로 메모를 검색한다.
     *
     * 제목, 본문 내용, 연결된 라벨 이름을 모두 대상으로 검색한다.
     * 대소문자를 구분하지 않는다.
     *
     * @param keyword 검색어
     * @return 검색 결과 메모 목록 (없으면 빈 리스트)
     */
    fun search(keyword: String): List<Memo>
}
