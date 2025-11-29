package com.example.blackhook.inject

import android.annotation.SuppressLint
import android.app.AndroidAppHelper
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.blackhook.data.model.XPrefsKeys
import com.example.blackhook.data.model.XPrefsKeys.MODULE_PACKAGE_NAME
import com.example.blackhook.data.model.XPrefsKeys.PREF_FILE
import com.example.blackhook.data.utils.Helper
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.IXposedHookZygoteInit
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.XposedHelpers.findAndHookMethod
import de.robv.android.xposed.callbacks.XC_LoadPackage
import java.io.File
import java.security.Key
import java.security.spec.AlgorithmParameterSpec
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import kotlin.math.log


class XposedInit : IXposedHookLoadPackage, IXposedHookZygoteInit {


    var xposedVersionCode: Int? = null
    private var pref: XSharedPreferences? = null
    var MODULE_PATH: String? = null
    private val TARGET_CIPHER_CLASS = "javax.crypto.Cipher"


    @SuppressLint("NewApi")
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam?) {

        if (lpparam!!.packageName == MODULE_PACKAGE_NAME) return
        XposedBridge.log("currently inside ${lpparam!!.packageName}")
        System.loadLibrary("blackhook")

        pref = XSharedPreferences(MODULE_PACKAGE_NAME, PREF_FILE)
        pref!!.makeWorldReadable()
        pref!!.reload()

        XposedBridge.log("XPosed Path " + pref!!.file.absolutePath)

//        hookGetPackageInfo(lpparam)
//        hookGetPackageArchiveInfo(lpparam)
//        hookCipherInit(lpparam)
//        hookCipherDoFinal(lpparam)
    }

//    fun hookCipherInit(lpparam: XC_LoadPackage.LoadPackageParam?) {
//        val cipherClass = XposedHelpers.findClass(TARGET_CIPHER_CLASS, lpparam!!.classLoader)
//        XposedHelpers.findAndHookMethod(
//            cipherClass, "init", Int::class.java, Key::class.java,
//            AlgorithmParameterSpec::class.java, object : XC_MethodHook() {
//                override fun beforeHookedMethod(param: MethodHookParam?) {
//                    super.beforeHookedMethod(param)
//                    val cipher = param!!.thisObject as Cipher
//                    val algo = cipher.algorithm
//
//                    val opMode = param.args[0] as Int
//                    val key = param.args[1] as Key
//                    val params = param.args[2] as? AlgorithmParameterSpec
//                    val rawKey = XposedHelpers.getObjectField(key, "key") as ByteArray
//                    val size = rawKey.size
//                    val a = ByteArray(size + 1)
//                    for (i in 0..size-1) {
//                        XposedBridge.log("Byte: $i : ${rawKey.get(i)}")
//                    }
//
//                    if (rawKey != null) {
//                        XposedBridge.log("rawKey: $rawKey")
//
//                        val hexKey = rawKey.joinToString("") { "%02X".format(it) }
//                        XposedBridge.log("Key: $hexKey")
//                        val rawKeyBytes = hexToBytes(hexKey)
//                        XposedBridge.log("rawKeyBytes:  $rawKeyBytes")
//                    }
//
//                    XposedBridge.log("Algo: $algo")
//                    XposedBridge.log("OpMode:  $opMode")
//                    XposedBridge.log("Key:  $key")
//                    XposedBridge.log("Key encoded:  ${key.encoded}")
//                    XposedBridge.log("Key size:  ${key.encoded.size}")
//                    XposedBridge.log("Key format:  ${key.format}")
//                    XposedBridge.log("Key algorithm:  ${key.algorithm}")
//                    if (params is IvParameterSpec) {
//                        params.iv?.let {
//                            XposedBridge.log("IV (${it.size} bytes) ${params.iv})}")
//                        }
//                    }
//                }
//            }
//        )
//    }
//
//    fun hookCipherDoFinal(lpparam: XC_LoadPackage.LoadPackageParam?) {
//        val cipherClass = XposedHelpers.findClass(TARGET_CIPHER_CLASS, lpparam!!.classLoader)
//
//        XposedHelpers.findAndHookMethod(cipherClass, "doFinal", ByteArray::class.java, object :
//            XC_MethodHook() {
//
//            override fun beforeHookedMethod(param: MethodHookParam?) {
//                super.beforeHookedMethod(param)
//                val cipher = param!!.thisObject as Cipher
//                if (!cipher.algorithm.contains("AES", ignoreCase = true)) return
//
//                val originalInputBuffer = param.args[0] as ByteArray
//                val opMode = XposedHelpers.getIntField(cipher, "opmode")
//                if (opMode == Cipher.ENCRYPT_MODE) {
//                    originalInputBuffer.let { it ->
//                        XposedBridge.log("the details in BeforeHook: ${bytesToText(it)} ")
//                    }
//                }
//            }
//
//            override fun afterHookedMethod(param: MethodHookParam?) {
//                super.afterHookedMethod(param)
//                val cipher = param!!.thisObject as Cipher
//                if (!cipher.algorithm.contains("AES", ignoreCase = true)) return
//                val opMode = XposedHelpers.getIntField(cipher, "opmode")
//                if (opMode == Cipher.ENCRYPT_MODE) {
//                    val outputBuffer = param!!.result as? ByteArray
//                    outputBuffer.let { it ->
//                        XposedBridge.log("doFinal data: ${bytesToHex(it!!)}")
//                    }
//                }
//            }
//        })
//    }

    private fun bytesToText(bytes: ByteArray): String {
        return try {
            String(bytes, Charsets.UTF_8)
        } catch (e: Throwable) {
            "ERROR DECODING TO UTF-8: ${e.message}"
        }
    }

    private fun bytesToHex(bytes: ByteArray): String {
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hookGetPackageInfo(lpparam: XC_LoadPackage.LoadPackageParam?) {
        findAndHookMethod(
            "android.app.ApplicationPackageManager",
            lpparam!!.classLoader,
            "getPackageInfo",
            String::class.java, Int::class.java,
            object :
                XC_MethodHook() {

                @SuppressLint("SoonBlockedPrivateApi")
                override fun afterHookedMethod(param: MethodHookParam?) {
                    super.afterHookedMethod(param)
                    val pkg = param!!.args[0] as? String
                    val flag = param.args[1] as? Int ?: 0
                    if (pkg == MODULE_PACKAGE_NAME) return



                    if ((flag == PackageManager.GET_SIGNING_CERTIFICATES) || (flag == PackageManager.GET_SIGNATURES)) {
                        val hookEnable = pref!!.getBoolean(XPrefsKeys.HOOK_STATUS + pkg, false)
                        XposedBridge.log("HookPackage Enable: $hookEnable , for $pkg")
                        if (!hookEnable) return

                        val pkgInfo = param.result as? PackageInfo ?: return
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            hookSignature(pkgInfo, pkg!!)
                        }
                    }
                }
            })
    }

    fun hookGetPackageArchiveInfo(lpparam: XC_LoadPackage.LoadPackageParam?) {
        findAndHookMethod(
            "android.content.pm.PackageManager",
            lpparam!!.classLoader,
            "getPackageArchiveInfo",
            String::class.java,
            Int::class.java,
            object :
                XC_MethodHook() {

                override fun afterHookedMethod(param: MethodHookParam?) {
                    super.afterHookedMethod(param)
                    val flag = param!!.args[1] as? Int ?: 0
                    val pkgInfo = param.result as? PackageInfo ?: return
                    if (pkgInfo.packageName == MODULE_PACKAGE_NAME) return

                    if ((flag == PackageManager.GET_SIGNING_CERTIFICATES) || (flag == PackageManager.GET_SIGNATURES)) {
                        val hookEnable =
                            pref!!.getBoolean(XPrefsKeys.HOOK_STATUS + pkgInfo.packageName, false)
                        XposedBridge.log("HookGetPackageInfo Enable: $hookEnable , for $pkgInfo.packageName")
                        if (!hookEnable) return


                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            hookApplicationInfo(pkgInfo, pkgInfo.packageName!!)
                        }
                    }
                }
            })
    }


    @RequiresApi(Build.VERSION_CODES.P)
    fun hookApplicationInfo(pkgInfo: PackageInfo, pkg: String) {
        val storedBase64 = pref!!.getString(XPrefsKeys.KEY_ORIGINAL_SIG + (pkg), null)
        if (storedBase64 == null) return

        try {
            val decoded = Base64.decode(storedBase64, Base64.NO_WRAP)
            val newSignature = Signature(decoded)

            pkgInfo.signatures = arrayOf(newSignature)

        } catch (e: Exception) {
            XposedBridge.log("Exception from hookApplicationInfo: ${e.localizedMessage}")
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    fun hookSignature(pkgInfo: PackageInfo, pkg: String) {

        val storedBase64 = pref!!.getString(XPrefsKeys.KEY_ORIGINAL_SIG + (pkg), null)
        XposedBridge.log("storedBase64: $storedBase64  for $pkg")
        if (storedBase64 == null) return
        try {
            val decoded = Base64.decode(storedBase64, Base64.NO_WRAP)
            val newSig = Signature(decoded)
            var origSignatures: Array<Signature> = pkgInfo.signingInfo!!.apkContentsSigners
            origSignatures[0] = newSig

            val signingDetails =
                XposedHelpers.getObjectField(pkgInfo.signingInfo, "mSigningDetails")

            val targetField: String?
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                targetField = "mSignatures"
            } else {
                targetField = "signatures"
            }
            XposedHelpers.setObjectField(signingDetails, targetField, origSignatures);

            XposedBridge.log("Successfully modified signing info for $pkg ")

        } catch (e: Exception) {
            XposedBridge.log("Error modifying signing info: ${e.message}")
            e.printStackTrace()
        }
    }

    fun hexToBytes(hex: String): ByteArray {
        return ByteArray(hex.length / 2) {
            hex.substring(it * 2, it * 2 + 2).toInt(16).toByte()
        }
    }


    override fun initZygote(startupParam: IXposedHookZygoteInit.StartupParam?) {
        try {
            xposedVersionCode = XposedBridge.getXposedVersion()
        } catch (e: java.lang.Exception) {
            xposedVersionCode = XposedBridge.XPOSED_BRIDGE_VERSION
        }

        MODULE_PATH = startupParam!!.modulePath

        XposedBridge.log("Module Path: " + MODULE_PATH + " xposedVersionCode: " + xposedVersionCode)

        if (xposedVersionCode!! < 93) {

            var dataDir = "data/"
            if (Build.VERSION.SDK_INT > 23) dataDir = "user_de/0/"

            val f =
                File("/data/" + dataDir + MODULE_PACKAGE_NAME + "/shared_prefs/" + PREF_FILE + ".xml")
            pref = XSharedPreferences(f)
            XposedBridge.log("123 " + f.absolutePath)
        } else {
            pref = XSharedPreferences(MODULE_PACKAGE_NAME, PREF_FILE).apply {
                makeWorldReadable()
            }
            XposedBridge.log("124 ")
        }
        XposedBridge.log(" pref : " + pref)
    }
}


