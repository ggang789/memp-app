package com.example.memo.domain.model

import com.example.memo.domain.model.vo.LabelId
import com.example.memo.domain.model.vo.MemoColor
import com.example.memo.domain.model.vo.MemoId
import java.time.LocalDateTime

/**
 * 메모 도메인 모델 — 이 애플리케이션의 핵심 Aggregate Root.
 *
 * ─── 헥사고날 아키텍처에서 이 클래스의 위치 ───────────────────────────────────
 * domain/model/ 에 위치하며, 외부 의존성(Spring, JPA 등)이 전혀 없는 순수 Kotlin 클래스다.
 * 이 클래스는 비즈니스 규칙과 상태 변경 행위만을 담당한다.
 *
 * ─── Aggregate Root란? ───────────────────────────────────────────────────────
 * Memo는 메모 도메인의 Aggregate Root다.
 * 메모에 라벨을 추가하거나, 메모를 고정하거나, 보관하는 행위는
 * 반드시 이 Memo 클래스의 메서드를 통해서만 이루어진다.
 * 외부에서 Memo 내부 상태를 직접 바꿀 수 없다.
 *
 * ─── private constructor 패턴 ────────────────────────────────────────────────
 * 외부에서 new Memo(...)로 인스턴스를 직접 만들 수 없다.
 * 반드시 create() 또는 restore() 팩토리 메서드를 사용해야 한다.
 * 이렇게 하면 객체 생성 시점을 통제하고 불변식을 항상 보장할 수 있다.
 */
class Memo private constructor(
    /**
     * 메모의 고유 식별자.
     * 새로 생성할 때는 null (DB가 ID를 부여하기 전).
     * DB에서 복원할 때는 MemoId 값이 채워진다.
     * Long 대신 MemoId(Value Object)를 사용해 타입 안전성을 확보한다.
     */
    val id: MemoId?,

    /**
     * 메모 제목. 최대 200자.
     * var로 선언된 이유: update() 메서드를 통해 변경 가능해야 하기 때문.
     */
    var title: String,

    /** 메모 본문 내용. 길이 제한 없음. */
    var content: String,

    /**
     * 메모 카드 배경색.
     * String이 아닌 MemoColor(enum Value Object)로 표현해
     * 허용되지 않는 색상 코드의 유입을 도메인 레벨에서 차단한다.
     */
    var color: MemoColor,

    /** 상단 고정 여부. true이면 메모 목록 최상단에 표시된다. */
    var pinned: Boolean,

    /** 보관 여부. true이면 일반 목록에서 숨겨지고 보관함에만 표시된다. */
    var archived: Boolean,

    /**
     * 이 메모에 연결된 라벨들의 식별자 집합.
     *
     * ─── Label 객체가 아닌 LabelId를 사용하는 이유 ──────────────────────────
     * DDD의 Aggregate 경계 원칙에 따라, 다른 Aggregate(Label)를 직접 참조하지 않는다.
     * ID로만 참조함으로써:
     *   1. Memo와 Label이 독립적인 트랜잭션으로 변경 가능해진다.
     *   2. Memo를 로딩할 때 연관된 Label을 모두 메모리에 올리지 않아도 된다.
     *
     * private으로 선언해 내부 MutableSet을 외부에서 직접 수정하지 못하게 한다.
     * 외부에는 labelIds getter를 통해 불변 Set만 노출한다.
     */
    private val _labelIds: MutableSet<LabelId>,

    /**
     * 메모 생성 시각. 한 번 설정되면 변경되지 않는다.
     * val로 선언해 불변성을 보장한다.
     */
    val createdAt: LocalDateTime,

    /**
     * 메모 마지막 수정 시각.
     * 제목, 내용, 색상, 고정 상태, 라벨 변경 시 자동으로 갱신된다.
     */
    var updatedAt: LocalDateTime,
) {

    /**
     * 연결된 라벨 ID 목록을 외부에 읽기 전용으로 노출하는 프로퍼티.
     *
     * toSet()으로 새 불변 집합을 만들어 반환한다.
     * 외부에서 반환된 Set을 수정해도 내부 _labelIds에 영향을 주지 않는다.
     * 이것이 캡슐화(Encapsulation)의 핵심이다.
     */
    val labelIds: Set<LabelId> get() = _labelIds.toSet()

    /**
     * ── companion object ────────────────────────────────────────────────────
     * Kotlin의 companion object는 Java의 static 멤버와 유사하다.
     * 인스턴스 없이 클래스명으로 직접 호출할 수 있다: Memo.create(...)
     * 여기서는 팩토리 메서드(Factory Method 패턴)를 정의한다.
     */
    companion object {

        /**
         * 새 메모를 생성하는 팩토리 메서드.
         *
         * create()와 restore()를 분리하는 이유:
         *   - create(): 사용자가 새 메모를 만들 때. id=null, 초기값 설정.
         *   - restore(): DB에서 기존 메모를 불러올 때. id 존재, 검증 생략.
         *
         * @param title   메모 제목 (앞뒤 공백은 자동으로 제거됨)
         * @param content 메모 본문
         * @param color   배경색 (기본값: 흰색)
         */
        fun create(
            title: String,
            content: String,
            color: MemoColor = MemoColor.DEFAULT,
        ): Memo {
            val now = LocalDateTime.now()
            return Memo(
                id = null,           // DB 저장 전이므로 ID 없음
                title = title.trim(), // 앞뒤 공백 제거
                content = content,
                color = color,
                pinned = false,      // 새 메모는 기본적으로 고정되지 않음
                archived = false,    // 새 메모는 보관 상태가 아님
                _labelIds = mutableSetOf(), // 라벨 없이 시작
                createdAt = now,
                updatedAt = now,
            )
        }

        /**
         * DB에서 조회한 데이터로 메모 도메인 객체를 복원하는 팩토리 메서드.
         *
         * create()와 달리 유효성 검증을 수행하지 않는다.
         * 이미 저장된 데이터는 저장 당시 검증을 통과한 상태이므로 재검증이 불필요하다.
         * 또한 이 메서드는 id 파라미터를 반드시 받아 DB의 기존 레코드와 연결시킨다.
         *
         * 호출자: MemoRepositoryAdapter.toDomain() (어댑터 레이어)
         */
        fun restore(
            id: MemoId,
            title: String,
            content: String,
            color: MemoColor,
            pinned: Boolean,
            archived: Boolean,
            labelIds: Set<LabelId>,
            createdAt: LocalDateTime,
            updatedAt: LocalDateTime,
        ): Memo = Memo(
            id = id,
            title = title,
            content = content,
            color = color,
            pinned = pinned,
            archived = archived,
            _labelIds = labelIds.toMutableSet(), // 불변 Set → 가변 Set으로 변환해 내부 저장
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    // ── 도메인 행위 메서드 (Domain Behavior Methods) ──────────────────────────
    //
    // 상태를 변경하는 모든 행위는 이곳에 정의한다.
    // 서비스 레이어에서 memo.title = "..." 처럼 필드를 직접 수정하는 것을 금지하고,
    // 반드시 아래 메서드들을 통해서만 상태를 변경한다.
    // 이렇게 하면 비즈니스 규칙이 도메인 모델 안에 응집되어 유지보수가 쉬워진다.

    /**
     * 제목, 내용, 색상을 한꺼번에 수정한다.
     * 수정 시각을 현재 시각으로 자동 갱신한다.
     *
     * @param title   새 제목 (앞뒤 공백 자동 제거)
     * @param content 새 본문
     * @param color   새 배경색
     */
    fun update(title: String, content: String, color: MemoColor) {
        this.title = title.trim()
        this.content = content
        this.color = color
        this.updatedAt = LocalDateTime.now()
    }

    /**
     * 메모를 상단에 고정한다.
     *
     * updatedAt을 갱신하는 이유:
     *   고정 상태 변경도 메모에 대한 변경이므로 수정 시각을 기록한다.
     *   이를 통해 "가장 최근에 수정된 메모"를 정확히 조회할 수 있다.
     */
    fun pin() {
        pinned = true
        updatedAt = LocalDateTime.now()
    }

    /**
     * 메모 고정을 해제한다.
     */
    fun unpin() {
        pinned = false
        updatedAt = LocalDateTime.now()
    }

    /**
     * 메모를 보관함으로 이동한다.
     *
     * ─── 비즈니스 규칙: 보관 시 고정 해제 ────────────────────────────────────
     * 보관된 메모는 일반 메모 목록에 표시되지 않으므로, 고정 상태를 유지할 필요가 없다.
     * "보관" 행위에 "고정 해제"라는 부수적 규칙을 도메인 메서드 내부에 캡슐화함으로써,
     * 서비스 레이어가 이 규칙을 별도로 처리하지 않아도 자동으로 적용된다.
     *
     * 이것이 바로 도메인 모델에 비즈니스 로직을 담는 이유다.
     */
    fun archive() {
        archived = true
        pinned = false  // 보관 시 고정 자동 해제 (비즈니스 규칙)
        updatedAt = LocalDateTime.now()
    }

    /**
     * 보관된 메모를 일반 메모 목록으로 복원한다.
     */
    fun unarchive() {
        archived = false
        updatedAt = LocalDateTime.now()
    }

    /**
     * 메모에 라벨을 추가한다.
     *
     * Set을 사용하므로 동일한 라벨을 두 번 추가해도 중복되지 않는다.
     *
     * @param labelId 추가할 라벨의 식별자
     */
    fun addLabel(labelId: LabelId) {
        _labelIds.add(labelId)
        updatedAt = LocalDateTime.now()
    }

    /**
     * 메모에서 특정 라벨을 제거한다.
     *
     * 존재하지 않는 라벨을 제거하려 해도 예외를 던지지 않는다.
     * MutableSet.remove()는 원소가 없으면 false를 반환하고 조용히 종료한다.
     *
     * @param labelId 제거할 라벨의 식별자
     */
    fun removeLabel(labelId: LabelId) {
        _labelIds.remove(labelId)
        updatedAt = LocalDateTime.now()
    }

    /**
     * 메모에 연결된 라벨 목록 전체를 새 목록으로 교체한다.
     *
     * 개별 추가/제거 대신 한 번에 라벨 목록을 갱신할 때 사용한다.
     * (예: 메모 수정 API에서 새 라벨 ID 목록을 전달받았을 때)
     *
     * clear()로 기존 라벨을 모두 지우고, addAll()로 새 라벨을 추가한다.
     *
     * @param labelIds 새로 설정할 라벨 ID 집합
     */
    fun replaceLabels(labelIds: Set<LabelId>) {
        _labelIds.clear()
        _labelIds.addAll(labelIds)
        updatedAt = LocalDateTime.now()
    }
}
