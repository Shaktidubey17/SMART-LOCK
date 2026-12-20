package com.smartlock.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.smartlock.app.AppContainer
import com.smartlock.app.applock.InstalledApp
import com.smartlock.app.applock.InstalledAppsProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map
import com.smartlock.app.applock.AppLockService
import com.smartlock.app.data.AuthMethod
import com.smartlock.app.data.AppSettings
import kotlinx.coroutines.flow.Flow

data class AppRow(val app: InstalledApp, val protected: Boolean)

/**
 * Lists launchable apps, marks which are protected, and manages the App Lock unlock method.
 * Only PIN, pattern and fingerprint are offered for app gates; signature and voice are
 * screen-level methods and are not used as app gates.
 */
class AppLockViewModel(
    private val container: AppContainer,
    private val context: android.content.Context
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    val rows: Flow<List<AppRow>> = combine(_apps, container.appLocks.protectedApps, _query) { apps, protectedList, query ->
        val protectedSet = protectedList.filter { it.enabled }.map { it.packageName }.toSet()
        apps.filter { query.isBlank() || it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true) }
            .map { AppRow(it, protectedSet.contains(it.packageName)) }
    }

    val protectedCount: StateFlow<Int> = container.appLocks.protectedApps
        .map { list -> list.count { it.enabled } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val appLockSettings: StateFlow<AppSettings> = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val serviceStatus = AppLockService.status

    init {
        viewModelScope.launch {
            _apps.value = InstalledAppsProvider.load(context)
            _loading.value = false
        }
    }

    fun onQueryChanged(value: String) {
        _query.value = value
    }

    fun setProtected(app: InstalledApp, protect: Boolean) {
        viewModelScope.launch {
            if (protect) {
                container.appLocks.protect(app.packageName, app.label)
            } else {
                container.appLocks.unprotect(app.packageName)
            }
        }
    }

    fun setUnlockMethod(method: AuthMethod) {
        viewModelScope.launch { container.settings.setAppLockAuth(method) }
    }

    companion object {
        /** Methods that can gate an app. Signature and voice are excluded on purpose. */
        val APP_GATE_METHODS = listOf(AuthMethod.PIN, AuthMethod.PATTERN, AuthMethod.FINGERPRINT)

        fun factory(container: AppContainer, context: android.content.Context) = viewModelFactory {
            initializer { AppLockViewModel(container, context.applicationContext) }
        }
    }
}
