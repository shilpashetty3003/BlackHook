package com.example.blackhook.utils

import com.example.blackhook.utils.CryptoUtils.logCryptoOperation
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.security.Key

object CipherHooks {

     fun hookCipher(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: android.content.Context
    ) {
        try {
            val cipherClass = XposedHelpers.findClass("javax.crypto.Cipher", lpparam.classLoader)

            XposedHelpers.findAndHookMethod(
                cipherClass, "getInstance",
                String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val transformation = param.args[0] as String
                        logCryptoOperation(
                            context,
                            "Cipher", "getInstance",
                            transformation, "Cipher instance created", lpparam.packageName
                        )
                    }
                }
            )
            // getInstance("","")
            XposedHelpers.findAndHookMethod(
                cipherClass, "getInstance",
                String::class.java,
                String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val transformation = param.args[0] as String
                        val cipher = param.result

                        logCryptoOperation(
                            context,
                            "Cipher", "getInstance",
                            transformation, "Cipher instance created", lpparam.packageName
                        )
                    }
                }
            )


            // init(int opmode, Key key)
            XposedHelpers.findAndHookMethod(
                cipherClass, "init",
                Int::class.javaPrimitiveType, Key::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val opmode = param.args[0] as Int
                        val key = param.args[1] as Key
                        val mode = if (opmode == 1) "ENCRYPT" else "DECRYPT"
                        val algorithm = key.algorithm
                        logCryptoOperation(
                            context,
                            "Cipher", "init",
                            "Mode: $mode, Algorithm: $algorithm",
                            "Key: ${key.encoded?.toHexString() ?: "null"}",
                            lpparam.packageName
                        )
                    }
                }
            )

            // init(int opmode, Key, key, random SecureRandom)
            XposedHelpers.findAndHookMethod(
                cipherClass, "init",
                Int::class.javaPrimitiveType,
                Key::class.java,
                java.security.SecureRandom::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        try {
                            val cipher = param.thisObject
                            val opmode = param.args[0] as Int
                            val mode = if (opmode == 1) "ENCRYPT" else "DECRYPT"
                            val key = param.args[1] as Key
                            val algorithm = key.algorithm
                            logCryptoOperation(
                                context,
                                "Cipher", "init",
                                "Mode: $mode, Algorithm: $algorithm",
                                "Key: ${key.encoded?.toHexString() ?: "null"}",
                                lpparam.packageName
                            )
                        } catch (e: Exception) {
                            XposedBridge.log("Error in init(3) hook: ${e.message}")
                        }
                    }
                }
            )

            // init(int opmode, Key key, AlgorithmParameterSpec params)
            XposedHelpers.findAndHookMethod(
                cipherClass, "init",
                Int::class.javaPrimitiveType,
                Key::class.java,
                java.security.spec.AlgorithmParameterSpec::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val opmode = param.args[0] as Int
                        val key = param.args[1] as Key
                        val mode = if (opmode == 1) "ENCRYPT" else "DECRYPT"
                        val algorithm = key.algorithm
                        logCryptoOperation(
                            context,
                            "Cipher", "init (with params)",
                            "Mode: $mode, Algorithm: $algorithm",
                            "Key: ${key.encoded?.toHexString() ?: "null"}",
                            lpparam.packageName
                        )
                    }
                }
            )

            XposedHelpers.findAndHookMethod(
                cipherClass, "init",
                Int::class.javaPrimitiveType,
                Key::class.java,
                java.security.spec.AlgorithmParameterSpec::class.java,
                java.security.SecureRandom::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        try {
                            val cipher = param.thisObject
                            val opmode = param.args[0] as Int
                            val key = param.args[1] as Key
                            val paramSpec = param.args[2]
                            val mode = if (opmode == 1) "ENCRYPT" else "DECRYPT"
                            val algorithm = key.algorithm
                            logCryptoOperation(
                                context,
                                "Cipher", "init (with params and secure random)",
                                "Mode: $mode, Algorithm: $algorithm",
                                "Key: ${key.encoded?.toHexString() ?: "null"}",
                                lpparam.packageName
                            )

                        } catch (e: Exception) {
                            XposedBridge.log("Error in init(4) hook: ${e.message}")
                        }
                    }
                }
            )


            // doFinal(byte[] input)
            XposedHelpers.findAndHookMethod(
                cipherClass, "doFinal",
                ByteArray::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val input = param.args[0] as ByteArray
                        val result = param.result as ByteArray
                        logCryptoOperation(
                            context,
                            "Cipher", "doFinal",
                            "Input: ${input.toHexString()}",
                            "Output: ${result.toHexString()}",
                            lpparam.packageName
                        )
                    }
                }
            )

            XposedHelpers.findAndHookMethod(
                cipherClass, "doFinal",
                ByteArray::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        try {
                            val cipher = param.thisObject
                            val input = param.args[0] as ByteArray
                            val offset = param.args[1] as Int
                            val len = param.args[2] as Int
                            val output = param.result as ByteArray
                            val actualInput = input.copyOfRange(offset, offset + len)
                            logCryptoOperation(
                                context,
                                "Cipher", "doFinal",
                                "Input: ${input.toHexString()}",
                                "Output: ${output.toHexString()}",
                                lpparam.packageName
                            )
                        } catch (e: Exception) {
                            XposedBridge.log("Error in doFinal(3) hook: ${e.message}")
                        }
                    }
                }
            )


            // update(byte[] input)
            XposedHelpers.findAndHookMethod(
                cipherClass, "update",
                ByteArray::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val input = param.args[0] as ByteArray
                        val result = param.result as? ByteArray
                        if (result != null) {
                            logCryptoOperation(
                                context,
                                "Cipher", "update",
                                "Input: ${input.toHexString()}",
                                "Output: ${result.toHexString()}",
                                lpparam.packageName
                            )
                        }
                    }
                }
            )


        } catch (e: Throwable) {
            XposedBridge.log("Error hooking Cipher: ${e.message}")
        }
    }
}