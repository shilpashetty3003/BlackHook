package com.example.blackhook.data.model

data class AppDetailsUiState(
    val appInfo: AppInfo? = null,
    val originalSignature: String? = null,
    val currentSignature: String? = null,
    val status: AppStatus = AppStatus.NOT_SAVED,
    val hookApplied: Boolean = false
)
