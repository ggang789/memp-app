package com.example.memo.domain.model

import com.example.memo.domain.model.vo.LabelId
import com.example.memo.domain.model.vo.MemoColor
import com.example.memo.domain.model.vo.MemoId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class MemoTest {

    // ── create() ─────────────────────────────────────────────────────────────

    @Test
    fun `create - 새 메모를 기본값으로 생성한다`() {
        val memo = Memo.create(title = "제목", content = "내용")

        assertThat(memo.id).isNull()
        assertThat(memo.title).isEqualTo("제목")
        assertThat(memo.content).isEqualTo("내용")
        assertThat(memo.color).isEqualTo(MemoColor.DEFAULT)
        assertThat(memo.pinned).isFalse()
        assertThat(memo.archived).isFalse()
        assertThat(memo.labelIds).isEmpty()
    }

    @Test
    fun `create - 제목의 앞뒤 공백을 제거한다`() {
        val memo = Memo.create(title = "  제목  ", content = "")

        assertThat(memo.title).isEqualTo("제목")
    }

    @Test
    fun `create - 지정한 색상으로 생성된다`() {
        val memo = Memo.create(title = "", content = "", color = MemoColor.YELLOW)

        assertThat(memo.color).isEqualTo(MemoColor.YELLOW)
    }

    // ── restore() ────────────────────────────────────────────────────────────

    @Test
    fun `restore - DB 데이터로 메모를 복원한다`() {
        val now = LocalDateTime.now()
        val memo = Memo.restore(
            id = MemoId(1L),
            title = "복원 제목",
            content = "복원 내용",
            color = MemoColor.RED,
            pinned = true,
            archived = false,
            labelIds = setOf(LabelId(10L)),
            createdAt = now,
            updatedAt = now,
        )

        assertThat(memo.id?.value).isEqualTo(1L)
        assertThat(memo.title).isEqualTo("복원 제목")
        assertThat(memo.pinned).isTrue()
        assertThat(memo.labelIds).containsExactly(LabelId(10L))
    }

    // ── update() ─────────────────────────────────────────────────────────────

    @Test
    fun `update - 제목, 내용, 색상을 변경한다`() {
        val memo = Memo.create(title = "원래 제목", content = "원래 내용")

        memo.update(title = "새 제목", content = "새 내용", color = MemoColor.BLUE)

        assertThat(memo.title).isEqualTo("새 제목")
        assertThat(memo.content).isEqualTo("새 내용")
        assertThat(memo.color).isEqualTo(MemoColor.BLUE)
    }

    @Test
    fun `update - 수정 시각이 갱신된다`() {
        val memo = Memo.create(title = "제목", content = "")
        val beforeUpdate = memo.updatedAt

        Thread.sleep(10)
        memo.update(title = "새 제목", content = "", color = MemoColor.DEFAULT)

        assertThat(memo.updatedAt).isAfter(beforeUpdate)
    }

    // ── pin() / unpin() ───────────────────────────────────────────────────────

    @Test
    fun `pin - 메모를 상단 고정한다`() {
        val memo = Memo.create(title = "제목", content = "")

        memo.pin()

        assertThat(memo.pinned).isTrue()
    }

    @Test
    fun `unpin - 메모 고정을 해제한다`() {
        val memo = Memo.create(title = "제목", content = "")
        memo.pin()

        memo.unpin()

        assertThat(memo.pinned).isFalse()
    }

    // ── archive() ────────────────────────────────────────────────────────────

    @Test
    fun `archive - 보관 시 archived가 true가 된다`() {
        val memo = Memo.create(title = "제목", content = "")

        memo.archive()

        assertThat(memo.archived).isTrue()
    }

    @Test
    fun `archive - 보관 시 고정 상태가 해제된다 (비즈니스 규칙)`() {
        val memo = Memo.create(title = "제목", content = "")
        memo.pin()
        assertThat(memo.pinned).isTrue()

        memo.archive()

        assertThat(memo.pinned).isFalse()
    }

    @Test
    fun `unarchive - 보관 해제 시 archived가 false가 된다`() {
        val memo = Memo.create(title = "제목", content = "")
        memo.archive()

        memo.unarchive()

        assertThat(memo.archived).isFalse()
    }

    // ── addLabel() / removeLabel() / replaceLabels() ──────────────────────────

    @Test
    fun `addLabel - 라벨을 추가한다`() {
        val memo = Memo.create(title = "제목", content = "")

        memo.addLabel(LabelId(1L))

        assertThat(memo.labelIds).containsExactly(LabelId(1L))
    }

    @Test
    fun `addLabel - 동일한 라벨을 중복 추가해도 한 개만 유지된다`() {
        val memo = Memo.create(title = "제목", content = "")

        memo.addLabel(LabelId(1L))
        memo.addLabel(LabelId(1L))

        assertThat(memo.labelIds).hasSize(1)
    }

    @Test
    fun `removeLabel - 라벨을 제거한다`() {
        val memo = Memo.create(title = "제목", content = "")
        memo.addLabel(LabelId(1L))

        memo.removeLabel(LabelId(1L))

        assertThat(memo.labelIds).isEmpty()
    }

    @Test
    fun `removeLabel - 존재하지 않는 라벨 제거 시 예외가 발생하지 않는다`() {
        val memo = Memo.create(title = "제목", content = "")

        // 예외 없이 정상 실행돼야 함
        memo.removeLabel(LabelId(999L))

        assertThat(memo.labelIds).isEmpty()
    }

    @Test
    fun `replaceLabels - 기존 라벨을 새 목록으로 교체한다`() {
        val memo = Memo.create(title = "제목", content = "")
        memo.addLabel(LabelId(1L))
        memo.addLabel(LabelId(2L))

        memo.replaceLabels(setOf(LabelId(3L), LabelId(4L)))

        assertThat(memo.labelIds).containsExactlyInAnyOrder(LabelId(3L), LabelId(4L))
        assertThat(memo.labelIds).doesNotContain(LabelId(1L), LabelId(2L))
    }

    @Test
    fun `labelIds - 반환된 Set은 내부 상태의 복사본이다`() {
        val memo = Memo.create(title = "제목", content = "")
        memo.addLabel(LabelId(1L))
        memo.addLabel(LabelId(2L))

        // labelIds를 가져와 외부에서 임의로 수정
        @Suppress("UNCHECKED_CAST")
        val copy = memo.labelIds as MutableSet<LabelId>
        copy.add(LabelId(999L))

        // 외부 복사본 수정이 내부 상태에 영향을 주지 않는다
        assertThat(memo.labelIds).containsExactlyInAnyOrder(LabelId(1L), LabelId(2L))
        assertThat(memo.labelIds).doesNotContain(LabelId(999L))
    }
}
