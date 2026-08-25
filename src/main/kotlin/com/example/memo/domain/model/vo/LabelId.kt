package com.example.memo.domain.model.vo

/**
 * 라벨의 식별자를 나타내는 Value Object(값 객체).
 *
 * MemoId와 동일한 설계 원칙을 따른다.
 * LabelId와 MemoId는 둘 다 Long을 감싸지만, 타입이 다르기 때문에
 * 컴파일러가 두 ID의 혼용을 방지해 준다.
 *
 *   예) memo.addLabel(LabelId(1L))  ← 올바름
 *       memo.addLabel(MemoId(1L))   ← 컴파일 에러: Type mismatch
 *
 * @JvmInline value class 에 대한 자세한 설명은 MemoId.kt 참조.
 */
@JvmInline
value class LabelId(val value: Long) {

    /**
     * 생성 시 값이 음수가 아닌지 검증한다.
     * DB의 AUTO_INCREMENT ID는 항상 0 이상의 값을 가져야 한다.
     */
    init {
        require(value >= 0) { "LabelId must be non-negative" }
    }
}
