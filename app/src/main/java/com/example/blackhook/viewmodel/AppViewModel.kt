package com.example.blackhook.viewmodel

import android.content.Context
import android.system.Os.remove
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.blackhook.data.model.AppDetailsUiState
import com.example.blackhook.data.model.AppInfo
import com.example.blackhook.data.model.AppStatus
import com.example.blackhook.data.model.SignatureRepository
import com.example.blackhook.data.model.XPrefsRepository
import com.example.blackhook.data.utils.Helper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val repo: SignatureRepository,
    private val prefs: XPrefsRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps

    val isLoading = MutableStateFlow(true)
    var selectedApp: AppInfo? = null


    private val _uiState = MutableStateFlow(AppDetailsUiState())
    val uiState: StateFlow<AppDetailsUiState> = _uiState

    private val _searchText = MutableStateFlow("")
    val searchText: StateFlow<String> = _searchText

    private val _selectedFilters = MutableStateFlow(setOf<AppStatus>())
    val selectedFilters: StateFlow<Set<AppStatus>> = _selectedFilters


    fun toggleFilter(status: AppStatus) {
        _selectedFilters.value = _selectedFilters.value.toMutableSet().apply {
            if (contains(status)) remove(status) else add(status)
        }
    }


    val filteredList: StateFlow<List<AppInfo>> =
        combine(_apps, _searchText, _selectedFilters) { list, search, filter ->
            list.filter { app ->
                val matchesSearch =
                    app.appName.contains(search, ignoreCase = true) ||
                            app.packageName.contains(search, ignoreCase = true)

                val matchFilter = if (filter.isEmpty()) true else filter.contains(app.status)

                matchesSearch && matchFilter
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())


    fun loadApps() {
        viewModelScope.launch() {
//            isLoading.value = true
            val list = withContext(Dispatchers.IO) {
                repo.getInstalledApps()
            }
            _apps.value = list
            isLoading.value = false
        }
    }

    fun loadAppDetails(appInfo: AppInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentSig = Helper.extractOriginalSignature(context, appInfo.packageName)
            val originalSig = prefs.getOriginalSignature(appInfo.packageName)
            val hookApplied = prefs.checkHookEnable(appInfo.packageName)

            _uiState.value = AppDetailsUiState(
                appInfo = appInfo,
                currentSignature = currentSig,
                originalSignature = originalSig,
                status = getAppStatus(originalSig, currentSig),
                hookApplied = hookApplied
            )
        }
    }

    fun getAppStatus(
        originalSig: String?,
        currentSig: String?
    ): AppStatus {
        if (originalSig.isNullOrEmpty()) {
            return AppStatus.NOT_SAVED
        }

        return if (originalSig == currentSig) {
            AppStatus.ORIGINAL_SAVED
        } else {
            AppStatus.TAMPERED
        }
    }

    fun saveOriginalSignature() {
        val pkg = _uiState.value.appInfo?.packageName ?: return
        val currentSig = _uiState.value.currentSignature ?: return

        prefs.saveOriginalSignature(pkg, currentSig)

        val newState = _uiState.value.copy(
            originalSignature = currentSig,
            status = AppStatus.ORIGINAL_SAVED
        )
        _uiState.value = newState
    }

    fun applyHook() {
        val pkg = _uiState.value.appInfo?.packageName ?: return

        prefs.enableHookForApp(pkg, true)

        _uiState.value = _uiState.value.copy(hookApplied = true)
    }

    fun removeHook() {
        val pkg = _uiState.value.appInfo?.packageName ?: return

        prefs.enableHookForApp(pkg, false)

        _uiState.value = _uiState.value.copy(hookApplied = false)
    }

    fun removeOriginalSignature() {
        val pkg = _uiState.value.appInfo?.packageName ?: return
        prefs.removeOriginalSignature(pkg)
        _uiState.value = _uiState.value.copy(status = AppStatus.NOT_SAVED, originalSignature = "")
    }

    fun updateSearch(text: String) {
        _searchText.value = text
    }

}
