package com.smartlock.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlock.app.data.AppSettings
import com.smartlock.app.data.AuthMethod
import com.smartlock.app.ui.navigation.AppNavHost
import com.smartlock.app.ui.screens.UnlockFlow
import com.smartlock.app.ui.theme.SmartLockTheme
import com.smartlock.app.ui.theme.SlBackground
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** App-wide session lock. Locks again when SMART LOCK has been in the background for a while. */
object SessionLock {
    private const val RELOCK_AFTER_MS = 30_000L

    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private var backgroundedAt: Long = 0L

    fun unlock() {
        _locked.value = false
    }

    fun onBackgrounded() {
        backgroundedAt = System.currentTimeMillis()
    }

    fun onForegrounded() {
        if (backgroundedAt != 0L && System.currentTimeMillis() - backgroundedAt > RELOCK_AFTER_MS) {
            _locked.value = true
        }
        backgroundedAt = 0L
    }
}

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val container = (application as SmartLockApp).container
            val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val locked by SessionLock.locked.collectAsStateWithLifecycle()
            var pinExists by remember { mutableStateOf<Boolean?>(null) }

            LaunchedEffect(Unit) {
                val has = container.auth.hasPin()
                pinExists = has
                // Until a PIN exists there is nothing to unlock with, so the app opens directly.
                if (!has) SessionLock.unlock()
            }

            SmartLockTheme(themeMode = settings.theme) {
                when {
                    pinExists == null -> Box(Modifier.fillMaxSize().background(SlBackground))
                    locked && pinExists == true -> UnlockFlow(
                        title = stringResource(R.string.unlock_title),
                        allowed = (listOf(settings.defaultAuth) + AuthMethod.entries).distinct(),
                        onUnlocked = { SessionLock.unlock() },
                        onNothingAvailable = { SessionLock.unlock() }
                    )
                    else -> AppNavHost()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        SessionLock.onForegrounded()
    }

    override fun onStop() {
        SessionLock.onBackgrounded()
        super.onStop()
    }
}
