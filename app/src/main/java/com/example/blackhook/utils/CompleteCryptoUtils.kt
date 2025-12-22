package com.example.blackhook.utils

import de.robv.android.xposed.XposedBridge

object CompleteCryptoUtils {

    // AES Encryption
    fun encryptAES(
        algorithm: String,
        keyHex: String,
        ivHex: String?,
        plaintextHex: String,
        gcmTagLength: Int = 0
    ): Result<String> {
        return try {
            val keyBytes = hexToBytes(keyHex)
            val plaintextBytes = hexToBytes(plaintextHex)

            val key = javax.crypto.spec.SecretKeySpec(keyBytes, "AES")
            val cipher = javax.crypto.Cipher.getInstance(algorithm)

            when {
                ivHex != null && ivHex.isNotEmpty() -> {
                    val ivBytes = hexToBytes(ivHex)

                    if (algorithm.contains("GCM", ignoreCase = true)) {
                        val gcmSpec = javax.crypto.spec.GCMParameterSpec(
                            if (gcmTagLength > 0) gcmTagLength else 128,
                            ivBytes
                        )
                        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key, gcmSpec)
                    } else {
                        val ivSpec = javax.crypto.spec.IvParameterSpec(ivBytes)
                        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key, ivSpec)
                    }
                }
                else -> {
                    cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key)
                }
            }

            val encrypted = cipher.doFinal(plaintextBytes)
            Result.success(bytesToHex(encrypted))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // AES Decryption
    fun decryptAES(
        algorithm: String,
        keyHex: String,
        ivHex: String?,
        ciphertextHex: String,
        gcmTagLength: Int = 0
    ): Result<String> {
        return try {
            val keyBytes = hexToBytes(keyHex)
            val ciphertextBytes = hexToBytes(ciphertextHex)

            val key = javax.crypto.spec.SecretKeySpec(keyBytes, "AES")
            val cipher = javax.crypto.Cipher.getInstance(algorithm)

            when {
                ivHex != null && ivHex.isNotEmpty() -> {
                    val ivBytes = hexToBytes(ivHex)

                    if (algorithm.contains("GCM", ignoreCase = true)) {
                        val gcmSpec = javax.crypto.spec.GCMParameterSpec(
                            if (gcmTagLength > 0) gcmTagLength else 128,
                            ivBytes
                        )
                        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, key, gcmSpec)
                    } else {
                        val ivSpec = javax.crypto.spec.IvParameterSpec(ivBytes)
                        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, key, ivSpec)
                    }
                }
                else -> {
                    cipher.init(javax.crypto.Cipher.DECRYPT_MODE, key)
                }
            }

            val decrypted = cipher.doFinal(ciphertextBytes)
            Result.success(bytesToHex(decrypted))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // RSA Encryption
    fun encryptRSA(
        algorithm: String,
        modulusHex: String,
        publicExponentHex: String,
        plaintextHex: String,
        oaepHashAlgorithm: String? = null,
        oaepMGFHash: String? = null,
        oaepLabelHex: String? = null
    ): Result<String> {
        return try {
            val modulus = java.math.BigInteger(modulusHex, 16)
            val publicExponent = java.math.BigInteger(publicExponentHex, 16)
            val plaintextBytes = hexToBytes(plaintextHex)

            val keySpec = java.security.spec.RSAPublicKeySpec(modulus, publicExponent)
            val keyFactory = java.security.KeyFactory.getInstance("RSA")
            val publicKey = keyFactory.generatePublic(keySpec)

            val cipher = javax.crypto.Cipher.getInstance(algorithm)

            // Check if OAEP padding
            if (algorithm.contains("OAEP", ignoreCase = true) && oaepHashAlgorithm != null) {
                val oaepSpec = javax.crypto.spec.OAEPParameterSpec(
                    oaepHashAlgorithm,
                    "MGF1",
                    java.security.spec.MGF1ParameterSpec(oaepMGFHash ?: "SHA-256"),
                    if (oaepLabelHex != null) {
                        javax.crypto.spec.PSource.PSpecified(hexToBytes(oaepLabelHex))
                    } else {
                        javax.crypto.spec.PSource.PSpecified.DEFAULT
                    }
                )
                cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, publicKey, oaepSpec)
            } else {
                cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, publicKey)
            }

            val encrypted = cipher.doFinal(plaintextBytes)
            Result.success(bytesToHex(encrypted))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // RSA Decryption
    fun decryptRSA(
        algorithm: String,
        modulusHex: String,
        privateExponentHex: String,
        ciphertextHex: String,
        oaepHashAlgorithm: String? = null,
        oaepMGFHash: String? = null,
        oaepLabelHex: String? = null
    ): Result<String> {
        return try {
            val modulus = java.math.BigInteger(modulusHex, 16)
            val privateExponent = java.math.BigInteger(privateExponentHex, 16)
            val ciphertextBytes = hexToBytes(ciphertextHex)

            val keySpec = java.security.spec.RSAPrivateKeySpec(modulus, privateExponent)
            val keyFactory = java.security.KeyFactory.getInstance("RSA")
            val privateKey = keyFactory.generatePrivate(keySpec)

            val cipher = javax.crypto.Cipher.getInstance(algorithm)

            // Check if OAEP padding
            if (algorithm.contains("OAEP", ignoreCase = true) && oaepHashAlgorithm != null) {
                val oaepSpec = javax.crypto.spec.OAEPParameterSpec(
                    oaepHashAlgorithm,
                    "MGF1",
                    java.security.spec.MGF1ParameterSpec(oaepMGFHash ?: "SHA-256"),
                    if (oaepLabelHex != null) {
                        javax.crypto.spec.PSource.PSpecified(hexToBytes(oaepLabelHex))
                    } else {
                        javax.crypto.spec.PSource.PSpecified.DEFAULT
                    }
                )
                cipher.init(javax.crypto.Cipher.DECRYPT_MODE, privateKey, oaepSpec)
            } else {
                cipher.init(javax.crypto.Cipher.DECRYPT_MODE, privateKey)
            }

            val decrypted = cipher.doFinal(ciphertextBytes)
            Result.success(bytesToHex(decrypted))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Utility functions
    fun hexToBytes(hex: String): ByteArray {
        val cleanHex = hex.replace(" ", "").replace(":", "")
        return cleanHex.chunked(2)
            .map { it.toInt(16).toByte() }
            .toByteArray()
    }

    fun bytesToHex(bytes: ByteArray): String {
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hexToString(hex: String): String {
        return try {
            String(hexToBytes(hex), Charsets.UTF_8)
        } catch (e: Exception) {
            hex
        }
    }

    fun analyzeBytes(bytes: ByteArray): ByteAnalysis {
        // Always store Base64 (works for any binary data)
//        val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)

        // Try UTF-8
        val utf8 = try {
            val str = String(bytes, Charsets.UTF_8)
            XposedBridge.log("strUTF8 $str")
            if (isValidUtf8(str)) str else "[Invalid UTF-8]"
        } catch (e: Exception) {
            "[UTF-8 Error]"
        }

        // Try ASCII
        val ascii = try {
            if (bytes.all { it in 0..127 }) {
                String(bytes, Charsets.US_ASCII)

            } else {
                "[Non-ASCII bytes]"
            }
        } catch (e: Exception) {
            "[ASCII Error]"
        }

        XposedBridge.log("ascii $ascii")
        // Detect data type
        val detectedType = detectDataType(bytes)

        // Check if printable
        val isPrintable = bytes.all { b ->
            b in 32..126 || b == 9.toByte() || b == 10.toByte() || b == 13.toByte()
        }

        // Calculate entropy (helps detect encrypted/compressed data)
        val entropy = calculateEntropy(bytes)

        return ByteAnalysis("", utf8, ascii, detectedType, isPrintable, entropy)
    }
    fun isValidUtf8(str: String): Boolean {
        // Check if string contains replacement character (indicates invalid UTF-8)
        if (str.contains('\uFFFD')) return false

        // Check if characters are defined
        return str.all { it.isDefined() }
    }
    fun detectDataType(bytes: ByteArray): String {
        if (bytes.isEmpty()) return "empty"

        return when {
            // Check for common file signatures
            bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte() -> "gzip"
            bytes.size >= 2 && bytes[0] == 0x78.toByte() && (bytes[1] == 0x01.toByte() || bytes[1] == 0x9C.toByte() || bytes[1] == 0xDA.toByte()) -> "zlib"
            bytes.size >= 4 && bytes.sliceArray(0..3).contentEquals(byteArrayOf(0x50, 0x4B, 0x03, 0x04)) -> "zip"
            bytes.size >= 8 && bytes.sliceArray(0..7).contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) -> "png"
            bytes.size >= 3 && bytes.sliceArray(0..2).contentEquals(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())) -> "jpeg"
            bytes.size >= 4 && String(bytes.sliceArray(0..3), Charsets.US_ASCII) == "RIFF" -> "wav/avi"
            bytes.size >= 2 && bytes[0] == '{'.code.toByte() && bytes.last() == '}'.code.toByte() -> "json-like"
            bytes.size >= 5 && String(bytes.sliceArray(0..4), Charsets.US_ASCII) == "<?xml" -> "xml"

            // Check if it looks like serialized Java object
            bytes.size >= 2 && bytes[0] == 0xAC.toByte() && bytes[1] == 0xED.toByte() -> "java-serialized"

            // Check if it looks like protobuf or other binary format
            calculateEntropy(bytes) > 7.5 -> "high-entropy (encrypted/compressed)"

            // Check for printable text
            bytes.all { it in 32..126 || it == 9.toByte() || it == 10.toByte() || it == 13.toByte() } -> "ascii-text"

            // Check for valid UTF-8
            isValidUtf8(String(bytes, Charsets.UTF_8)) -> "utf8-text"

            // Check if mostly ASCII with some binary
            bytes.count { it in 32..126 } > bytes.size * 0.7 -> "mixed-text"

            else -> "binary"
        }
    }
    fun calculateEntropy(bytes: ByteArray): Double {
        if (bytes.isEmpty()) return 0.0

        val frequency = IntArray(256)
        bytes.forEach { b -> frequency[b.toInt() and 0xFF]++ }

        var entropy = 0.0
        val length = bytes.size.toDouble()

        frequency.forEach { count ->
            if (count > 0) {
                val probability = count / length
                entropy -= probability * (Math.log(probability) / Math.log(2.0))
            }
        }

        return entropy
    }

}
data class ByteAnalysis(
    val base64: String,
    val utf8: String,
    val ascii: String,
    val detectedType: String,
    val isPrintable: Boolean,
    val entropy: Double
)
