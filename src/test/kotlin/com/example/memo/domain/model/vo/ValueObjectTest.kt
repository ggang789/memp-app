package com.example.memo.domain.model.vo

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class ValueObjectTest {

    // ── MemoId ───────────────────────────────────────────────────────────────

    @Test
    fun `MemoId - 양수 값으로 생성된다`() {
        val id = MemoId(1L)
        assertThat(id.value).isEqualTo(1L)
    }

    @Test
    fun `MemoId - 0으로 생성된다`() {
        val id = MemoId(0L)
        assertThat(id.value).isEqualTo(0L)
    }

    @Test
    fun `MemoId - 음수 값은 예외가 발생한다`() {
        assertThatThrownBy { MemoId(-1L) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `MemoId - 같은 값은 동등하다`() {
        assertThat(MemoId(1L)).isEqualTo(MemoId(1L))
    }

    // ── LabelId ──────────────────────────────────────────────────────────────

    @Test
    fun `LabelId - 양수 값으로 생성된다`() {
        val id = LabelId(5L)
        assertThat(id.value).isEqualTo(5L)
    }

    @Test
    fun `LabelId - 음수 값은 예외가 발생한다`() {
        assertThatThrownBy { LabelId(-1L) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `LabelId - 같은 값은 동등하다`() {
        assertThat(LabelId(10L)).isEqualTo(LabelId(10L))
    }
}
