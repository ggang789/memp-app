package com.example.memo.adapter.out.file

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.lang.reflect.Field
import java.nio.file.Files
import java.nio.file.Path

class TotpSecretFileAdapterTest {

    private lateinit var tempFile: Path
    private lateinit var adapter: TotpSecretFileAdapter

    @BeforeEach
    fun setUp() {
        tempFile = Files.createTempFile("totp-test", ".secret")
        Files.deleteIfExists(tempFile) // 파일 없는 상태로 시작

        adapter = TotpSecretFileAdapter()
        // 테스트용 임시 경로로 교체
        val field: Field = TotpSecretFileAdapter::class.java.getDeclaredField("secretPath")
        field.isAccessible = true
        field.set(adapter, tempFile)
    }

    @AfterEach
    fun tearDown() {
        Files.deleteIfExists(tempFile)
    }

    @Test
    fun `load - 파일이 없으면 null을 반환한다`() {
        assertThat(adapter.load()).isNull()
    }

    @Test
    fun `save - 시크릿을 파일에 저장한다`() {
        adapter.save("TESTSECRET123")

        assertThat(Files.exists(tempFile)).isTrue()
        assertThat(Files.readString(tempFile).trim()).isEqualTo("TESTSECRET123")
    }

    @Test
    fun `load - 저장된 시크릿을 그대로 반환한다`() {
        adapter.save("JBSWY3DPEHPK3PXP")

        assertThat(adapter.load()).isEqualTo("JBSWY3DPEHPK3PXP")
    }

    @Test
    fun `load - 파일에 공백만 있으면 null을 반환한다`() {
        Files.writeString(tempFile, "   \n  ")

        assertThat(adapter.load()).isNull()
    }

    @Test
    fun `save - 덮어쓰기가 정상 동작한다`() {
        adapter.save("FIRST")
        adapter.save("SECOND")

        assertThat(adapter.load()).isEqualTo("SECOND")
    }
}
