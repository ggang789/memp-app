package com.example.memo.application.port.`in`.memo

/**
 * 메모 삭제 유스케이스 — Inbound Port.
 *
 * 삭제는 반환값이 없으므로 Command 객체 없이 id만 직접 받는다.
 * 반환 타입이 Unit(void)이므로 삭제 성공 시 아무것도 반환하지 않는다.
 */
interface DeleteMemoUseCase {

    /**
     * 해당 ID의 메모를 영구 삭제한다.
     *
     * @param id 삭제할 메모의 식별자
     * @throws com.example.memo.domain.exception.MemoNotFoundException 해당 ID의 메모가 없을 때
     */
    fun delete(id: Long)
}
