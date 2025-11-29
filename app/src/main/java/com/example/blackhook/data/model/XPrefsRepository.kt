package com.example.blackhook.data.model

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.blackhook.data.model.XPrefsKeys.KEY_ORIGINAL_SIG
import com.example.blackhook.data.model.XPrefsKeys.PREF_FILE
import com.example.blackhook.data.utils.Helper
import com.example.blackhook.data.utils.Logger
import de.robv.android.xposed.XSharedPreferences
import java.io.File

class XPrefsRepository(private val context: Context) {


    val TAG = javaClass.name

    @Volatile
    private var prefs: SharedPreferences? = null

    init {
        prefs = context!!.getSharedPreferences(PREF_FILE, Context.MODE_WORLD_READABLE)
    }

    fun saveOriginalSignature(packageName: String, base64Signature: String) {
        prefs!!.edit()
            .putString(XPrefsKeys.KEY_ORIGINAL_SIG + packageName, base64Signature)
            .putString(XPrefsKeys.KEY_STATUS + packageName, AppStatus.ORIGINAL_SAVED.name)
            .apply()
    }

    fun saveStatus(packageName: String, status: AppStatus) {
        prefs!!.edit()
            .putString(XPrefsKeys.KEY_STATUS + packageName, status.name)
            .apply()
    }

    fun enableHookForApp(packageName: String, enabled: Boolean = true) {
        prefs!!.edit().putBoolean(XPrefsKeys.HOOK_STATUS + packageName, enabled).apply()
    }

    fun checkHookEnable(packageName: String): Boolean {
        return prefs!!.getBoolean(XPrefsKeys.HOOK_STATUS + packageName, false)
    }

    fun getOriginalSignature(packageName: String): String? =
        prefs!!.getString(XPrefsKeys.KEY_ORIGINAL_SIG + packageName, "")

    fun removeOriginalSignature(packageName: String) {
        prefs!!.edit().remove(XPrefsKeys.KEY_ORIGINAL_SIG + packageName).apply()
        prefs!!.edit().putString(XPrefsKeys.KEY_STATUS + packageName, AppStatus.NOT_SAVED.name)
            .apply()
    }

    fun getStatus(context: Context, packageName: String): AppStatus {
        val value = prefs!!.getString(XPrefsKeys.KEY_STATUS + packageName, null)

        Logger.info(TAG, "Value from getStatus: $value")
        return when (value) {
            AppStatus.ORIGINAL_SAVED.name -> {
                val originalSignature = getOriginalSignature(packageName)
                if (Helper.extractOriginalSignature(context, packageName)
                        .equals(originalSignature)
                ) AppStatus.ORIGINAL_SAVED
                else AppStatus.TAMPERED
            }

            AppStatus.TAMPERED.name -> AppStatus.TAMPERED
            else -> AppStatus.NOT_SAVED
        }
    }

}
