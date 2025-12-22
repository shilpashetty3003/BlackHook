package com.example.blackhook.utils

import android.content.Context
import com.example.blackhook.utils.CryptoUtils.logCryptoOperation
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import okio.Utf8
import java.io.DataOutput

object Base64Hooks {

    private val base64States = mutableMapOf<Any, CipherState>()

    fun hookBase64(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: android.content.Context
    ) {
        try {
            val base64Class = XposedHelpers.findClass("android.util.Base64", lpparam.classLoader)

            // encode(byte[], int)
            XposedHelpers.findAndHookMethod(
                base64Class, "encode",
                ByteArray::class.java, Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val input = param.args[0] as ByteArray
                        val result = param.result as ByteArray
                        updateBase64Hooks(input,result,1,context,lpparam.packageName)

                    }
                }
            )


            // encodeToString(byte[], int)
            XposedHelpers.findAndHookMethod(
                base64Class, "encodeToString",
                ByteArray::class.java, Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val input = param.args[0] as ByteArray
                        val result = param.result as String
                        updateBase64Hooks(input,result.toByteArray(),1,context,lpparam.packageName)

                    }
                }
            )

            // decode(String, int)
            XposedHelpers.findAndHookMethod(
                base64Class, "decode",
                String::class.java, Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val input = param.args[0] as String
                        val result = param.result as ByteArray
                        updateBase64Hooks(input.toByteArray(),result,2,context,lpparam.packageName)

                    }
                }
            )

            // decode(byte[], int)
            XposedHelpers.findAndHookMethod(
                base64Class, "decode",
                ByteArray::class.java,
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val input = param.args[0] as ByteArray
                        val result = param.result as ByteArray
                        updateBase64Hooks(input,result,2,context,lpparam.packageName)

                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking Base64: ${e.message}")
        }
    }

    fun updateBase64Hooks(
        input: ByteArray,
        output: ByteArray,
        opmode: Int,
        context: Context,
        packageName: String,
    ) {

        val state = CipherState()
        state.operation = when (opmode) {
            1 -> "ENCRYPT"
            2 -> "DECRYPT"
            3 -> "WRAP"
            4 -> "UNWRAP"
            else -> "UNKNOWN($opmode)"
        }

        state.algorithm = "Base64 ${state.operation}"

        state.isBase64 = true

        CompleteCipherHook.sendToProvider(context, packageName, state, input, output)

    }
}