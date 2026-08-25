package com.example.memo.adapter.out.file

import com.example.memo.application.port.out.totp.LoadTotpSecretPort
import com.example.memo.application.port.out.totp.SaveTotpSecretPort
import org.springframework.stereotype.Component
import java.nio.file.Files
import java.nio.file.Paths

@Component
class TotpSecretFileAdapter : LoadTotpSecretPort, SaveTotpSecretPort {

    private val secretPath = Paths.get("totp.secret")

    override fun load(): String? {
        if (!Files.exists(secretPath)) return null
        return Files.readString(secretPath).trim().takeIf { it.isNotBlank() }
    }

    override fun save(secret: String) {
        Files.writeString(secretPath, secret)
    }
}
