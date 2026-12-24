package com.sneezerray.search.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Parent authentication for Kids Mode using biometrics with Android device-credential fallback.
 * Rate limiting and temporary lockouts are enforced by Android's BiometricPrompt / Keyguard.
 * No PIN is collected or stored by Search.
 */
object ParentAuthManager {

    private val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun canAuthenticate(context: Context): Boolean {
        return BiometricManager.from(context).canAuthenticate(authenticators) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!canAuthenticate(activity)) {
            onError("Set up a device PIN, pattern, password or biometric unlock in Android Settings to manage Kids Mode.")
            return
        }
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    // Android enforces rate limiting and lockout after repeated failures.
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Parent authentication")
            .setSubtitle("Confirm to change Kids Mode controls")
            .setAllowedAuthenticators(authenticators)
            .setConfirmationRequired(false)
            .build()
        runCatching { prompt.authenticate(info) }
            .onFailure { onError("Parent authentication is unavailable on this device.") }
    }
}
