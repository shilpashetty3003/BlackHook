package com.example.blackhook

// NativeHookBridge.java
object NativeHookBridge {

    external fun runDiagnostics()
    external fun installHooks()
    external fun ensureHooksInstalled()
    external fun areHooksInstalled(): Boolean

}