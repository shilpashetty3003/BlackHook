package com.example.blackhook.inject

import android.annotation.SuppressLint
import android.net.Uri
import com.example.blackhook.utils.CompleteCipherHook
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage


class XposedInit : IXposedHookLoadPackage {


    private val TARGET_CIPHER_CLASS = "javax.crypto.Cipher"

    companion object {

        private val CONTENT_URI = Uri.parse("content://com.example.blackhook.provider/crypto_logs")
        private const val PROVIDER_URI = "content://com.example.blackhook.provider/hooks"
        private const val AES_PROVIDER_URI =
            "content://com.example.blackhook.aes.provider/aes_hooks"
    }


    @SuppressLint("NewApi")
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam?) {

//        if (lpparam!!.processName != lpparam.packageName) return

        if (lpparam!!.packageName == "com.example.blackhook" || lpparam.packageName == "android") return

        XposedBridge.log("66 ${lpparam.packageName}")

        System.loadLibrary("blackhook")
        hookCountDownTimer(lpparam)
//        try {
//            hookApplicationCreation(lpparam)
//        } catch (e: Exception) {
//            XposedBridge.log("Base64Hook Error: ${e.message}")
//        }
    }

    fun hookCountDownTimer(lpparam: XC_LoadPackage.LoadPackageParam){
        XposedHelpers.findAndHookConstructor(
            "android.os.CountDownTimer", lpparam.classLoader,
            Long::class.javaPrimitiveType, Long::class.javaPrimitiveType,
            object : XC_MethodHook() {
                @Throws(Throwable::class)
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val originalMillis = param.args[0] as Long
                    val newMillis = 100000L
                    param.args[0] = newMillis
                    XposedBridge.log("CountDownTimer hooked: " + originalMillis + " -> " + newMillis)
                }
            }
        )
    }

    private fun hookApplicationCreation(lpparam: XC_LoadPackage.LoadPackageParam) {
        XposedHelpers.findAndHookMethod(
            "android.app.Application",
            lpparam.classLoader,
            "onCreate",
            object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {

                    val appContext = param.thisObject as android.content.Context
                    CompleteCipherHook.initializeCompleteCipherHooks(lpparam, appContext)
//                    Base64Hooks.hookBase64(lpparam, appContext)
                }
            }
        )
    }
}

















