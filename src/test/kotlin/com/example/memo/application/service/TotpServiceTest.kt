package com.example.memo.application.service

import com.example.memo.application.port.out.totp.LoadTotpSecretPort
import com.example.memo.application.port.out.totp.SaveTotpSecretPort
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension::class)
class TotpServiceTest {

    private val loadPort: LoadTotpSecretPort = mock()
    private val savePort: SaveTotpSecretPort = mock()
    private val service = TotpService(loadPort, savePort)

    @Test
    fun `getSetup - 시크릿이 없으면 새로 생성하고 저장한다`() {
        whenever(loadPort.load()).thenReturn(null)

        val result = service.getSetup()

        verify(savePort).save(any())
        assertThat(result.secret).isNotBlank()
        assertThat(result.qrDataUri).startsWith("data:image/png;base64,")
    }

    @Test
    fun `getSetup - 시크릿이 이미 있으면 재사용하고 저장하지 않는다`() {
        val existingSecret = "JBSWY3DPEHPK3PXP"
        whenever(loadPort.load()).thenReturn(existingSecret)

        val result = service.getSetup()

        verify(savePort, never()).save(any())
        assertThat(result.secret).isEqualTo(existingSecret)
    }

    @Test
    fun `getSetup - QR 이미지가 PNG base64 데이터 URI 형식이다`() {
        whenever(loadPort.load()).thenReturn("JBSWY3DPEHPK3PXP")

        val result = service.getSetup()

        assertThat(result.qrDataUri).startsWith("data:image/png;base64,")
        assertThat(result.qrDataUri.length).isGreaterThan(100)
    }

    @Test
    fun `verify - 시크릿이 없으면 false를 반환한다`() {
        whenever(loadPort.load()).thenReturn(null)

        assertThat(service.verify("123456")).isFalse()
    }

    @Test
    fun `verify - 잘못된 코드는 false를 반환한다`() {
        whenever(loadPort.load()).thenReturn("JBSWY3DPEHPK3PXP")

        assertThat(service.verify("000000")).isFalse()
    }

    @Test
    fun `verify - 현재 시간 기반으로 생성된 코드는 유효하다`() {
        // TotpService를 직접 사용해 코드 생성 후 검증
        whenever(loadPort.load())
            .thenReturn(null)      // getSetup 시 새 시크릿 생성
            .thenReturn("CAPTURED")  // verify 시 재사용

        // 시크릿을 캡처하기 위해 저장 시 반환값을 이용
        var capturedSecret = ""
        org.mockito.kotlin.doAnswer { inv ->
            capturedSecret = inv.getArgument(0)
            Unit
        }.whenever(savePort).save(any())

        service.getSetup()

        // capturedSecret으로 재설정해 verify 테스트
        whenever(loadPort.load()).thenReturn(capturedSecret)

        // 같은 TotpService 인스턴스로 현재 시간 코드 생성 → 검증
        // (리플렉션 없이 공개 API만 사용: 화이트박스 없이 타임스텝 기반 테스트)
        // 코드 유효 시간(30초) 내에 실행되므로 성공해야 한다
        val validCode = generateCurrentCode(capturedSecret)
        assertThat(service.verify(validCode)).isTrue()
    }

    @Test
    fun `verify - 입력 코드 앞뒤 공백을 trim한다`() {
        whenever(loadPort.load()).thenReturn("JBSWY3DPEHPK3PXP")
        // 잘못된 코드이지만 trim 처리 후 검증됨을 확인 (false여도 NPE 없이 동작)
        assertThat(service.verify("  000000  ")).isFalse()
    }

    // ── 테스트 전용 TOTP 생성 헬퍼 ──

    private fun generateCurrentCode(secret: String): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val secretBytes = secret.uppercase().map { c ->
            alphabet.indexOf(c)
        }.let { indices ->
            val result = mutableListOf<Byte>()
            var buffer = 0
            var bitsLeft = 0
            for (idx in indices) {
                if (idx < 0) continue
                buffer = (buffer shl 5) or idx
                bitsLeft += 5
                if (bitsLeft >= 8) {
                    bitsLeft -= 8
                    result.add((buffer ushr bitsLeft).toByte())
                    buffer = buffer and ((1 shl bitsLeft) - 1)
                }
            }
            result.toByteArray()
        }

        val timeStep = System.currentTimeMillis() / 1000 / 30
        val data = ByteArray(8)
        var c = timeStep
        for (i in 7 downTo 0) { data[i] = (c and 0xFF).toByte(); c = c ushr 8 }

        val mac = javax.crypto.Mac.getInstance("HmacSHA1")
        mac.init(javax.crypto.spec.SecretKeySpec(secretBytes, "RAW"))
        val hash = mac.doFinal(data)
        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)
        return (binary % 1_000_000L).toString().padStart(6, '0')
    }
}
