package com.example.blackhook.utils

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.util.Log
import java.util.Collections

class CryptoLogProvider : ContentProvider() {

    companion object {
        private const val AUTHORITY = "com.example.blackhook.provider"
        private const val TABLE_NAME = "crypto_logs"
        private const val CRYPTO_LOGS = 1

        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, TABLE_NAME, CRYPTO_LOGS)
        }

        private val cryptoLogs: MutableList<CryptoLog> =
            Collections.synchronizedList(ArrayList())

        private const val MAX_LOGS = 1000

        data class CryptoLog(
            val id: Long,
            val type: String?,
            val method: String?,
            val input: String?,
            val output: String?,
            val packageName: String?,
            val timestamp: Long
        )

        @Synchronized
        fun getLogCount(): Int = cryptoLogs.size

        @Synchronized
        fun getAllLogs(): List<CryptoLog> = ArrayList(cryptoLogs)

        @Synchronized
        fun clearLogs() = cryptoLogs.clear()
    }


    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String?>?
    ): Int {
        if (uriMatcher.match(uri) != CRYPTO_LOGS) {
            throw IllegalArgumentException("Unknown URI: $uri")
        }

        synchronized(cryptoLogs) {
            val count = cryptoLogs.size
            cryptoLogs.clear()

            context?.contentResolver?.notifyChange(uri, null)

            return count
        }

    }

    override fun getType(uri: Uri): String? {
        return when (uriMatcher.match(uri)) {
            CRYPTO_LOGS -> "vnd.android.cursor.dir/vnd.$AUTHORITY.$TABLE_NAME"
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }

    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        Log.i("TAG", "values: $values")
        if (uriMatcher.match(uri) != CRYPTO_LOGS) {
            throw IllegalArgumentException("Unknown URI: $uri")
        }

        values ?: return null

        synchronized(cryptoLogs) {

            if (cryptoLogs.size >= MAX_LOGS) {
                cryptoLogs.removeAt(0)
            }

            val id = (cryptoLogs.lastOrNull()?.id ?: 0L) + 1

            val log = CryptoLog(
                id = id,
                type = values.getAsString("type"),
                method = values.getAsString("method"),
                input = values.getAsString("input"),
                output = values.getAsString("output"),
                packageName = values.getAsString("package_name"),
                timestamp = values.getAsLong("timestamp")
            )

            cryptoLogs.add(log)

            context?.contentResolver?.notifyChange(uri, null)

            return Uri.withAppendedPath(uri, id.toString())
        }

    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        if (uriMatcher.match(uri) != CRYPTO_LOGS) {
            throw IllegalArgumentException("Unknown URI: $uri")
        }

        val columns = arrayOf(
            "_id", "type", "method", "input", "output", "package_name", "timestamp"
        )

        val cursor = MatrixCursor(columns)

        synchronized(cryptoLogs) {

            Log.i("TAG", "cryptoLogs: $cryptoLogs")

            val filterType: String? = selection
                ?.takeIf { it.contains("type=") }
                ?.replace("type=", "")
                ?.replace("'", "")
                ?.trim()

            Log.i("TAG", "filterType: $filterType")

            for (log in cryptoLogs) {
                if (filterType == null || log.type == filterType) {
                    Log.i("TAG", "Inside For Loop: ${log.type}")
                    cursor.addRow(
                        arrayOf(
                            log.id,
                            log.type,
                            log.method,
                            log.input,
                            log.output,
                            log.packageName,
                            log.timestamp
                        )
                    )
                }
            }
        }

        return cursor
    }

    override fun update(
        p0: Uri,
        p1: ContentValues?,
        p2: String?,
        p3: Array<out String?>?
    ): Int {
        return 0
    }
}