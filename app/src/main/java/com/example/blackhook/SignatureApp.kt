package com.example.blackhook

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SignatureApp : Application() {
    override fun onCreate() {
        super.onCreate()
    }
}