package com.example.memo.adapter.`in`.web

import com.example.memo.application.port.`in`.label.CreateLabelUseCase
import com.example.memo.application.port.`in`.label.DeleteLabelUseCase
import com.example.memo.application.port.`in`.label.GetLabelUseCase
import com.example.memo.application.port.`in`.label.UpdateLabelUseCase
import com.example.memo.domain.exception.LabelNotFoundException
import com.example.memo.domain.model.Label
import com.example.memo.domain.model.vo.LabelId
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

@WebMvcTest(LabelController::class)
class LabelControllerTest {

    @Autowired lateinit var mockMvc: MockMvc

    @MockBean lateinit var createLabelUseCase: CreateLabelUseCase
    @MockBean lateinit var updateLabelUseCase: UpdateLabelUseCase
    @MockBean lateinit var deleteLabelUseCase: DeleteLabelUseCase
    @MockBean lateinit var getLabelUseCase: GetLabelUseCase

    // ── GET /api/labels ───────────────────────────────────────────────────────

    @Test
    fun `GET api-labels - 전체 라벨 목록을 200으로 반환한다`() {
        whenever(getLabelUseCase.getAll()).thenReturn(
            listOf(buildLabel(1L, "업무"), buildLabel(2L, "개인"))
        )

        mockMvc.get("/api/labels")
            .andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(2) }
                jsonPath("$[0].name") { value("업무") }
                jsonPath("$[1].name") { value("개인") }
            }
    }

    @Test
    fun `GET api-labels - 라벨이 없으면 빈 배열을 반환한다`() {
        whenever(getLabelUseCase.getAll()).thenReturn(emptyList())

        mockMvc.get("/api/labels")
            .andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(0) }
            }
    }

    // ── GET /api/labels/{id} ──────────────────────────────────────────────────

    @Test
    fun `GET api-labels-id - 단건 라벨을 200으로 반환한다`() {
        whenever(getLabelUseCase.getById(1L)).thenReturn(buildLabel(1L, "업무"))

        mockMvc.get("/api/labels/1")
            .andExpect {
                status { isOk() }
                jsonPath("$.id") { value(1) }
                jsonPath("$.name") { value("업무") }
            }
    }

    @Test
    fun `GET api-labels-id - 존재하지 않으면 404를 반환한다`() {
        whenever(getLabelUseCase.getById(999L)).thenThrow(LabelNotFoundException(999L))

        mockMvc.get("/api/labels/999")
            .andExpect {
                status { isNotFound() }
            }
    }

    // ── POST /api/labels ──────────────────────────────────────────────────────

    @Test
    fun `POST api-labels - 라벨을 생성하고 201을 반환한다`() {
        whenever(createLabelUseCase.create(any())).thenReturn(buildLabel(1L, "신규"))

        mockMvc.post("/api/labels") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "신규"}"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.name") { value("신규") }
        }
    }

    @Test
    fun `POST api-labels - 빈 이름이면 400을 반환한다`() {
        mockMvc.post("/api/labels") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": ""}"""
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `POST api-labels - 공백만 있는 이름이면 400을 반환한다`() {
        mockMvc.post("/api/labels") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "   "}"""
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `POST api-labels - 51자 이름이면 400을 반환한다`() {
        val longName = "a".repeat(51)
        mockMvc.post("/api/labels") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "$longName"}"""
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `POST api-labels - 중복 이름이면 400을 반환한다`() {
        whenever(createLabelUseCase.create(any()))
            .thenThrow(IllegalArgumentException("Label 'already' already exists"))

        mockMvc.post("/api/labels") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "already"}"""
        }.andExpect {
            status { isBadRequest() }
        }
    }

    // ── PUT /api/labels/{id} ──────────────────────────────────────────────────

    @Test
    fun `PUT api-labels-id - 라벨 이름을 수정하고 200을 반환한다`() {
        whenever(updateLabelUseCase.update(any())).thenReturn(buildLabel(1L, "수정된이름"))

        mockMvc.put("/api/labels/1") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "수정된이름"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.name") { value("수정된이름") }
        }
    }

    @Test
    fun `PUT api-labels-id - 존재하지 않으면 404를 반환한다`() {
        whenever(updateLabelUseCase.update(any())).thenThrow(LabelNotFoundException(999L))

        mockMvc.put("/api/labels/999") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "이름"}"""
        }.andExpect {
            status { isNotFound() }
        }
    }

    // ── DELETE /api/labels/{id} ───────────────────────────────────────────────

    @Test
    fun `DELETE api-labels-id - 라벨을 삭제하고 204를 반환한다`() {
        mockMvc.delete("/api/labels/1")
            .andExpect {
                status { isNoContent() }
            }

        verify(deleteLabelUseCase).delete(1L)
    }

    @Test
    fun `DELETE api-labels-id - 존재하지 않으면 404를 반환한다`() {
        whenever(deleteLabelUseCase.delete(999L)).thenThrow(LabelNotFoundException(999L))

        mockMvc.delete("/api/labels/999")
            .andExpect {
                status { isNotFound() }
            }
    }

    // ── 헬퍼 ─────────────────────────────────────────────────────────────────

    private fun buildLabel(id: Long, name: String): Label =
        Label.restore(id = LabelId(id), name = name)
}
