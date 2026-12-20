package com.smartlock.app.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.smartlock.app.data.AppSettings
import com.smartlock.app.ui.screens.AppLockScreen
import com.smartlock.app.ui.screens.DashboardScreen
import com.smartlock.app.ui.screens.FingerprintScreen
import com.smartlock.app.ui.screens.PatternScreen
import com.smartlock.app.ui.screens.PermissionsScreen
import com.smartlock.app.ui.screens.PinScreen
import com.smartlock.app.ui.screens.RecoveryScreen
import com.smartlock.app.ui.screens.ResetConfirmScreen
import com.smartlock.app.ui.screens.Routes
import com.smartlock.app.ui.screens.ScreenLockScreen
import com.smartlock.app.ui.screens.SecurityCenterScreen
import com.smartlock.app.ui.screens.SettingsScreen
import com.smartlock.app.ui.screens.SignatureScreen
import com.smartlock.app.ui.screens.VoiceScreen
import com.smartlock.app.ui.screens.appContainer
import com.smartlock.app.ui.viewmodel.PatternMode
import com.smartlock.app.ui.viewmodel.PinPurpose
import com.smartlock.app.ui.viewmodel.SignatureMode
import com.smartlock.app.ui.viewmodel.VoiceMode

private const val DASHBOARD = "dashboard"
private const val PIN_ROUTE = "pin/{purpose}"
private const val PATTERN_ROUTE = "pattern/{mode}?next={next}"
private const val VOICE_ROUTE = "voice/{mode}?next={next}"
private const val SIGNATURE_ROUTE = "signature/{mode}?next={next}"

private val nextArg = navArgument("next") {
    type = NavType.StringType
    defaultValue = ""
}

/**
 * Navigation graph. Verification screens that lead to a follow-up step (for example
 * "verify old pattern, then create a new one") pass the follow-up as the `next` argument. The
 * follow-up only starts after the verification reports success.
 */
@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val container = appContainer()
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = AppSettings())

    NavHost(
        navController = navController,
        startDestination = DASHBOARD,
        modifier = Modifier.fillMaxSize()
    ) {
        composable(DASHBOARD) {
            DashboardScreen(onNavigate = { navController.navigate(it) })
        }

        composable(
            PIN_ROUTE,
            arguments = listOf(navArgument("purpose") { type = NavType.StringType })
        ) { entry ->
            val purpose = PinPurpose.valueOf(entry.arguments?.getString("purpose")!!.uppercase())
            PinScreen(
                purpose = purpose,
                vibrationEnabled = settings.vibration,
                onDone = {
                    when (purpose) {
                        PinPurpose.RECOVERY_VERIFY -> navController.finishThen("reset")
                        else -> navController.popBackStack()
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(PATTERN_ROUTE, arguments = listOf(navArgument("mode") { type = NavType.StringType }, nextArg)) { entry ->
            val mode = PatternMode.valueOf(entry.arguments?.getString("mode")!!.uppercase())
            val next = entry.arguments?.getString("next").orEmpty()
            PatternScreen(
                mode = mode,
                onDone = { navController.finishThen(if (next.isNotEmpty()) "pattern/$next" else null) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(VOICE_ROUTE, arguments = listOf(navArgument("mode") { type = NavType.StringType }, nextArg)) { entry ->
            val mode = VoiceMode.valueOf(entry.arguments?.getString("mode")!!.uppercase())
            val next = entry.arguments?.getString("next").orEmpty()
            VoiceScreen(
                mode = mode,
                onDone = { navController.finishThen(if (next.isNotEmpty()) "voice/$next" else null) },
                onBack = { navController.popBackStack() },
                onUsePin = { navController.navigate("pin/verify") }
            )
        }

        composable(SIGNATURE_ROUTE, arguments = listOf(navArgument("mode") { type = NavType.StringType }, nextArg)) { entry ->
            val mode = SignatureMode.valueOf(entry.arguments?.getString("mode")!!.uppercase())
            val next = entry.arguments?.getString("next").orEmpty()
            SignatureScreen(
                mode = mode,
                onDone = { navController.finishThen(if (next.isNotEmpty()) "signature/$next" else null) },
                onBack = { navController.popBackStack() }
            )
        }

        composable("fingerprint") {
            FingerprintScreen(onBack = { navController.popBackStack() })
        }

        composable("applock") {
            AppLockScreen(onBack = { navController.popBackStack() })
        }

        composable("screenlock") {
            ScreenLockScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { navController.navigate(it) }
            )
        }

        composable("security") {
            SecurityCenterScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { navController.navigate(it) }
            )
        }

        composable("recovery") {
            RecoveryScreen(
                onBack = { navController.popBackStack() },
                onNavigate = { navController.navigate(it) }
            )
        }

        composable("reset") {
            ResetConfirmScreen(
                onDone = {
                    // Everything was wiped, so return to a fresh dashboard with no stale screens above it.
                    navController.navigate(DASHBOARD) {
                        popUpTo(DASHBOARD) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("permissions") {
            PermissionsScreen(onBack = { navController.popBackStack() })
        }

        composable("settings") {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenPermissions = { navController.navigate("permissions") }
            )
        }
    }
}

/** Pops the current verification screen, then opens [next] if one was requested. */
private fun NavHostController.finishThen(next: String?) {
    popBackStack()
    if (!next.isNullOrEmpty()) navigate(next)
}
