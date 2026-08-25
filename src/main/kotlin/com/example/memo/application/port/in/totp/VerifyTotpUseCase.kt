package com.example.memo.application.port.`in`.totp

interface VerifyTotpUseCase {
    fun verify(code: String): Boolean
}
