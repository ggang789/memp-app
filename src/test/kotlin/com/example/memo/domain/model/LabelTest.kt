package com.example.memo.domain.model

import com.example.memo.domain.model.vo.LabelId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class LabelTest {

    // ── create() ─────────────────────────────────────────────────────────────

    @Test
    fun `create - 유효한 이름으로 라벨을 생성한다`() {
        val label = Label.create("업무")

        assertThat(label.id).isNull()
        assertThat(label.name).isEqualTo("업무")
    }

    @Test
    fun `create - 이름의 앞뒤 공백을 제거한다`() {
        val label = Label.create("  개인  ")

        assertThat(label.name).isEqualTo("개인")
    }

    @Test
    fun `create - 빈 이름으로 생성하면 예외가 발생한다`() {
        assertThatThrownBy { Label.create("") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("blank")
    }

    @Test
    fun `create - 공백만 있는 이름으로 생성하면 예외가 발생한다`() {
        assertThatThrownBy { Label.create("   ") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `create - 50자를 초과하는 이름으로 생성하면 예외가 발생한다`() {
        val longName = "a".repeat(51)

        assertThatThrownBy { Label.create(longName) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("50")
    }

    @Test
    fun `create - 정확히 50자인 이름은 허용된다`() {
        val name = "a".repeat(50)

        val label = Label.create(name)

        assertThat(label.name).isEqualTo(name)
    }

    // ── restore() ────────────────────────────────────────────────────────────

    @Test
    fun `restore - ID와 이름으로 라벨을 복원한다`() {
        val label = Label.restore(id = LabelId(5L), name = "복원된 라벨")

        assertThat(label.id?.value).isEqualTo(5L)
        assertThat(label.name).isEqualTo("복원된 라벨")
    }

    // ── rename() ─────────────────────────────────────────────────────────────

    @Test
    fun `rename - 라벨 이름을 변경한다`() {
        val label = Label.create("원래 이름")

        label.rename("새 이름")

        assertThat(label.name).isEqualTo("새 이름")
    }

    @Test
    fun `rename - 빈 이름으로 변경하면 예외가 발생한다`() {
        val label = Label.create("이름")

        assertThatThrownBy { label.rename("") }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `rename - 50자를 초과하는 이름으로 변경하면 예외가 발생한다`() {
        val label = Label.create("이름")

        assertThatThrownBy { label.rename("a".repeat(51)) }
            .isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test
    fun `rename - 앞뒤 공백을 제거한다`() {
        val label = Label.create("이름")

        label.rename("  새 이름  ")

        assertThat(label.name).isEqualTo("새 이름")
    }
}
