package com.example.blackhook.data.utils

import android.util.Log

object Logger {
    fun info(tag: String, message: String) {
        Log.i(tag, message)
    }
}