package com.example.memo.adapter.`in`.web

import com.example.memo.application.port.`in`.label.GetLabelUseCase
import com.example.memo.application.port.`in`.memo.CreateMemoUseCase
import com.example.memo.application.port.`in`.memo.DeleteMemoUseCase
import com.example.memo.application.port.`in`.memo.GetMemoUseCase
import com.example.memo.application.port.`in`.memo.UpdateMemoUseCase
import com.example.memo.domain.exception.MemoNotFoundException
import com.example.memo.domain.model.Memo
import com.example.memo.domain.model.vo.MemoColor
import com.example.memo.domain.model.vo.MemoId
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
import java.time.LocalDateTime

@WebMvcTest(MemoController::class)
class MemoControllerTest {

    @Autowired lateinit var mockMvc: MockMvc

    @MockBean lateinit var createMemoUseCase: CreateMemoUseCase
    @MockBean lateinit var updateMemoUseCase: UpdateMemoUseCase
    @MockBean lateinit var deleteMemoUseCase: DeleteMemoUseCase
    @MockBean lateinit var getMemoUseCase: GetMemoUseCase
    @MockBean lateinit var getLabelUseCase: GetLabelUseCase

    // ── GET /api/memos ────────────────────────────────────────────────────────

    @Test
    fun `GET api-memos - 전체 메모 목록을 200으로 반환한다`() {
        whenever(getMemoUseCase.getAll()).thenReturn(
            listOf(buildMemo(1L, "첫 번째 메모"), buildMemo(2L, "두 번째 메모"))
        )
        whenever(getLabelUseCase.getAll()).thenReturn(emptyList())

        mockMvc.get("/api/memos")
            .andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(2) }
                jsonPath("$[0].title") { value("첫 번째 메모") }
            }
    }

    @Test
    fun `GET api-memos - 검색 파라미터가 있으면 search를 호출한다`() {
        whenever(getMemoUseCase.search("업무")).thenReturn(listOf(buildMemo(1L, "업무 메모")))
        whenever(getLabelUseCase.getAll()).thenReturn(emptyList())

        mockMvc.get("/api/memos") {
            param("q", "업무")
        }.andExpect {
            status { isOk() }
            jsonPath("$[0].title") { value("업무 메모") }
        }

        verify(getMemoUseCase).search("업무")
    }

    @Test
    fun `GET api-memos - q 파라미터가 빈 문자열이면 전체 조회한다`() {
        whenever(getMemoUseCase.getAll()).thenReturn(emptyList())

        mockMvc.get("/api/memos") {
            param("q", "")
        }.andExpect {
            status { isOk() }
        }

        verify(getMemoUseCase).getAll()
    }

    // ── GET /api/memos/{id} ───────────────────────────────────────────────────

    @Test
    fun `GET api-memos-id - 단건 메모를 200으로 반환한다`() {
        whenever(getMemoUseCase.getById(1L)).thenReturn(buildMemo(1L, "테스트 메모"))
        whenever(getLabelUseCase.getAll()).thenReturn(emptyList())

        mockMvc.get("/api/memos/1")
            .andExpect {
                status { isOk() }
                jsonPath("$.id") { value(1) }
                jsonPath("$.title") { value("테스트 메모") }
            }
    }

    @Test
    fun `GET api-memos-id - 존재하지 않으면 404를 반환한다`() {
        whenever(getMemoUseCase.getById(999L)).thenThrow(MemoNotFoundException(999L))

        mockMvc.get("/api/memos/999")
            .andExpect {
                status { isNotFound() }
            }
    }

    // ── POST /api/memos ───────────────────────────────────────────────────────

    @Test
    fun `POST api-memos - 메모를 생성하고 201을 반환한다`() {
        whenever(createMemoUseCase.create(any())).thenReturn(buildMemo(1L, "새 메모"))
        whenever(getLabelUseCase.getAll()).thenReturn(emptyList())

        mockMvc.post("/api/memos") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"title": "새 메모", "content": "내용", "colorHex": "#ffffff", "labelIds": []}"""
        }.andExpect {
            status { isCreated() }
            jsonPath("$.title") { value("새 메모") }
        }
    }

    @Test
    fun `POST api-memos - 제목 없이도 생성된다 (기본값 활용)`() {
        whenever(createMemoUseCase.create(any())).thenReturn(buildMemo(1L, ""))
        whenever(getLabelUseCase.getAll()).thenReturn(emptyList())

        mockMvc.post("/api/memos") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"content": "내용만 있는 메모"}"""
        }.andExpect {
            status { isCreated() }
        }
    }

    @Test
    fun `POST api-memos - 제목이 201자 이상이면 400을 반환한다`() {
        val longTitle = "a".repeat(201)

        mockMvc.post("/api/memos") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"title": "$longTitle"}"""
        }.andExpect {
            status { isBadRequest() }
        }
    }

    // ── PUT /api/memos/{id} ───────────────────────────────────────────────────

    @Test
    fun `PUT api-memos-id - 메모를 수정하고 200을 반환한다`() {
        val updated = buildMemo(1L, "수정된 제목")
        whenever(updateMemoUseCase.update(any())).thenReturn(updated)
        whenever(getLabelUseCase.getAll()).thenReturn(emptyList())

        mockMvc.put("/api/memos/1") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"title": "수정된 제목", "content": "수정된 내용", "colorHex": "#ffffff", "pinned": false, "archived": false, "labelIds": []}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.title") { value("수정된 제목") }
        }
    }

    @Test
    fun `PUT api-memos-id - 존재하지 않으면 404를 반환한다`() {
        whenever(updateMemoUseCase.update(any())).thenThrow(MemoNotFoundException(999L))

        mockMvc.put("/api/memos/999") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"title": "제목", "content": "", "colorHex": "#ffffff", "pinned": false, "archived": false, "labelIds": []}"""
        }.andExpect {
            status { isNotFound() }
        }
    }

    // ── DELETE /api/memos/{id} ────────────────────────────────────────────────

    @Test
    fun `DELETE api-memos-id - 메모를 삭제하고 204를 반환한다`() {
        mockMvc.delete("/api/memos/1")
            .andExpect {
                status { isNoContent() }
            }

        verify(deleteMemoUseCase).delete(1L)
    }

    @Test
    fun `DELETE api-memos-id - 존재하지 않으면 404를 반환한다`() {
        whenever(deleteMemoUseCase.delete(999L)).thenThrow(MemoNotFoundException(999L))

        mockMvc.delete("/api/memos/999")
            .andExpect {
                status { isNotFound() }
            }
    }

    // ── 응답 구조 검증 ─────────────────────────────────────────────────────────

    @Test
    fun `GET api-memos-id - 응답에 필수 필드가 모두 포함된다`() {
        whenever(getMemoUseCase.getById(1L)).thenReturn(buildMemo(1L, "메모"))
        whenever(getLabelUseCase.getAll()).thenReturn(emptyList())

        mockMvc.get("/api/memos/1")
            .andExpect {
                status { isOk() }
                jsonPath("$.id") { exists() }
                jsonPath("$.title") { exists() }
                jsonPath("$.content") { exists() }
                jsonPath("$.colorHex") { exists() }
                jsonPath("$.pinned") { exists() }
                jsonPath("$.archived") { exists() }
                jsonPath("$.labels") { exists() }
                jsonPath("$.createdAt") { exists() }
                jsonPath("$.updatedAt") { exists() }
            }
    }

    // ── 헬퍼 ─────────────────────────────────────────────────────────────────

    private fun buildMemo(id: Long, title: String): Memo =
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
}
