package com.example.blackhook.utils
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import de.robv.android.xposed.XposedBridge
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoUtils {

    private val CONTENT_LOGS_URI = Uri.parse("content://com.example.blackhook.provider/crypto_logs")

    fun hexToBytes(hex: String): ByteArray {
        val cleanHex = hex.replace(" ", "").replace(":", "")
        return cleanHex.chunked(2)
            .map { it.toInt(16).toByte() }
            .toByteArray()
    }

    fun bytesToHex(bytes: ByteArray): String {
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun decrypt(
        algorithm: String,
        keyHex: String,
        ivHex: String?,
        encryptedHex: String
    ): Result<String> {
        return try {
            val keyBytes = hexToBytes(keyHex)
            val encryptedBytes = hexToBytes(encryptedHex)

            val key = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(algorithm)

            if (ivHex != null && ivHex.isNotEmpty()) {
                val ivBytes = hexToBytes(ivHex)
                val ivSpec = IvParameterSpec(ivBytes)
                cipher.init(Cipher.DECRYPT_MODE, key, ivSpec)
            } else {
                cipher.init(Cipher.DECRYPT_MODE, key)
            }

            val decrypted = cipher.doFinal(encryptedBytes)
            Result.success(String(decrypted))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun encrypt(
        algorithm: String,
        keyHex: String,
        ivHex: String?,
        plaintext: String
    ): Result<String> {
        return try {
            val keyBytes = hexToBytes(keyHex)
            val plaintextBytes = plaintext.toByteArray()

            val key = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(algorithm)

            if (ivHex != null && ivHex.isNotEmpty()) {
                val ivBytes = hexToBytes(ivHex)
                val ivSpec = IvParameterSpec(ivBytes)
                cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec)
            } else {
                cipher.init(Cipher.ENCRYPT_MODE, key)
            }

            val encrypted = cipher.doFinal(plaintextBytes)
            Result.success(bytesToHex(encrypted))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decryptToHex(
        algorithm: String,
        keyHex: String,
        ivHex: String?,
        encryptedHex: String
    ): Result<String> {
        return try {
            val keyBytes = hexToBytes(keyHex)
            val encryptedBytes = hexToBytes(encryptedHex)

            val key = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance(algorithm)

            if (ivHex != null && ivHex.isNotEmpty()) {
                val ivBytes = hexToBytes(ivHex)
                val ivSpec = IvParameterSpec(ivBytes)
                cipher.init(Cipher.DECRYPT_MODE, key, ivSpec)
            } else {
                cipher.init(Cipher.DECRYPT_MODE, key)
            }

            val decrypted = cipher.doFinal(encryptedBytes)
            Result.success(bytesToHex(decrypted))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logCryptoOperation(
        context: Context,
        type: String,
        method: String,
        input: String,
        output: String,
        packageName: String
    ) {
        try {
            val values = ContentValues().apply {
                put("type", type)
                put("method", method)
                put("input", input.truncate(500))
                put("output", output.truncate(500))
                put("package_name", packageName)
                put("timestamp", System.currentTimeMillis())
            }

            XposedBridge.log("CryptoMonitor [$type]: $type.$method() - Package: $packageName")

            try {
                context
                    .contentResolver
                    .insert(CONTENT_LOGS_URI, values)
            } catch (e: Exception) {
            }
        } catch (e: Throwable) {
            XposedBridge.log("Error logging crypto operation: ${e.message}")
        }
    }

    private fun String?.truncate(maxLength: Int): String {
        if (this == null) return "null"
        if (this.length <= maxLength) return this
        return "${this.substring(0, maxLength)}... (${this.length} chars)"
    }
}