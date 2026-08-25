package com.example.memo.application.port.out.totp

interface SaveTotpSecretPort {
    fun save(secret: String)
}
