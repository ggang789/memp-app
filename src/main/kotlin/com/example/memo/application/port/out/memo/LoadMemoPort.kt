package com.example.memo.application.port.out.memo

import com.example.memo.domain.model.Memo

/**
 * 메모 조회를 위한 Outbound Port(아웃바운드 포트).
 *
 * ─── Outbound Port란? ─────────────────────────────────────────────────────────
 * 아웃바운드 포트는 "애플리케이션이 외부(DB, 외부 API 등)에 요청하는 기능"을 정의하는 인터페이스다.
 * 이 인터페이스는 application 레이어에 위치하지만,
 * 실제 구현체(MemoRepositoryAdapter)는 adapter/out/persistence 레이어에 있다.
 *
 * ─── 의존성 역전 원칙(DIP) 적용 ────────────────────────────────────────────────
 * 일반적인 구조:   Service → Repository (Service가 Repository를 직접 의존)
 * DIP 적용 후:    Service → Port (인터페이스)  ←  Adapter (구현체)
 *
 * Service(MemoService)는 LoadMemoPort 인터페이스만 알고, JPA가 있는지도 모른다.
 * 따라서 JPA를 MongoDB로 바꿔도 Service 코드는 전혀 수정하지 않아도 된다.
 * 또한 테스트 시 FakeMemoRepository를 만들어 LoadMemoPort를 구현하면
 * 실제 DB 없이 Service를 테스트할 수 있다.
 *
 * ─── Load와 Save를 분리하는 이유 ────────────────────────────────────────────
 * 읽기와 쓰기를 인터페이스 수준에서 분리하면(CQRS 방향):
 *   - 읽기 전용 트랜잭션(@Transactional(readOnly=true))이 필요한 Service에
 *     실수로 save()를 호출하는 것을 컴파일 타임에 방지한다.
 *   - 읽기와 쓰기 저장소를 다르게 운영할 수 있다(예: 읽기는 Read Replica DB).
 */
interface LoadMemoPort {

    /**
     * ID로 메모를 조회한다.
     *
     * 반환 타입이 Memo? (nullable)인 이유:
     * 해당 ID의 메모가 없을 수도 있기 때문이다.
     * 호출부(MemoService)에서 null 여부를 확인해 없으면 예외를 던진다.
     *
     * @param id 조회할 메모 DB 식별자
     * @return 메모 도메인 객체, 없으면 null
     */
    fun findById(id: Long): Memo?

    /**
     * 모든 메모를 조회한다.
     * JPA 어댑터에서 N+1 문제를 방지하기 위해 라벨도 함께 조회(FETCH JOIN)한다.
     *
     * @return 전체 메모 목록
     */
    fun findAll(): List<Memo>

    /**
     * 키워드로 메모 내용을 검색한다. (본문 또는 제목 포함 여부)
     *
     * @param keyword 검색어
     * @return 검색 결과 메모 목록
     */
    fun searchByContent(keyword: String): List<Memo>

    /**
     * 라벨 이름으로 메모를 검색한다.
     *
     * @param labelName 검색할 라벨 이름
     * @return 해당 라벨이 연결된 메모 목록
     */
    fun searchByLabel(labelName: String): List<Memo>

    /**
     * 제목, 본문, 라벨 이름을 모두 포함한 통합 검색.
     *
     * @param keyword 검색어
     * @return 검색 결과 메모 목록
     */
    fun search(keyword: String): List<Memo>
}
