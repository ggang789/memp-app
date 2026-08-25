package com.example.memo.application.service

import com.example.memo.application.port.`in`.memo.CreateMemoUseCase
import com.example.memo.application.port.`in`.memo.UpdateMemoUseCase
import com.example.memo.application.port.out.label.LoadLabelPort
import com.example.memo.application.port.out.memo.LoadMemoPort
import com.example.memo.application.port.out.memo.SaveMemoPort
import com.example.memo.domain.exception.LabelNotFoundException
import com.example.memo.domain.exception.MemoNotFoundException
import com.example.memo.domain.model.Label
import com.example.memo.domain.model.Memo
import com.example.memo.domain.model.vo.LabelId
import com.example.memo.domain.model.vo.MemoColor
import com.example.memo.domain.model.vo.MemoId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDateTime

@ExtendWith(MockitoExtension::class)
class MemoServiceTest {

    @Mock lateinit var loadMemoPort: LoadMemoPort
    @Mock lateinit var saveMemoPort: SaveMemoPort
    @Mock lateinit var loadLabelPort: LoadLabelPort

    private lateinit var memoService: MemoService

    @BeforeEach
    fun setUp() {
        memoService = MemoService(loadMemoPort, saveMemoPort, loadLabelPort)
    }

    // ── create() ─────────────────────────────────────────────────────────────

    @Test
    fun `create - 메모를 생성하고 저장한다`() {
        val command = CreateMemoUseCase.Command(
            title = "제목",
            content = "내용",
            colorHex = "#ffffff",
            labelIds = emptySet(),
        )
        val savedMemo = buildMemo(id = 1L, title = "제목")
        whenever(saveMemoPort.save(any())).thenReturn(savedMemo)

        val result = memoService.create(command)

        assertThat(result.title).isEqualTo("제목")
        verify(saveMemoPort).save(any())
    }

    @Test
    fun `create - 라벨 ID가 유효하면 메모에 연결한다`() {
        val label = buildLabel(id = 1L, name = "업무")
        whenever(loadLabelPort.findByIds(setOf(1L))).thenReturn(listOf(label))
        val savedMemo = buildMemo(id = 1L)
        whenever(saveMemoPort.save(any())).thenReturn(savedMemo)

        val command = CreateMemoUseCase.Command(
            title = "제목",
            content = "내용",
            colorHex = "#ffffff",
            labelIds = setOf(1L),
        )
        memoService.create(command)

        verify(loadLabelPort).findByIds(setOf(1L))
        verify(saveMemoPort).save(any())
    }

    @Test
    fun `create - 존재하지 않는 라벨 ID를 사용하면 LabelNotFoundException이 발생한다`() {
        whenever(loadLabelPort.findByIds(setOf(999L))).thenReturn(emptyList())

        val command = CreateMemoUseCase.Command(
            title = "제목",
            content = "내용",
            colorHex = "#ffffff",
            labelIds = setOf(999L),
        )

        assertThatThrownBy { memoService.create(command) }
            .isInstanceOf(LabelNotFoundException::class.java)
    }

    // ── update() ─────────────────────────────────────────────────────────────

    @Test
    fun `update - 기존 메모를 수정한다`() {
        val existingMemo = buildMemo(id = 1L, title = "원래 제목")
        whenever(loadMemoPort.findById(1L)).thenReturn(existingMemo)
        whenever(saveMemoPort.save(any())).thenReturn(existingMemo)

        val command = UpdateMemoUseCase.Command(
            id = 1L,
            title = "새 제목",
            content = "새 내용",
            colorHex = "#fff475",
            pinned = true,
            archived = false,
            labelIds = emptySet(),
        )
        memoService.update(command)

        verify(saveMemoPort).save(any())
        assertThat(existingMemo.title).isEqualTo("새 제목")
        assertThat(existingMemo.pinned).isTrue()
    }

    @Test
    fun `update - 존재하지 않는 메모를 수정하면 MemoNotFoundException이 발생한다`() {
        whenever(loadMemoPort.findById(999L)).thenReturn(null)

        val command = UpdateMemoUseCase.Command(
            id = 999L, title = "제목", content = "내용",
            colorHex = "#ffffff", pinned = false, archived = false, labelIds = emptySet(),
        )

        assertThatThrownBy { memoService.update(command) }
            .isInstanceOf(MemoNotFoundException::class.java)
    }

    @Test
    fun `update - archived=true이면 pinned가 false가 된다 (비즈니스 규칙)`() {
        val memo = buildMemo(id = 1L)
        memo.pin()
        whenever(loadMemoPort.findById(1L)).thenReturn(memo)
        whenever(saveMemoPort.save(any())).thenReturn(memo)

        val command = UpdateMemoUseCase.Command(
            id = 1L, title = "제목", content = "내용",
            colorHex = "#ffffff", pinned = true, archived = true, labelIds = emptySet(),
        )
        memoService.update(command)

        // archive()가 호출되면 도메인 규칙에 의해 pinned가 false가 됨
        assertThat(memo.archived).isTrue()
        assertThat(memo.pinned).isFalse()
    }

    // ── delete() ─────────────────────────────────────────────────────────────

    @Test
    fun `delete - 메모를 삭제한다`() {
        val memo = buildMemo(id = 1L)
        whenever(loadMemoPort.findById(1L)).thenReturn(memo)

        memoService.delete(1L)

        verify(saveMemoPort).delete(1L)
    }

    @Test
    fun `delete - 존재하지 않는 메모를 삭제하면 MemoNotFoundException이 발생한다`() {
        whenever(loadMemoPort.findById(999L)).thenReturn(null)

        assertThatThrownBy { memoService.delete(999L) }
            .isInstanceOf(MemoNotFoundException::class.java)
    }

    // ── getById() ────────────────────────────────────────────────────────────

    @Test
    fun `getById - 메모를 ID로 조회한다`() {
        val memo = buildMemo(id = 1L, title = "조회 메모")
        whenever(loadMemoPort.findById(1L)).thenReturn(memo)

        val result = memoService.getById(1L)

        assertThat(result.title).isEqualTo("조회 메모")
    }

    @Test
    fun `getById - 존재하지 않으면 MemoNotFoundException이 발생한다`() {
        whenever(loadMemoPort.findById(999L)).thenReturn(null)

        assertThatThrownBy { memoService.getById(999L) }
            .isInstanceOf(MemoNotFoundException::class.java)
    }

    // ── getAll() ─────────────────────────────────────────────────────────────

    @Test
    fun `getAll - 전체 메모 목록을 반환한다`() {
        val memos = listOf(buildMemo(1L), buildMemo(2L))
        whenever(loadMemoPort.findAll()).thenReturn(memos)

        val result = memoService.getAll()

        assertThat(result).hasSize(2)
    }

    // ── search() ─────────────────────────────────────────────────────────────

    @Test
    fun `search - 키워드로 메모를 검색한다`() {
        val memos = listOf(buildMemo(1L, title = "업무 메모"))
        whenever(loadMemoPort.search("업무")).thenReturn(memos)

        val result = memoService.search("업무")

        assertThat(result).hasSize(1)
        assertThat(result[0].title).isEqualTo("업무 메모")
    }

    // ── 테스트 픽스처 헬퍼 ─────────────────────────────────────────────────────

    private fun buildMemo(id: Long, title: String = "제목"): Memo =
        Memo.restore(
            id = MemoId(id),
            title = title,
            content = "내용",
            color = MemoColor.DEFAULT,
            pinned = false,
            archived = false,
            labelIds = emptySet(),
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
        )

    private fun buildLabel(id: Long, name: String): Label =
        Label.restore(id = LabelId(id), name = name)
}
