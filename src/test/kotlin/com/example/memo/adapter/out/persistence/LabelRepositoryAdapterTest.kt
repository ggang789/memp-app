package com.example.memo.adapter.out.persistence

import com.example.memo.domain.model.Label
import com.example.memo.domain.model.vo.LabelId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest

@DataJpaTest
class LabelRepositoryAdapterTest {

    @Autowired
    lateinit var jpaRepository: LabelJpaRepository

    private lateinit var adapter: LabelRepositoryAdapter

    @BeforeEach
    fun setUp() {
        adapter = LabelRepositoryAdapter(jpaRepository)
    }

    // ── save() ───────────────────────────────────────────────────────────────

    @Test
    fun `save - 새 라벨을 저장하고 ID가 부여된다`() {
        val label = Label.create("업무")

        val saved = adapter.save(label)

        assertThat(saved.id).isNotNull()
        assertThat(saved.name).isEqualTo("업무")
    }

    @Test
    fun `save - 기존 라벨 이름을 수정한다`() {
        val label = Label.create("원래 이름")
        val saved = adapter.save(label)

        saved.rename("새 이름")
        val updated = adapter.save(saved)

        assertThat(updated.name).isEqualTo("새 이름")
        assertThat(updated.id?.value).isEqualTo(saved.id?.value)
    }

    // ── findById() ───────────────────────────────────────────────────────────

    @Test
    fun `findById - 저장된 라벨을 ID로 조회한다`() {
        val saved = adapter.save(Label.create("개인"))

        val found = adapter.findById(saved.id!!.value)

        assertThat(found).isNotNull()
        assertThat(found?.name).isEqualTo("개인")
    }

    @Test
    fun `findById - 존재하지 않는 ID는 null을 반환한다`() {
        val found = adapter.findById(99999L)

        assertThat(found).isNull()
    }

    // ── findAll() ────────────────────────────────────────────────────────────

    @Test
    fun `findAll - 저장된 모든 라벨을 반환한다`() {
        adapter.save(Label.create("업무"))
        adapter.save(Label.create("개인"))
        adapter.save(Label.create("아이디어"))

        val all = adapter.findAll()

        assertThat(all).hasSize(3)
        assertThat(all.map { it.name }).containsExactlyInAnyOrder("업무", "개인", "아이디어")
    }

    // ── findByIds() ──────────────────────────────────────────────────────────

    @Test
    fun `findByIds - ID 집합에 해당하는 라벨만 반환한다`() {
        val label1 = adapter.save(Label.create("업무"))
        val label2 = adapter.save(Label.create("개인"))
        adapter.save(Label.create("아이디어"))

        val found = adapter.findByIds(setOf(label1.id!!.value, label2.id!!.value))

        assertThat(found).hasSize(2)
        assertThat(found.map { it.name }).containsExactlyInAnyOrder("업무", "개인")
    }

    @Test
    fun `findByIds - 빈 집합이면 빈 목록을 반환한다`() {
        val found = adapter.findByIds(emptySet())

        assertThat(found).isEmpty()
    }

    // ── existsByName() ───────────────────────────────────────────────────────

    @Test
    fun `existsByName - 존재하는 이름이면 true를 반환한다`() {
        adapter.save(Label.create("업무"))

        assertThat(adapter.existsByName("업무")).isTrue()
    }

    @Test
    fun `existsByName - 존재하지 않는 이름이면 false를 반환한다`() {
        assertThat(adapter.existsByName("없는라벨")).isFalse()
    }

    // ── delete() ─────────────────────────────────────────────────────────────

    @Test
    fun `delete - 라벨을 삭제하면 조회되지 않는다`() {
        val saved = adapter.save(Label.create("삭제대상"))

        adapter.delete(saved.id!!.value)

        assertThat(adapter.findById(saved.id!!.value)).isNull()
    }
}
