package com.example.memo.application.port.`in`.memo

import com.example.memo.domain.model.Memo

/**
 * 메모 수정 유스케이스 — Inbound Port.
 *
 * 제목, 내용, 색상, 고정 여부, 보관 여부, 라벨 목록을 한 번에 수정한다.
 * CreateMemoUseCase와 동일한 설계 원칙(포트 분리, Command 패턴)을 따른다.
 */
interface UpdateMemoUseCase {

    /**
     * 메모 수정에 필요한 입력 데이터.
     *
     * @property id       수정할 메모의 식별자
     * @property title    새 제목
     * @property content  새 본문
     * @property colorHex 새 배경색 코드
     * @property pinned   고정 여부 (true: 상단 고정)
     * @property archived 보관 여부 (true: 보관함으로 이동)
     * @property labelIds 새 라벨 ID 집합 (기존 라벨을 완전히 교체)
     */
    data class Command(
        val id: Long,
        val title: String,
        val content: String,
        val colorHex: String,
        val pinned: Boolean,
        val archived: Boolean,
        val labelIds: Set<Long>,
    )

    /**
     * 기존 메모를 수정하고 저장한 후 반환한다.
     *
     * @param command 수정할 데이터
     * @return 수정 완료된 메모 도메인 객체
     * @throws com.example.memo.domain.exception.MemoNotFoundException 해당 ID의 메모가 없을 때
     */
    fun update(command: Command): Memo
}
