package com.example.blackhook.utils

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import java.util.concurrent.CopyOnWriteArrayList

class HookDataProvider : ContentProvider() {

    companion object {
        const val AUTHORITY = "com.example.blackhook.provider"
        val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/hooks")

        private const val HOOKS = 1
        private const val HOOKS_ID = 2

        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "hooks", HOOKS)
            addURI(AUTHORITY, "hooks/#", HOOKS_ID)
        }
    }

    private val hookList = CopyOnWriteArrayList<HookData>()
    private var idCounter = 0L

    override fun delete(
        uri: Uri,
        p1: String?,
        p2: Array<out String?>?
    ): Int {
        val count = hookList.size
        hookList.clear()
        context?.contentResolver?.notifyChange(uri, null)
        return count
    }

    override fun getType(p0: Uri): String? = "vnd.android.cursor.dir/vnd.$AUTHORITY.hooks"

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        values ?: return null

        val data = HookData(
            id = idCounter++,
            packageName = values.getAsString("packageName") ?: "",
            method = values.getAsString("method") ?: "",
            input = values.getAsString("input") ?: "",
            output = values.getAsString("output") ?: "",
            timestamp = values.getAsLong("timestamp") ?: System.currentTimeMillis()
        )

        hookList.add(data)

        if (hookList.size > 1000) {
            hookList.removeAt(0)
        }

        context?.contentResolver?.notifyChange(uri, null)
        return ContentUris.withAppendedId(uri, data.id)
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        p1: Array<out String?>?,
        p2: String?,
        p3: Array<out String?>?,
        p4: String?
    ): Cursor? {
        val cursor =
            MatrixCursor(arrayOf("id", "packageName", "method", "input", "output", "timestamp"))

        when (uriMatcher.match(uri)) {
            HOOKS -> {
                hookList.forEach { data ->
                    cursor.addRow(
                        arrayOf(
                            data.id,
                            data.packageName,
                            data.method,
                            data.input,
                            data.output,
                            data.timestamp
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
        TODO("Not yet implemented")
    }
}

data class HookData(
    val id: Long = 0,
    val packageName: String,
    val method: String,
    val input: String,
    val output: String,
    val timestamp: Long
)
