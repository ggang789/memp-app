package com.example.memo.domain.model.vo

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class MemoColorTest {

    @Test
    fun `fromHex - 알려진 hex 코드로 올바른 색상을 반환한다`() {
        assertThat(MemoColor.fromHex("#ffffff")).isEqualTo(MemoColor.DEFAULT)
        assertThat(MemoColor.fromHex("#f28b82")).isEqualTo(MemoColor.RED)
        assertThat(MemoColor.fromHex("#fff475")).isEqualTo(MemoColor.YELLOW)
        assertThat(MemoColor.fromHex("#ccff90")).isEqualTo(MemoColor.GREEN)
    }

    @Test
    fun `fromHex - 알 수 없는 hex 코드는 DEFAULT를 반환한다`() {
        assertThat(MemoColor.fromHex("#000000")).isEqualTo(MemoColor.DEFAULT)
        assertThat(MemoColor.fromHex("invalid")).isEqualTo(MemoColor.DEFAULT)
        assertThat(MemoColor.fromHex("")).isEqualTo(MemoColor.DEFAULT)
    }

    @Test
    fun `fromHex - 대소문자를 구분하지 않는다`() {
        assertThat(MemoColor.fromHex("#FFFFFF")).isEqualTo(MemoColor.DEFAULT)
        assertThat(MemoColor.fromHex("#F28B82")).isEqualTo(MemoColor.RED)
    }

    @Test
    fun `hex - 각 색상의 hex 값이 올바르다`() {
        assertThat(MemoColor.DEFAULT.hex).isEqualTo("#ffffff")
        assertThat(MemoColor.RED.hex).isEqualTo("#f28b82")
        assertThat(MemoColor.YELLOW.hex).isEqualTo("#fff475")
    }
}
