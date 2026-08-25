package com.example.memo.application.port.`in`.memo

import com.example.memo.domain.model.Memo

/**
 * 메모 생성 유스케이스 — Inbound Port(인바운드 포트).
 *
 * ─── Inbound Port란? ─────────────────────────────────────────────────────────
 * 인바운드 포트는 "외부(컨트롤러)가 애플리케이션에 요청할 수 있는 기능"을 정의하는 인터페이스다.
 * 헥사고날 아키텍처에서 포트는 의존성 역전을 실현하는 핵심 수단이다.
 *
 * 흐름:
 *   MemoController → CreateMemoUseCase (인터페이스) ← MemoService (구현체)
 *
 * 컨트롤러는 MemoService를 직접 알지 못하고, CreateMemoUseCase 인터페이스만 안다.
 * 따라서 MemoService를 다른 구현체로 바꾸거나, 테스트 시 Mock으로 교체하기 쉽다.
 *
 * ─── 왜 기능마다 인터페이스를 분리했나? ─────────────────────────────────────
 * 인터페이스 분리 원칙(ISP: Interface Segregation Principle)에 따라
 * 각 유스케이스를 별도 인터페이스로 분리했다.
 *
 * 컨트롤러가 CreateMemoUseCase만 필요하다면 그것만 주입받으면 된다.
 * 불필요한 메서드가 포함된 커다란 인터페이스에 의존하지 않아도 된다.
 *
 * ─── 패키지명의 backtick(`in`) ───────────────────────────────────────────────
 * `in`은 Kotlin의 예약어(키워드)이기 때문에 패키지명으로 사용할 때 backtick으로 감싼다.
 */
interface CreateMemoUseCase {

    /**
     * 메모 생성에 필요한 입력 데이터를 담는 커맨드 객체.
     *
     * ─── 왜 파라미터를 직접 받지 않고 Command 객체를 쓰나? ─────────────────────
     * 1. 파라미터가 늘어나도 메서드 시그니처가 변하지 않는다.
     *    (파라미터 4개 → 5개가 되면 모든 호출부를 수정해야 하지만,
     *     Command에 필드 하나만 추가하면 된다.)
     *
     * 2. HTTP Request DTO와 UseCase 입력 모델을 분리한다.
     *    컨트롤러에서 CreateMemoRequest → Command 로 명시적 변환을 거침으로써
     *    HTTP 표현과 비즈니스 입력을 독립적으로 변경할 수 있다.
     *
     * 3. Command 객체는 data class로 선언해 equals(), hashCode(), copy() 등을
     *    자동으로 제공받는다. 테스트 작성 시 편리하다.
     *
     * @property title    메모 제목
     * @property content  메모 본문
     * @property colorHex 배경색 16진수 코드 (예: "#fff475")
     * @property labelIds 연결할 라벨 ID 집합
     */
    data class Command(
        val title: String,
        val content: String,
        val colorHex: String,
        val labelIds: Set<Long>,
    )

    /**
     * 새 메모를 생성하고 저장한 후 반환한다.
     *
     * @param command 메모 생성에 필요한 데이터
     * @return 저장 완료된 메모 도메인 객체 (id 포함)
     */
    fun create(command: Command): Memo
}
