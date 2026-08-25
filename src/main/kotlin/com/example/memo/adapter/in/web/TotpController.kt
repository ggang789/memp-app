package com.example.memo.adapter.`in`.web

import com.example.memo.application.port.`in`.totp.GetTotpSetupUseCase
import com.example.memo.application.port.`in`.totp.TotpSetupResult
import com.example.memo.application.port.`in`.totp.VerifyTotpUseCase
import jakarta.servlet.http.HttpSession
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/totp")
class TotpController(
    private val getTotpSetupUseCase: GetTotpSetupUseCase,
    private val verifyTotpUseCase: VerifyTotpUseCase,
) {

    @GetMapping("/setup")
    fun setup(): TotpSetupResult = getTotpSetupUseCase.getSetup()

    @PostMapping("/verify")
    fun verify(@RequestBody body: VerifyRequest, session: HttpSession): ResponseEntity<Void> {
        if (!verifyTotpUseCase.verify(body.code)) {
            return ResponseEntity.status(401).build()
        }
        session.setAttribute("authenticated", true)
        return ResponseEntity.ok().build()
    }

    @PostMapping("/logout")
    fun logout(session: HttpSession): ResponseEntity<Void> {
        session.invalidate()
        return ResponseEntity.ok().build()
    }

    data class VerifyRequest(val code: String)
}
