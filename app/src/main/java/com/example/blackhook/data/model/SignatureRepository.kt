package com.example.blackhook.data.model

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Log
import com.example.blackhook.data.utils.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SignatureRepository(
    private val context: Context,
    private val prefs: XPrefsRepository
) {

    val TAG = javaClass.name

    @SuppressLint("QueryPermissionsNeeded")
    suspend fun getInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        pm.getInstalledPackages(PackageManager.GET_META_DATA)
            .filter { pkg ->
                val flags = pkg.applicationInfo!!.flags
                val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                        (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

                Logger.info(TAG, "getInstalledApps: $isSystem -- ${pkg.packageName}")
                !isSystem
            }
            .map { pkg ->
                AppInfo(
                    appName = pkg.applicationInfo!!.loadLabel(pm).toString(),
                    packageName = pkg.packageName,
                    status = prefs.getStatus(context, pkg.packageName),
                )
            }
//            .sortedBy { it.appName.lowercase() }
    }
}
