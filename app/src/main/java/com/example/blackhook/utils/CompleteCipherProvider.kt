package com.example.blackhook.utils

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.util.Log
import java.util.concurrent.CopyOnWriteArrayList

class CompleteCipherProvider : ContentProvider() {

    companion object {
        const val AUTHORITY = "com.example.blackhook.cipher.provider"
        val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/cipher_ops")

        private const val CIPHER_OPS = 1
        private const val CIPHER_OPS_ID = 2

        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "cipher_ops", CIPHER_OPS)
            addURI(AUTHORITY, "cipher_ops/#", CIPHER_OPS_ID)
        }

        val COLUMNS = arrayOf(
            "id", "packageName", "algorithm", "mode", "padding", "operation", "provider",
            "keyAlgorithm", "key", "keySize", "iv", "ivSize", "gcmTagLength", "blockSize",
            "isRSA", "rsaKeySize", "rsaModulus", "rsaPublicExponent", "rsaPrivateExponent",
            "rsaPadding", "oaepHashAlgorithm", "oaepMGF", "oaepMGFHash", "oaepLabel",
            "secureRandomAlgorithm", "input", "output", "inputHex", "outputHex",
            "inputBase64", "inputUtf8", "inputAscii", "inputType", "inputIsPrintable",
            "inputEntropy", "outputBase64", "outputUtf8", "outputAscii", "outputType",
            "outputIsPrintable", "outputEntropy", "timestamp"
        )
    }

    private val dataList = CopyOnWriteArrayList<CipherState>()
    private var idCounter = 0L

    override fun onCreate():Boolean{
        Log.d("CompleteCipherProvider", "Provider created successfully")
        return true
    }
    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val cursor = MatrixCursor(COLUMNS)

        when (uriMatcher.match(uri)) {
            CIPHER_OPS -> {
                dataList.forEach { data ->
                    cursor.addRow(
                        arrayOf(
                            data.id,
                            data.packageName,
                            data.algorithm,
                            data.mode,
                            data.padding,
                            data.operation,
                            data.provider,
                            data.keyAlgorithm,
                            data.key,
                            data.keySize,
                            data.iv,
                            data.ivSize,
                            data.gcmTagLength,
                            data.blockSize,
                            if (data.isRSA) 1 else 0,
                            data.rsaKeySize,
                            data.rsaModulus,
                            data.rsaPublicExponent,
                            data.rsaPrivateExponent,
                            data.rsaPadding,
                            data.oaepHashAlgorithm,
                            data.oaepMGF,
                            data.oaepMGFHash,
                            data.oaepLabel,
                            data.secureRandomAlgorithm,
                            data.input,
                            data.output,
//                            data.inputSize,
//                            data.outputSize,
                            data.inputHex,
                            data.outputHex,
                            data.inputBase64,
                            data.inputUtf8,
                            data.inputAscii,
                            data.inputType,
                            data.inputIsPrintable,
                            data.inputEntropy,
                            data.outputBase64,
                            data.outputUtf8,
                            data.outputAscii,
                            data.outputType,
                            data.outputIsPrintable,
                            data.outputEntropy,
                            data.timestamp
                        )
                    )
                }
            }
        }

        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        Log.d("CompleteCipherProvider", "Insert called for URI: $uri")
        values ?: return null

        val data = CipherState(
            id = idCounter++,
            packageName = values.getAsString("packageName") ?: "",
            algorithm = values.getAsString("algorithm") ?: "",
            mode = values.getAsString("mode") ?: "",
            padding = values.getAsString("padding") ?: "",
            operation = values.getAsString("operation") ?: "",
            provider = values.getAsString("provider") ?: "",
            keyAlgorithm = values.getAsString("keyAlgorithm") ?: "",
            key = values.getAsString("key") ?: "",
            keySize = values.getAsInteger("keySize") ?: 0,
            iv = values.getAsString("iv") ?: "",
            ivSize = values.getAsInteger("ivSize") ?: 0,
            gcmTagLength = values.getAsInteger("gcmTagLength") ?: 0,
            blockSize = values.getAsInteger("blockSize") ?: 0,
            isRSA = (values.getAsInteger("isRSA") ?: 0) == 1,
            rsaKeySize = values.getAsInteger("rsaKeySize") ?: 0,
            rsaModulus = values.getAsString("rsaModulus") ?: "",
            rsaPublicExponent = values.getAsString("rsaPublicExponent") ?: "",
            rsaPrivateExponent = values.getAsString("rsaPrivateExponent") ?: "",
            rsaPadding = values.getAsString("rsaPadding") ?: "",
            oaepHashAlgorithm = values.getAsString("oaepHashAlgorithm") ?: "",
            oaepMGF = values.getAsString("oaepMGF") ?: "",
            oaepMGFHash = values.getAsString("oaepMGFHash") ?: "",
            oaepLabel = values.getAsString("oaepLabel") ?: "",
            secureRandomAlgorithm = values.getAsString("secureRandomAlgorithm") ?: "",
            input = values.getAsString("input") ?: "",
            output = values.getAsString("output") ?: "",
//            inputSize = values.getAsInteger("inputSize") ?: 0,
//            outputSize = values.getAsInteger("outputSize") ?: 0,
            inputHex = values.getAsString("inputHex") ?: "",
            outputHex = values.getAsString("outputHex") ?: "",
            inputBase64 = values.getAsString("inputBase64") ?: "",
            inputUtf8 = values.getAsString("inputUtf8") ?: "",
            inputAscii = values.getAsString("inputAscii") ?: "",
            inputType = values.getAsString("inputType") ?: "",
            inputIsPrintable = values.getAsString("inputIsPrintable") ?: "",
            inputEntropy = values.getAsString("inputEntropy") ?: "",
            outputBase64 = values.getAsString("outputBase64") ?: "",
            outputUtf8 = values.getAsString("outputUtf8") ?: "",
            outputAscii = values.getAsString("outputAscii") ?: "",
            outputType = values.getAsString("outputType") ?: "",
            outputIsPrintable = values.getAsString("outputIsPrintable") ?: "",
            outputEntropy = values.getAsString("outputEntropy") ?: "",

            timestamp = values.getAsLong("timestamp") ?: System.currentTimeMillis(),
            isAES = (values.getAsInteger("isAES") ?: 0) == 1,
            isBase64 = (values.getAsInteger("isBase64") ?: 0) == 1,
            isMessageDigest = (values.getAsInteger("isMessageDigest") ?: 0) == 1,
            isKeyStore = (values.getAsInteger("isKeyStore") ?: 0) == 1,
        )

        dataList.add(data)

        if (dataList.size > 500) {
            dataList.removeAt(0)
        }

        context?.contentResolver?.notifyChange(uri, null)
        return ContentUris.withAppendedId(uri, data.id)
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        val count = dataList.size
        dataList.clear()
        context?.contentResolver?.notifyChange(uri, null)
        return count
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.$AUTHORITY.cipher_ops"
}
