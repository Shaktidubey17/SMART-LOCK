package com.smartlock.app.applock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.OnBackPressedCallback
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlock.app.R
import com.smartlock.app.SmartLockApp
import com.smartlock.app.data.AppSettings
import com.smartlock.app.data.AuthMethod
import com.smartlock.app.ui.screens.UnlockFlow
import com.smartlock.app.ui.theme.SmartLockTheme

/**
 * Full-screen gate shown over an app the user chose to protect.
 *
 * Only the unlock methods the user selected for App Lock are offered, plus the PIN as a fallback.
 * Success is recorded for this package only, and it is forgotten when the user leaves that app.
 * Back never reveals the protected app: it sends the user to the home screen instead.
 */
class LockGateActivity : FragmentActivity() {

    private var targetPackage by mutableStateOf("")
    private var targetLabel by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyIntent(intent)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHome()
            }
        })

        setContent {
            val container = (application as SmartLockApp).container
            val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val title = stringResource(R.string.applock_gate_title, targetLabel.ifBlank { targetPackage })

            SmartLockTheme(themeMode = settings.theme) {
                UnlockFlow(
                    title = title,
                    allowed = listOf(settings.appLockAuth, AuthMethod.PIN),
                    onUnlocked = {
                        UnlockRegistry.unlock(targetPackage)
                        finish()
                    },
                    onNothingAvailable = { goHome() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        applyIntent(intent)
    }

    private fun applyIntent(intent: Intent?) {
        val pkg = intent?.getStringExtra(EXTRA_PACKAGE).orEmpty()
        targetPackage = pkg
        targetLabel = runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("")
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
        finish()
    }

    companion object {
        private const val EXTRA_PACKAGE = "com.smartlock.app.extra.TARGET_PACKAGE"

        fun launch(context: Context, packageName: String) {
            val intent = Intent(context, LockGateActivity::class.java)
                .putExtra(EXTRA_PACKAGE, packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
