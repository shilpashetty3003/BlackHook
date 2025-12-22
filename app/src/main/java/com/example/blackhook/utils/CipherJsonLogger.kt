package com.example.blackhook.utils

import android.os.Environment
import de.robv.android.xposed.XposedBridge
import org.json.JSONObject
import java.io.File

object CipherJsonLogger {
    private const val FILE_PATH = "/data/local/tmp/blackhook/cipher_ops.json"
    private val lock = Any()

    fun log(op: CipherState) {
        try {
            synchronized(lock) {
//                val file = File(FILE_PATH)
//                file.parentFile?.mkdirs()

                val baseDir = Environment.getExternalStorageDirectory()
                val dir = File(baseDir, "blackhook")
                val file = File(dir, "cipher.json")

                val json = JSONObject().apply {
                    put("id", op.id)
                    put("packageName", op.packageName)
                    put("algorithm", op.algorithm)
                    put("mode", op.mode)
                    put("padding", op.padding)
                    put("operation", op.operation)
                    put("provider", op.provider)
                    put("keyAlgorithm", op.keyAlgorithm)
                    put("key", op.key)
                    put("keySize", op.keySize)
                    put("iv", op.iv)
                    put("ivSize", op.ivSize)
                    put("gcmTagLength", op.gcmTagLength)
                    put("blockSize", op.blockSize)
                    put("isRSA", op.isRSA)
                    put("rsaKeySize", op.rsaKeySize)
                    put("rsaModulus", op.rsaModulus)
                    put("rsaPublicExponent", op.rsaPublicExponent)
                    put("rsaPrivateExponent", op.rsaPrivateExponent)
                    put("rsaPadding", op.rsaPadding)
                    put("oaepHashAlgorithm", op.oaepHashAlgorithm)
                    put("oaepMGF", op.oaepMGF)
                    put("oaepMGFHash", op.oaepMGFHash)
                    put("oaepLabel", op.oaepLabel)
                    put("secureRandomAlgorithm", op.secureRandomAlgorithm)
                    put("input", op.input)
                    put("output", op.output)
                    put("inputHex", op.inputHex)
                    put("outputHex", op.outputHex)
                    put("inputBase64", op.inputBase64)
                    put("inputUtf8", op.inputUtf8)
                    put("inputAscii", op.inputAscii)
                    put("inputType", op.inputType)
                    put("inputIsPrintable", op.inputIsPrintable)
                    put("inputEntropy", op.inputEntropy)
                    put("outputBase64", op.outputBase64)
                    put("outputUtf8", op.outputUtf8)
                    put("outputAscii", op.outputAscii)
                    put("outputType", op.outputType)
                    put("outputIsPrintable", op.outputIsPrintable)
                    put("outputEntropy", op.outputEntropy)
                    put("timestamp", op.timestamp)
                }

                file.appendText(json.toString() + "\n")
            }
        } catch (t: Throwable) {
            XposedBridge.log("JSON log error: ${t.message}")
        }
    }

}