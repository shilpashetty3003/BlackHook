package com.example.blackhook.data.utils

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Base64
import android.util.Log

object Helper {

    const val TAG = "Helper"
    fun extractSignatureBytes(info: PackageInfo): ByteArray? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo ?: return null
            Log.i(TAG, "Check Multiple Signature:  " + signingInfo.hasMultipleSigners())

            val signatures = when {
                signingInfo.hasMultipleSigners() ->
                    signingInfo.apkContentsSigners

                else ->
                    signingInfo.signingCertificateHistory
            }
            signatures.firstOrNull()?.toByteArray()
        } else {
            info.signatures?.firstOrNull()?.toByteArray()
        }
    }

    fun extractOriginalSignature(context: Context, packageName: String): String {
        val pkgInfo = context.packageManager.getPackageInfo(
            packageName,
            PackageManager.GET_SIGNING_CERTIFICATES
        )
        val sigByte = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo ?: return ""
            Log.i(TAG, "Check Multiple Signature:  " + signingInfo.hasMultipleSigners())

            val signatures = when {
                signingInfo.hasMultipleSigners() ->
                    signingInfo.apkContentsSigners

                else ->
                    signingInfo.signingCertificateHistory
            }
            signatures.firstOrNull()?.toByteArray()
        } else {
            pkgInfo.signatures?.firstOrNull()?.toByteArray()
        }
        return Base64.encodeToString(sigByte, Base64.NO_WRAP)
    }
}