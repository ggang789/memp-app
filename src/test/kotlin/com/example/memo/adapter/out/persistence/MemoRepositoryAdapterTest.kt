package com.example.memo.adapter.out.persistence

import com.example.memo.domain.model.Label
import com.example.memo.domain.model.Memo
import com.example.memo.domain.model.vo.LabelId
import com.example.memo.domain.model.vo.MemoColor
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest

@DataJpaTest
class MemoRepositoryAdapterTest {

    @Autowired lateinit var memoJpaRepository: MemoJpaRepository
    @Autowired lateinit var labelJpaRepository: LabelJpaRepository

    private lateinit var memoAdapter: MemoRepositoryAdapter
    private lateinit var labelAdapter: LabelRepositoryAdapter

    @BeforeEach
    fun setUp() {
        memoAdapter = MemoRepositoryAdapter(memoJpaRepository, labelJpaRepository)
        labelAdapter = LabelRepositoryAdapter(labelJpaRepository)
    }

    // ── save() ───────────────────────────────────────────────────────────────

    @Test
    fun `save - 새 메모를 저장하고 ID가 부여된다`() {
        val memo = Memo.create(title = "테스트 메모", content = "내용", color = MemoColor.YELLOW)

        val saved = memoAdapter.save(memo)

        assertThat(saved.id).isNotNull()
        assertThat(saved.title).isEqualTo("테스트 메모")
        assertThat(saved.color).isEqualTo(MemoColor.YELLOW)
    }

    @Test
    fun `save - 라벨이 연결된 메모를 저장한다`() {
        val label = labelAdapter.save(Label.create("업무"))
        val memo = Memo.create(title = "업무 메모", content = "")
        memo.addLabel(LabelId(label.id!!.value))

        val saved = memoAdapter.save(memo)

        assertThat(saved.labelIds).containsExactly(LabelId(label.id!!.value))
    }

    @Test
    fun `save - 기존 메모를 수정한다`() {
        val memo = Memo.create(title = "원래 제목", content = "원래 내용")
        val saved = memoAdapter.save(memo)

        saved.update(title = "새 제목", content = "새 내용", color = MemoColor.RED)
        val updated = memoAdapter.save(saved)

        assertThat(updated.title).isEqualTo("새 제목")
        assertThat(updated.color).isEqualTo(MemoColor.RED)
        assertThat(updated.id?.value).isEqualTo(saved.id?.value)
    }

    @Test
    fun `save - 메모 라벨 목록을 교체한다`() {
        val label1 = labelAdapter.save(Label.create("업무"))
        val label2 = labelAdapter.save(Label.create("개인"))
        val memo = Memo.create(title = "메모", content = "")
        memo.addLabel(LabelId(label1.id!!.value))
        val saved = memoAdapter.save(memo)

        saved.replaceLabels(setOf(LabelId(label2.id!!.value)))
        val updated = memoAdapter.save(saved)

        assertThat(updated.labelIds).containsExactly(LabelId(label2.id!!.value))
        assertThat(updated.labelIds).doesNotContain(LabelId(label1.id!!.value))
    }

    // ── findById() ───────────────────────────────────────────────────────────

    @Test
    fun `findById - 저장된 메모를 ID로 조회한다`() {
        val saved = memoAdapter.save(Memo.create(title = "조회 메모", content = "내용"))

        val found = memoAdapter.findById(saved.id!!.value)

        assertThat(found).isNotNull()
        assertThat(found?.title).isEqualTo("조회 메모")
    }

    @Test
    fun `findById - 존재하지 않는 ID는 null을 반환한다`() {
        val found = memoAdapter.findById(99999L)

        assertThat(found).isNull()
    }

    // ── findAll() ────────────────────────────────────────────────────────────

    @Test
    fun `findAll - 저장된 모든 메모를 반환한다`() {
        memoAdapter.save(Memo.create(title = "메모1", content = ""))
        memoAdapter.save(Memo.create(title = "메모2", content = ""))

        val all = memoAdapter.findAll()

        assertThat(all).hasSize(2)
        assertThat(all.map { it.title }).containsExactlyInAnyOrder("메모1", "메모2")
    }

    @Test
    fun `findAll - 라벨 정보도 함께 반환한다`() {
        val label = labelAdapter.save(Label.create("중요"))
        val memo = Memo.create(title = "중요 메모", content = "")
        memo.addLabel(LabelId(label.id!!.value))
        memoAdapter.save(memo)

        val all = memoAdapter.findAll()

        assertThat(all[0].labelIds).containsExactly(LabelId(label.id!!.value))
    }

    // ── search() ─────────────────────────────────────────────────────────────

    @Test
    fun `search - 제목에 키워드가 포함된 메모를 찾는다`() {
        memoAdapter.save(Memo.create(title = "업무 보고서", content = "내용"))
        memoAdapter.save(Memo.create(title = "개인 일기", content = "내용"))

        val result = memoAdapter.search("업무")

        assertThat(result).hasSize(1)
        assertThat(result[0].title).isEqualTo("업무 보고서")
    }

    @Test
    fun `search - 내용에 키워드가 포함된 메모를 찾는다`() {
        memoAdapter.save(Memo.create(title = "메모", content = "Spring Boot 학습"))
        memoAdapter.save(Memo.create(title = "메모", content = "React 학습"))

        val result = memoAdapter.search("Spring")

        assertThat(result).hasSize(1)
        assertThat(result[0].content).isEqualTo("Spring Boot 학습")
    }

    @Test
    fun `search - 라벨 이름으로 메모를 찾는다`() {
        val label = labelAdapter.save(Label.create("중요"))
        val memo = Memo.create(title = "일반 메모", content = "내용")
        memo.addLabel(LabelId(label.id!!.value))
        memoAdapter.save(memo)
        memoAdapter.save(Memo.create(title = "다른 메모", content = "다른 내용"))

        val result = memoAdapter.search("중요")

        assertThat(result).hasSize(1)
        assertThat(result[0].title).isEqualTo("일반 메모")
    }

    @Test
    fun `search - 대소문자를 구분하지 않는다`() {
        memoAdapter.save(Memo.create(title = "Spring Boot 메모", content = ""))

        val result = memoAdapter.search("spring")

        assertThat(result).hasSize(1)
    }

    @Test
    fun `search - 일치하는 메모가 없으면 빈 목록을 반환한다`() {
        memoAdapter.save(Memo.create(title = "메모", content = "내용"))

        val result = memoAdapter.search("없는키워드")

        assertThat(result).isEmpty()
    }

    // ── delete() ─────────────────────────────────────────────────────────────

    @Test
    fun `delete - 메모를 삭제하면 조회되지 않는다`() {
        val saved = memoAdapter.save(Memo.create(title = "삭제 대상", content = ""))

        memoAdapter.delete(saved.id!!.value)

        assertThat(memoAdapter.findById(saved.id!!.value)).isNull()
    }
}
