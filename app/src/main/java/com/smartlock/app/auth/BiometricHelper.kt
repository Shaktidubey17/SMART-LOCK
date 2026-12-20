package com.smartlock.app.auth

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Wraps the official AndroidX BiometricPrompt API. SMART LOCK never reads, stores or compares
 * fingerprint images or templates itself; the platform performs the match and returns only a
 * success or failure callback.
 */
object BiometricHelper {

    enum class Status { AVAILABLE, NO_HARDWARE, HARDWARE_UNAVAILABLE, NONE_ENROLLED, UNSUPPORTED, UNKNOWN }

    enum class Failure { CANCELLED, LOCKOUT, FAILED, OTHER }

    fun status(context: Context): Status {
        return when (BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> Status.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> Status.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> Status.HARDWARE_UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> Status.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> Status.UNSUPPORTED
            else -> Status.UNKNOWN
        }
    }

    /**
     * Shows the system biometric sheet. The negative button is the in-app PIN fallback, so the
     * user is never stuck if the sensor fails. Must be called from the main thread.
     */
    fun prompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeText: String,
        onSuccess: () -> Unit,
        onFailure: (Failure) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                val failure = when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_CANCELED -> Failure.CANCELLED
                    BiometricPrompt.ERROR_LOCKOUT,
                    BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> Failure.LOCKOUT
                    else -> Failure.OTHER
                }
                onFailure(failure)
            }

            override fun onAuthenticationFailed() {
                // A single non-matching touch. The system keeps the prompt open; nothing to do.
            }
        }
        val prompt = BiometricPrompt(activity, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .setNegativeButtonText(negativeText)
            .build()
        prompt.authenticate(info)
    }
}
