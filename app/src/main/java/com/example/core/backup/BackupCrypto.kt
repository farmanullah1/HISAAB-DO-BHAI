package com.example.core.backup

object BackupCrypto {
    private const val MAGIC = "HSBK"
    private const val VERSION_V1: Byte = 1
    private const val VERSION_V2: Byte = 2
    private const val ITER = 600_000

    class BackupException(msg: String) : Exception(msg)

    fun encrypt(plain: ByteArray, passphrase: CharArray): ByteArray {
        val rnd = java.security.SecureRandom()
        val salt = ByteArray(16).also(rnd::nextBytes)
        val iv = ByteArray(12).also(rnd::nextBytes)
        val header = java.nio.ByteBuffer.allocate(37)
            .put(MAGIC.toByteArray(Charsets.US_ASCII))
            .put(VERSION_V2)
            .putInt(ITER)
            .put(salt)
            .put(iv)
            .array()
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.ENCRYPT_MODE,
            key(passphrase, salt, ITER),
            javax.crypto.spec.GCMParameterSpec(128, iv)
        )
        cipher.updateAAD(header)
        return header + cipher.doFinal(plain)
    }

    fun decrypt(file: ByteArray, passphrase: CharArray): ByteArray {
        if (file.size < 37 + 16) throw BackupException("File too small")
        val bb = java.nio.ByteBuffer.wrap(file)
        val magic = ByteArray(4).also(bb::get)
        if (String(magic, Charsets.US_ASCII) != MAGIC) throw BackupException("Not a Hisaab backup")
        val version = bb.get()
        if (version != VERSION_V1 && version != VERSION_V2) {
            throw BackupException("Unsupported backup version")
        }
        val iter = bb.int
        if (iter !in 100_000..5_000_000) throw BackupException("Bad header")
        val salt = ByteArray(16).also(bb::get)
        val iv = ByteArray(12).also(bb::get)
        val header = file.copyOfRange(0, 37)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.DECRYPT_MODE,
            key(passphrase, salt, iter),
            javax.crypto.spec.GCMParameterSpec(128, iv)
        )
        cipher.updateAAD(header)
        return try {
            cipher.doFinal(file, 37, file.size - 37)
        } catch (e: java.security.GeneralSecurityException) {
            throw BackupException("Wrong passphrase or damaged file")
        }
    }

    private fun key(pass: CharArray, salt: ByteArray, iter: Int): javax.crypto.SecretKey {
        val spec = javax.crypto.spec.PBEKeySpec(pass, salt, iter, 256)
        val raw = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return javax.crypto.spec.SecretKeySpec(raw, "AES")
    }
}
