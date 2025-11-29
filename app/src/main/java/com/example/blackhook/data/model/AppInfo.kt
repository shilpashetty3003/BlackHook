package com.example.blackhook.data.model

import android.graphics.drawable.Drawable
import android.os.Parcelable
import kotlinx.parcelize.Parcelize


data class AppInfo(
    val appName: String,
    val packageName: String,
    val icon: Drawable? = null,
    val status: AppStatus,
)

enum class AppStatus { ORIGINAL_SAVED, NOT_SAVED, TAMPERED }
