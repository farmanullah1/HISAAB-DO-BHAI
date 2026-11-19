package com.example.core

import com.example.core.backup.BackupCrypto
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoTest {

    @Test
    fun roundTrip_validPassphrase_decryptsOriginalData() {
        val originalText = "Hisaab Do Bhai Offline Ledger Data 2026 - Paisa Arithmetic Verified"
        val originalBytes = originalText.toByteArray(Charsets.UTF_8)
        val passphrase = "SecretPassword123!".toCharArray()

        val encrypted = BackupCrypto.encrypt(originalBytes, passphrase)

        // Check minimum size: Magic(4) + Version(1) + Iterations(4) + Salt(16) + IV(12) + Tag(16) = 53 bytes
        assertTrue("Encrypted payload must be at least 53 bytes", encrypted.size >= 53 + originalBytes.size)

        // Check magic bytes HSBK
        assertEquals('H'.code.toByte(), encrypted[0])
        assertEquals('S'.code.toByte(), encrypted[1])
        assertEquals('B'.code.toByte(), encrypted[2])
        assertEquals('K'.code.toByte(), encrypted[3])

        val decrypted = BackupCrypto.decrypt(encrypted, passphrase)
        assertArrayEquals(originalBytes, decrypted)
        assertEquals(originalText, String(decrypted, Charsets.UTF_8))
    }

    @Test
    fun decrypt_wrongPassphrase_throwsBackupException() {
        val originalBytes = "Important financial records".toByteArray(Charsets.UTF_8)
        val correctPass = "CorrectPassphrase".toCharArray()
        val wrongPass = "WrongPassphrase".toCharArray()

        val encrypted = BackupCrypto.encrypt(originalBytes, correctPass)

        val exception = assertThrows(BackupCrypto.BackupException::class.java) {
            BackupCrypto.decrypt(encrypted, wrongPass)
        }
        assertTrue(
            "Exception message should mention passphrase or authentication tag failure",
            exception.message?.contains("passphrase", ignoreCase = true) == true ||
                exception.message?.contains("corrupt", ignoreCase = true) == true
        )
    }

    @Test
    fun decrypt_tamperedCiphertext_throwsBackupException() {
        val originalBytes = "Uncompromised transaction records".toByteArray(Charsets.UTF_8)
        val pass = "Password#456".toCharArray()

        val encrypted = BackupCrypto.encrypt(originalBytes, pass)

        // Flip a byte in the ciphertext payload
        val tampered = encrypted.copyOf()
        tampered[tampered.size - 5] = (tampered[tampered.size - 5].toInt() xor 0x01).toByte()

        assertThrows(BackupCrypto.BackupException::class.java) {
            BackupCrypto.decrypt(tampered, pass)
        }
    }

    @Test
    fun decrypt_tamperedHeader_throwsBackupException() {
        val originalBytes = "Header integrity test".toByteArray(Charsets.UTF_8)
        val pass = "Password#456".toCharArray()

        val encrypted = BackupCrypto.encrypt(originalBytes, pass)

        // Tamper with salt in header (bytes 9..24)
        val tampered = encrypted.copyOf()
        tampered[12] = (tampered[12].toInt() xor 0xFF).toByte()

        assertThrows(BackupCrypto.BackupException::class.java) {
            BackupCrypto.decrypt(tampered, pass)
        }
    }

    @Test
    fun decrypt_tooShort_throwsBackupException() {
        val tooShortBytes = ByteArray(30) { it.toByte() }
        val pass = "AnyPassword".toCharArray()

        val exception = assertThrows(BackupCrypto.BackupException::class.java) {
            BackupCrypto.decrypt(tooShortBytes, pass)
        }
        assertTrue(exception.message?.contains("small", ignoreCase = true) == true)
    }

    @Test
    fun decrypt_invalidMagic_throwsBackupException() {
        val data = ByteArray(60) { 0 }
        data[0] = 'B'.code.toByte()
        data[1] = 'A'.code.toByte()
        data[2] = 'D'.code.toByte()
        data[3] = '!'.code.toByte()
        val pass = "AnyPassword".toCharArray()

        val exception = assertThrows(BackupCrypto.BackupException::class.java) {
            BackupCrypto.decrypt(data, pass)
        }
        assertTrue(exception.message?.contains("Not a Hisaab backup", ignoreCase = true) == true)
    }
}
