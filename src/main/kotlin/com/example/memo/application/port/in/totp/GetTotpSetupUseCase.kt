package com.example.memo.application.port.`in`.totp

interface GetTotpSetupUseCase {
    fun getSetup(): TotpSetupResult
}

data class TotpSetupResult(
    val qrDataUri: String,
    val secret: String,
)
