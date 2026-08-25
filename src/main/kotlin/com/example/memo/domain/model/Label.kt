package com.example.memo.domain.model

import com.example.memo.domain.model.vo.LabelId

/**
 * 라벨 도메인 모델 — Aggregate Root.
 *
 * ─── Aggregate Root란? ───────────────────────────────────────────────────────
 * Aggregate는 하나의 일관성 단위(Consistency Boundary)다.
 * Aggregate Root는 외부에서 이 집합에 접근하는 유일한 진입점이다.
 * Label은 단독으로 존재할 수 있는 독립적인 Aggregate Root다.
 *
 * ─── Memo와의 관계 ──────────────────────────────────────────────────────────
 * Memo는 Label 객체를 직접 보유하지 않고, LabelId(식별자)만 참조한다.
 * 이는 DDD의 Aggregate 경계 원칙에 따른 것이다:
 *   - 다른 Aggregate를 직접 참조하면 두 집합이 하나의 트랜잭션에 묶이게 된다.
 *   - ID로만 참조하면 각 Aggregate가 독립적으로 변경될 수 있다.
 *
 * ─── private constructor 패턴 ────────────────────────────────────────────────
 * 생성자를 private으로 막고, companion object의 팩토리 메서드를 통해서만 인스턴스를 만든다.
 * 이렇게 하면 "새로 만들 때(create)"와 "DB에서 복원할 때(restore)"를
 * 명확히 구분하여 불변식(invariant)을 일관되게 적용할 수 있다.
 */
class Label private constructor(
    /** 라벨의 고유 식별자. 새로 생성할 때는 null (DB가 ID를 부여하기 전) */
    val id: LabelId?,

    /** 라벨 이름. 예: "업무", "개인", "아이디어" */
    var name: String,
) {
    companion object {

        /**
         * 새 라벨을 생성하는 팩토리 메서드.
         *
         * id가 null인 이유:
         *   아직 DB에 저장되지 않았으므로 DB가 부여하는 AUTO_INCREMENT ID를 모른다.
         *   저장 후 반환된 객체에 id가 채워진다.
         *
         * @param name 라벨 이름 (공백 불가, 50자 이하)
         * @throws IllegalArgumentException 이름이 비어있거나 50자를 초과할 때
         */
        fun create(name: String): Label {
            // require() : 조건이 false이면 IllegalArgumentException 발생
            // isNotBlank() : null이 아니고, 공백만으로 구성되지 않은 문자열 확인
            require(name.isNotBlank()) { "Label name must not be blank" }
            require(name.length <= 50) { "Label name must not exceed 50 characters" }
            // trim() : 앞뒤 공백 제거 ("  업무  " → "업무")
            return Label(id = null, name = name.trim())
        }

        /**
         * DB에 저장된 라벨을 도메인 객체로 복원하는 팩토리 메서드.
         *
         * 이미 저장된 데이터이므로 유효성 검증을 생략한다.
         * (저장 시점에 이미 검증을 통과했으므로 복원 시 재검증은 불필요하다.)
         *
         * @param id   DB에서 부여된 라벨 식별자
         * @param name 저장된 라벨 이름
         */
        fun restore(id: LabelId, name: String): Label =
            Label(id = id, name = name)
    }

    /**
     * 라벨 이름을 변경하는 도메인 행위 메서드.
     *
     * ─── 왜 필드 직접 수정 대신 메서드를 쓰나? ───────────────────────────────
     * 서비스 레이어에서 label.name = newName 처럼 직접 필드를 바꾸면,
     * 유효성 검증 로직이 서비스 곳곳에 흩어지게 된다.
     * 도메인 메서드로 캡슐화하면 어디서 호출하든 항상 동일한 비즈니스 규칙이 적용된다.
     *
     * @param newName 변경할 새 이름 (공백 불가, 50자 이하)
     * @throws IllegalArgumentException 이름이 비어있거나 50자를 초과할 때
     */
    fun rename(newName: String) {
        require(newName.isNotBlank()) { "Label name must not be blank" }
        require(newName.length <= 50) { "Label name must not exceed 50 characters" }
        this.name = newName.trim()
    }
}
