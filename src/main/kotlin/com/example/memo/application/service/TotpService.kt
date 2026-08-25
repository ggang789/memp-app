package com.example.memo.application.service

import com.example.memo.application.port.`in`.totp.GetTotpSetupUseCase
import com.example.memo.application.port.`in`.totp.TotpSetupResult
import com.example.memo.application.port.`in`.totp.VerifyTotpUseCase
import com.example.memo.application.port.out.totp.LoadTotpSecretPort
import com.example.memo.application.port.out.totp.SaveTotpSecretPort
import com.google.zxing.BarcodeFormat
import com.google.zxing.client.j2se.MatrixToImageWriter
import com.google.zxing.qrcode.QRCodeWriter
import org.springframework.stereotype.Service
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

@Service
class TotpService(
    private val loadTotpSecretPort: LoadTotpSecretPort,
    private val saveTotpSecretPort: SaveTotpSecretPort,
) : GetTotpSetupUseCase, VerifyTotpUseCase {

    override fun getSetup(): TotpSetupResult {
        val secret = loadOrCreateSecret()
        val otpauthUri = buildOtpauthUri(secret)
        val qrDataUri = generateQrDataUri(otpauthUri)
        return TotpSetupResult(qrDataUri = qrDataUri, secret = secret)
    }

    override fun verify(code: String): Boolean {
        val secret = loadTotpSecretPort.load() ?: return false
        val secretBytes = decodeBase32(secret)
        val now = System.currentTimeMillis() / 1000

        // 앞뒤 1 스텝(30초)을 허용해 기기 시계 오차를 흡수한다
        return listOf(-1L, 0L, 1L).any { offset ->
            val timeStep = (now / 30) + offset
            generateHotp(secretBytes, timeStep) == code.trim()
        }
    }

    // ── TOTP 핵심 로직 (RFC 6238) ─────────────────────────────────────────────

    private fun generateHotp(secret: ByteArray, counter: Long, digits: Int = 6): String {
        val data = ByteArray(8)
        var c = counter
        for (i in 7 downTo 0) {
            data[i] = (c and 0xFF).toByte()
            c = c ushr 8
        }
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(secret, "RAW"))
        val hash = mac.doFinal(data)
        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)
        return (binary % 10.0.pow(digits.toDouble()).toLong()).toString().padStart(digits, '0')
    }

    // ── Secret 관리 ───────────────────────────────────────────────────────────

    private fun loadOrCreateSecret(): String =
        loadTotpSecretPort.load() ?: generateBase32Secret().also { saveTotpSecretPort.save(it) }

    private fun generateBase32Secret(): String {
        val bytes = ByteArray(20)
        SecureRandom().nextBytes(bytes)
        return encodeBase32(bytes)
    }

    // ── Base32 (RFC 4648) ─────────────────────────────────────────────────────

    private fun encodeBase32(bytes: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val sb = StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                bitsLeft -= 5
                sb.append(alphabet[(buffer ushr bitsLeft) and 0x1F])
            }
        }
        if (bitsLeft > 0) sb.append(alphabet[(buffer shl (5 - bitsLeft)) and 0x1F])
        return sb.toString()
    }

    private fun decodeBase32(encoded: String): ByteArray {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val result = mutableListOf<Byte>()
        var buffer = 0
        var bitsLeft = 0
        for (c in encoded.uppercase()) {
            if (c == '=') break
            val idx = alphabet.indexOf(c)
            if (idx < 0) continue
            buffer = (buffer shl 5) or idx
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                result.add((buffer ushr bitsLeft).toByte())
                buffer = buffer and ((1 shl bitsLeft) - 1)
            }
        }
        return result.toByteArray()
    }

    // ── QR 코드 ───────────────────────────────────────────────────────────────

    private fun buildOtpauthUri(secret: String): String {
        val issuer = URLEncoder.encode("MemoApp", StandardCharsets.UTF_8)
        val account = URLEncoder.encode("MemoApp:user", StandardCharsets.UTF_8)
        return "otpauth://totp/$account?secret=$secret&issuer=$issuer&algorithm=SHA1&digits=6&period=30"
    }

    private fun generateQrDataUri(content: String): String {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 256, 256)
        val out = ByteArrayOutputStream()
        MatrixToImageWriter.writeToStream(matrix, "PNG", out)
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray())
    }
}
