package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object FileCryptoHelper {
    private const val KEYSTORE_ALIAS = "neracaku_vault_aes_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return keyGen.generateKey()
    }

    data class EncryptedResult(
        val filePath: String,
        val ivBase64: String,
        val sha256Hex: String,
        val sizeBytes: Long
    )

    fun encryptAndSaveAttachment(context: Context, id: String, plainBytes: ByteArray): EncryptedResult {
        val sha = MessageDigest.getInstance("SHA-256").digest(plainBytes)
            .joinToString("") { "%02x".format(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encryptedBytes = cipher.doFinal(plainBytes)
        val ivBase64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)

        val dir = File(context.filesDir, "encrypted_attachments").apply { mkdirs() }
        val outFile = File(dir, "$id.enc")
        outFile.writeBytes(encryptedBytes)
        return EncryptedResult(outFile.absolutePath, ivBase64, sha, plainBytes.size.toLong())
    }

    fun decryptAttachment(filePath: String, ivBase64: String): ByteArray {
        val encrypted = File(filePath).readBytes()
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(encrypted)
    }

    fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest("neracaku:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
