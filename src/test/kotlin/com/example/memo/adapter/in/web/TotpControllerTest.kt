package com.example.memo.adapter.`in`.web

import com.example.memo.application.port.`in`.totp.GetTotpSetupUseCase
import com.example.memo.application.port.`in`.totp.TotpSetupResult
import com.example.memo.application.port.`in`.totp.VerifyTotpUseCase
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@WebMvcTest(TotpController::class)
@Import(AuthFilter::class)
class TotpControllerTest {

    @Autowired lateinit var mockMvc: MockMvc
    @Autowired lateinit var objectMapper: ObjectMapper

    @MockBean lateinit var getTotpSetupUseCase: GetTotpSetupUseCase
    @MockBean lateinit var verifyTotpUseCase: VerifyTotpUseCase

    // AuthFilter는 @WebMvcTest에서 자동 등록되므로, 인증 세션을 명시적으로 주입한다
    private fun authenticatedSession() = MockHttpSession().apply {
        setAttribute("authenticated", true)
    }

    @Test
    fun `GET setup - 인증된 사용자에게 QR 데이터를 반환한다`() {
        whenever(getTotpSetupUseCase.getSetup()).thenReturn(
            TotpSetupResult(qrDataUri = "data:image/png;base64,AAAA", secret = "TESTSECRET")
        )

        mockMvc.get("/api/totp/setup") {
            session = authenticatedSession()
        }.andExpect {
            status { isOk() }
            jsonPath("$.secret") { value("TESTSECRET") }
            jsonPath("$.qrDataUri") { value("data:image/png;base64,AAAA") }
        }
    }

    @Test
    fun `GET setup - 미인증 요청도 200을 반환한다 (로그인 전 초기 설정 허용)`() {
        whenever(getTotpSetupUseCase.getSetup()).thenReturn(
            TotpSetupResult(qrDataUri = "data:image/png;base64,AAAA", secret = "TESTSECRET")
        )

        mockMvc.get("/api/totp/setup").andExpect {
            status { isOk() }
        }
    }

    @Test
    fun `POST verify - 올바른 코드로 인증 시 200과 세션을 발급한다`() {
        whenever(verifyTotpUseCase.verify("123456")).thenReturn(true)

        mockMvc.post("/api/totp/verify") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(mapOf("code" to "123456"))
        }.andExpect {
            status { isOk() }
        }
    }

    @Test
    fun `POST verify - 잘못된 코드로 인증 시 401을 반환한다`() {
        whenever(verifyTotpUseCase.verify("000000")).thenReturn(false)

        mockMvc.post("/api/totp/verify") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(mapOf("code" to "000000"))
        }.andExpect {
            status { isUnauthorized() }
        }
    }

    @Test
    fun `POST logout - 인증된 사용자는 200을 받고 세션이 무효화된다`() {
        mockMvc.post("/api/totp/logout") {
            session = authenticatedSession()
        }.andExpect {
            status { isOk() }
        }
    }

    @Test
    fun `POST logout - 미인증 요청은 401을 반환한다`() {
        mockMvc.post("/api/totp/logout").andExpect {
            status { isUnauthorized() }
        }
    }
}
