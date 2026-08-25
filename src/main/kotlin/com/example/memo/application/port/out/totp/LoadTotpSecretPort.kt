package com.example.memo.application.port.out.totp

interface LoadTotpSecretPort {
    fun load(): String?
}
