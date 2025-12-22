package com.example.blackhook.utils

import com.example.blackhook.utils.CryptoUtils.logCryptoOperation
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

object MessageDigest {

    private fun hookMessageDigest(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: android.content.Context
    ) {
        try {
            val mdClass =
                XposedHelpers.findClass("java.security.MessageDigest", lpparam.classLoader)

            // getInstance(String algorithm)
            XposedHelpers.findAndHookMethod(
                mdClass, "getInstance",
                String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val algorithm = param.args[0] as String
                        logCryptoOperation(
                            context,
                            "MessageDigest", "getInstance",
                            algorithm, "MessageDigest created", lpparam.packageName
                        )
                    }
                }
            )

            // digest(byte[] input)
            XposedHelpers.findAndHookMethod(
                mdClass, "digest",
                ByteArray::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val input = param.args[0] as ByteArray
                        val result = param.result as ByteArray
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "MessageDigest", "digest ($algorithm)",
                            "Input: ${input.toHexString()}",
                            "Hash: ${result.toHexString()}",
                            lpparam.packageName
                        )
                    }
                }
            )

            // digest()
            XposedHelpers.findAndHookMethod(
                mdClass, "digest",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val result = param.result as ByteArray
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "MessageDigest", "digest ($algorithm)",
                            "Input from update()",
                            "Hash: ${result.toHexString()}",
                            lpparam.packageName
                        )
                    }
                }
            )

            // update(byte[] input)
            XposedHelpers.findAndHookMethod(
                mdClass, "update",
                ByteArray::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val input = param.args[0] as ByteArray
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "MessageDigest", "update ($algorithm)",
                            "Input: ${input.toHexString()}",
                            "Updating hash state",
                            lpparam.packageName
                        )
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking MessageDigest: ${e.message}")
        }
    }
//    fun updateCipherState(cipher:Any,){
//
//    }
}