package com.example.memo.application.port.out.memo

import com.example.memo.domain.model.Memo

/**
 * 메모 저장/삭제를 위한 Outbound Port(아웃바운드 포트).
 *
 * LoadMemoPort와 쌍을 이루어 메모의 CRUD를 담당한다.
 * 읽기(Load)와 쓰기(Save)를 분리한 이유는 LoadMemoPort.kt 참조.
 *
 * 구현체: adapter/out/persistence/MemoRepositoryAdapter.kt
 */
interface SaveMemoPort {

    /**
     * 메모를 저장(신규 생성 또는 수정)한다.
     *
     * Upsert 방식:
     *   - memo.id == null → 새 레코드를 DB에 INSERT
     *   - memo.id != null → 기존 레코드를 DB에 UPDATE
     *
     * 저장 후 DB가 부여한 ID가 채워진 새 Memo 객체를 반환한다.
     * (특히 신규 생성 시 반환된 객체의 id가 채워져 있다.)
     *
     * @param memo 저장할 메모 도메인 객체
     * @return 저장된 메모 도메인 객체 (id 포함)
     */
    fun save(memo: Memo): Memo

    /**
     * 해당 ID의 메모를 DB에서 삭제한다.
     *
     * @param id 삭제할 메모의 DB 식별자
     */
    fun delete(id: Long)
}
