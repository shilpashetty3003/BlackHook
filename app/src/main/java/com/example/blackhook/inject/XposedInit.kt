package com.example.blackhook.inject

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.blackhook.NativeHookBridge.ensureHooksInstalled
import com.example.blackhook.NativeHookBridge.installHooks
import com.example.blackhook.NativeHookBridge.runDiagnostics
import dalvik.system.DexFile
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam
import java.io.IOException
import java.lang.reflect.Constructor
import java.lang.reflect.Method


class XposedInit : IXposedHookLoadPackage {


    private val TARGET_CIPHER_CLASS = "javax.crypto.Cipher"
    val TAG = "XposedInit"
    private var hooksInstalled = false

    companion object {

        private val CONTENT_URI = Uri.parse("content://com.example.blackhook.provider/crypto_logs")
        private const val PROVIDER_URI = "content://com.example.blackhook.provider/hooks"
        private const val AES_PROVIDER_URI =
            "content://com.example.blackhook.aes.provider/aes_hooks"
    }


    override fun handleLoadPackage(lpparam: LoadPackageParam) {


        if (!lpparam.packageName.equals("com.example.mybank")) return


        XposedHelpers.findAndHookMethod(
            "android.app.Application",
            lpparam.classLoader,
            "onCreate",
            object : XC_MethodHook() {
                @Throws(Throwable::class)
                override fun beforeHookedMethod(param: MethodHookParam?) {
                    XposedBridge.log(
                        "[MyHooks] Application.onCreate — "
                                + "checking if hooks already installed"
                    )
                    System.loadLibrary("blackhook")

                    installHooks()
//                    ensureHooksInstalled()
                }
            }
        )

    }


}

















