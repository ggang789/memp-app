package com.example.memo.adapter.out.persistence

import com.example.memo.adapter.out.persistence.entity.LabelJpaEntity
import com.example.memo.adapter.out.persistence.entity.MemoJpaEntity
import com.example.memo.domain.model.Label
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest

/**
 * 메모에 라벨이 붙어 있을 때 라벨 삭제 시 FK 제약 위반이 발생하지 않는지 검증한다.
 * (memo_labels 중간 테이블 레코드를 먼저 삭제해야 한다.)
 */
@DataJpaTest
class LabelDeleteWithMemoTest {

    @Autowired lateinit var memoJpaRepository: MemoJpaRepository
    @Autowired lateinit var labelJpaRepository: LabelJpaRepository

    private lateinit var labelAdapter: LabelRepositoryAdapter

    @BeforeEach
    fun setUp() {
        labelAdapter = LabelRepositoryAdapter(labelJpaRepository)
    }

    @Test
    fun `delete - 메모에 붙어있는 라벨을 삭제해도 FK 위반이 발생하지 않는다`() {
        val labelEntity = labelJpaRepository.save(LabelJpaEntity(name = "업무"))
        val memoEntity = memoJpaRepository.save(
            MemoJpaEntity(title = "테스트 메모", content = "내용", color = "#ffffff")
        )
        memoEntity.labels.add(labelEntity)
        memoJpaRepository.save(memoEntity)

        labelAdapter.delete(labelEntity.id)

        assertThat(labelJpaRepository.findById(labelEntity.id)).isEmpty()
        val reloaded = memoJpaRepository.findById(memoEntity.id).get()
        assertThat(reloaded.labels).isEmpty()
    }

    @Test
    fun `delete - 여러 메모에 붙어있는 라벨을 한 번에 제거한다`() {
        val labelEntity = labelJpaRepository.save(LabelJpaEntity(name = "공통라벨"))
        repeat(3) { i ->
            val memo = memoJpaRepository.save(
                MemoJpaEntity(title = "메모$i", content = "", color = "#ffffff")
            )
            memo.labels.add(labelEntity)
            memoJpaRepository.save(memo)
        }

        labelAdapter.delete(labelEntity.id)

        assertThat(labelJpaRepository.findById(labelEntity.id)).isEmpty()
        val remaining = memoJpaRepository.findAllWithLabels()
        assertThat(remaining.flatMap { it.labels }).isEmpty()
    }
}