package com.example.blackhook.utils

import android.content.Context
import com.example.blackhook.utils.CryptoUtils.logCryptoOperation
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodHook.MethodHookParam
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.security.Key
import javax.crypto.SecretKey

object KeyHooks {

    fun hookKeys(lpparam: XC_LoadPackage.LoadPackageParam,context: Context) {
        hookMac(lpparam,context)
        hookKeyGenerator(lpparam,context)
        hookSecretKeyFactory(lpparam,context)
        hookKeyPairGenerator(lpparam,context)
        hookSignature(lpparam,context)
        hookKeyStore(lpparam,context)
    }

    fun hookMac(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: android.content.Context
    ) {
        try {
            val macClass = XposedHelpers.findClass("javax.crypto.Mac", lpparam.classLoader)

            // getInstance(String algorithm)
            XposedHelpers.findAndHookMethod(
                macClass, "getInstance",
                String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val algorithm = param.args[0] as String
                        logCryptoOperation(
                            context,
                            "Mac", "getInstance",
                            algorithm, "Mac instance created", lpparam.packageName
                        )
                    }
                }
            )

            // init(Key key)
            XposedHelpers.findAndHookMethod(
                macClass, "init",
                Key::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val key = param.args[0] as Key
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "Mac", "init",
                            "Algorithm: $algorithm",
                            "Key: ${key.encoded?.toHexString() ?: "null"}",
                            lpparam.packageName
                        )
                    }
                }
            )

            // doFinal(byte[] input)
            XposedHelpers.findAndHookMethod(
                macClass, "doFinal",
                ByteArray::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val input = param.args[0] as ByteArray
                        val result = param.result as ByteArray
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "Mac", "doFinal ($algorithm)",
                            "Input: ${input.toHexString()}",
                            "MAC: ${result.toHexString()}",
                            lpparam.packageName
                        )
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking Mac: ${e.message}")
        }
    }

    private fun hookKeyGenerator(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: android.content.Context
    ) {
        try {
            val kgClass = XposedHelpers.findClass("javax.crypto.KeyGenerator", lpparam.classLoader)

            // getInstance(String algorithm)
            XposedHelpers.findAndHookMethod(
                kgClass, "getInstance",
                String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val algorithm = param.args[0] as String
                        logCryptoOperation(
                            context,
                            "KeyGenerator", "getInstance",
                            algorithm, "KeyGenerator created", lpparam.packageName
                        )
                    }
                }
            )

            // generateKey()
            XposedHelpers.findAndHookMethod(
                kgClass, "generateKey",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val key = param.result as SecretKey
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "KeyGenerator", "generateKey",
                            "Algorithm: $algorithm",
                            "Key: ${key.encoded?.toHexString() ?: "null"}",
                            lpparam.packageName
                        )
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking KeyGenerator: ${e.message}")
        }
    }

    private fun hookKeyPairGenerator(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: android.content.Context
    ) {
        try {
            val kpgClass =
                XposedHelpers.findClass("java.security.KeyPairGenerator", lpparam.classLoader)

            // getInstance(String algorithm)
            XposedHelpers.findAndHookMethod(
                kpgClass, "getInstance",
                String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val algorithm = param.args[0] as String
                        logCryptoOperation(
                            context,
                            "KeyPairGenerator", "getInstance",
                            algorithm, "KeyPairGenerator created", lpparam.packageName
                        )
                    }
                }
            )

            // generateKeyPair()
            XposedHelpers.findAndHookMethod(
                kpgClass, "generateKeyPair",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val keyPair = param.result as java.security.KeyPair
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "KeyPairGenerator", "generateKeyPair",
                            "Algorithm: $algorithm",
                            "Public Key: ${keyPair.public.encoded?.toHexString() ?: "null"}, " +
                                    "Private Key: ${keyPair.private.encoded?.toHexString() ?: "null"}",
                            lpparam.packageName
                        )
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking KeyPairGenerator: ${e.message}")
        }
    }

    private fun hookSecretKeyFactory(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: android.content.Context
    ) {
        try {
            val skfClass =
                XposedHelpers.findClass("javax.crypto.SecretKeyFactory", lpparam.classLoader)

            // getInstance(String algorithm)
            XposedHelpers.findAndHookMethod(
                skfClass, "getInstance",
                String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val algorithm = param.args[0] as String
                        logCryptoOperation(
                            context,
                            "SecretKeyFactory", "getInstance",
                            algorithm, "SecretKeyFactory created", lpparam.packageName
                        )
                    }
                }
            )

            // generateSecret(KeySpec keySpec)
            XposedHelpers.findAndHookMethod(
                skfClass, "generateSecret",
                java.security.spec.KeySpec::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val key = param.result as SecretKey
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "SecretKeyFactory", "generateSecret",
                            "Algorithm: $algorithm",
                            "Key: ${key.encoded?.toHexString() ?: "null"}",
                            lpparam.packageName
                        )
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking SecretKeyFactory: ${e.message}")
        }
    }

    private fun hookSignature(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: android.content.Context
    ) {
        try {
            val sigClass = XposedHelpers.findClass("java.security.Signature", lpparam.classLoader)

            // getInstance(String algorithm)
            XposedHelpers.findAndHookMethod(
                sigClass, "getInstance",
                String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val algorithm = param.args[0] as String
                        logCryptoOperation(
                            context,
                            "Signature", "getInstance",
                            algorithm, "Signature instance created", lpparam.packageName
                        )
                    }
                }
            )

            // sign()
            XposedHelpers.findAndHookMethod(
                sigClass, "sign",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val signature = param.result as ByteArray
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "Signature", "sign ($algorithm)",
                            "Data signed",
                            "Signature: ${signature.toHexString()}",
                            lpparam.packageName
                        )
                    }
                }
            )

            // verify(byte[] signature)
            XposedHelpers.findAndHookMethod(
                sigClass, "verify",
                ByteArray::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val signature = param.args[0] as ByteArray
                        val result = param.result as Boolean
                        val algorithm =
                            XposedHelpers.callMethod(param.thisObject, "getAlgorithm") as String
                        logCryptoOperation(
                            context,
                            "Signature", "verify ($algorithm)",
                            "Signature: ${signature.toHexString()}",
                            "Valid: $result",
                            lpparam.packageName
                        )
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking Signature: ${e.message}")
        }
    }

    private fun hookKeyStore(
        lpparam: XC_LoadPackage.LoadPackageParam,
        context: android.content.Context
    ) {
        try {
            val ksClass = XposedHelpers.findClass("java.security.KeyStore", lpparam.classLoader)

            // getInstance(String type)
            XposedHelpers.findAndHookMethod(
                ksClass, "getInstance",
                String::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val type = param.args[0] as String
                        logCryptoOperation(
                            context,
                            "KeyStore", "getInstance",
                            type, "KeyStore created", lpparam.packageName
                        )
                    }
                }
            )

            // getKey(String alias, char[] password)
            XposedHelpers.findAndHookMethod(
                ksClass, "getKey",
                String::class.java, CharArray::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val alias = param.args[0] as String
                        val key = param.result as? Key
                        if (key != null) {
                            logCryptoOperation(
                                context,
                                "KeyStore", "getKey",
                                "Alias: $alias",
                                "Key Algorithm: ${key.algorithm}",
                                lpparam.packageName
                            )
                        }
                    }
                }
            )
        } catch (e: Throwable) {
            XposedBridge.log("Error hooking KeyStore: ${e.message}")
        }
    }
}