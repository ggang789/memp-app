package com.example.memo.application.service

import com.example.memo.application.port.`in`.label.CreateLabelUseCase
import com.example.memo.application.port.`in`.label.UpdateLabelUseCase
import com.example.memo.application.port.out.label.LoadLabelPort
import com.example.memo.application.port.out.label.SaveLabelPort
import com.example.memo.domain.exception.LabelNotFoundException
import com.example.memo.domain.model.Label
import com.example.memo.domain.model.vo.LabelId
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

@ExtendWith(MockitoExtension::class)
class LabelServiceTest {

    @Mock lateinit var loadLabelPort: LoadLabelPort
    @Mock lateinit var saveLabelPort: SaveLabelPort

    private lateinit var labelService: LabelService

    @BeforeEach
    fun setUp() {
        labelService = LabelService(loadLabelPort, saveLabelPort)
    }

    // ── create() ─────────────────────────────────────────────────────────────

    @Test
    fun `create - 새 라벨을 생성하고 저장한다`() {
        whenever(loadLabelPort.existsByName("업무")).thenReturn(false)
        val saved = buildLabel(1L, "업무")
        whenever(saveLabelPort.save(any())).thenReturn(saved)

        val result = labelService.create(CreateLabelUseCase.Command("업무"))

        assertThat(result.name).isEqualTo("업무")
        verify(saveLabelPort).save(any())
    }

    @Test
    fun `create - 중복 이름이면 IllegalArgumentException이 발생한다`() {
        whenever(loadLabelPort.existsByName("업무")).thenReturn(true)

        assertThatThrownBy { labelService.create(CreateLabelUseCase.Command("업무")) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("업무")
    }

    // ── update() ─────────────────────────────────────────────────────────────

    @Test
    fun `update - 라벨 이름을 변경한다`() {
        val label = buildLabel(1L, "원래 이름")
        whenever(loadLabelPort.findById(1L)).thenReturn(label)
        whenever(saveLabelPort.save(any())).thenReturn(label)

        labelService.update(UpdateLabelUseCase.Command(1L, "새 이름"))

        assertThat(label.name).isEqualTo("새 이름")
        verify(saveLabelPort).save(any())
    }

    @Test
    fun `update - 존재하지 않는 라벨을 수정하면 LabelNotFoundException이 발생한다`() {
        whenever(loadLabelPort.findById(999L)).thenReturn(null)

        assertThatThrownBy { labelService.update(UpdateLabelUseCase.Command(999L, "이름")) }
            .isInstanceOf(LabelNotFoundException::class.java)
    }

    // ── delete() ─────────────────────────────────────────────────────────────

    @Test
    fun `delete - 라벨을 삭제한다`() {
        whenever(loadLabelPort.findById(1L)).thenReturn(buildLabel(1L, "업무"))

        labelService.delete(1L)

        verify(saveLabelPort).delete(1L)
    }

    @Test
    fun `delete - 존재하지 않는 라벨을 삭제하면 LabelNotFoundException이 발생한다`() {
        whenever(loadLabelPort.findById(999L)).thenReturn(null)

        assertThatThrownBy { labelService.delete(999L) }
            .isInstanceOf(LabelNotFoundException::class.java)
    }

    // ── getById() ────────────────────────────────────────────────────────────

    @Test
    fun `getById - ID로 라벨을 조회한다`() {
        val label = buildLabel(1L, "개인")
        whenever(loadLabelPort.findById(1L)).thenReturn(label)

        val result = labelService.getById(1L)

        assertThat(result.name).isEqualTo("개인")
    }

    @Test
    fun `getById - 존재하지 않으면 LabelNotFoundException이 발생한다`() {
        whenever(loadLabelPort.findById(999L)).thenReturn(null)

        assertThatThrownBy { labelService.getById(999L) }
            .isInstanceOf(LabelNotFoundException::class.java)
    }

    // ── getAll() ─────────────────────────────────────────────────────────────

    @Test
    fun `getAll - 전체 라벨 목록을 반환한다`() {
        whenever(loadLabelPort.findAll()).thenReturn(listOf(buildLabel(1L, "업무"), buildLabel(2L, "개인")))

        val result = labelService.getAll()

        assertThat(result).hasSize(2)
        assertThat(result.map { it.name }).containsExactlyInAnyOrder("업무", "개인")
    }

    // ── 헬퍼 ────────────────────────────────────────────────────────────────

    private fun buildLabel(id: Long, name: String): Label =
        Label.restore(id = LabelId(id), name = name)
}
