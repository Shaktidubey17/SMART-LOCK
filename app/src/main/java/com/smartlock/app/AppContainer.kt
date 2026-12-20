package com.smartlock.app

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.smartlock.app.data.AppLockDatabase
import com.smartlock.app.data.AppLockRepository
import com.smartlock.app.data.AuthRepository
import com.smartlock.app.data.SecureVault
import com.smartlock.app.data.SettingsRepository
import com.smartlock.app.security.KeystoreCipher

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "smartlock_settings")
private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "smartlock_vault")

/** Manual dependency container. Created once in [SmartLockApp]. */
class AppContainer(context: Context) {
    private val cipher = KeystoreCipher()
    val settings = SettingsRepository(context.settingsDataStore)
    val vault = SecureVault(context.vaultDataStore, cipher)
    val auth = AuthRepository(vault, settings)
    val appLocks = AppLockRepository(AppLockDatabase.create(context).protectedAppDao())
}
