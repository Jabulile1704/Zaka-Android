package com.jabulile.zaka.ui.lock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Asks the phone who is holding it: fingerprint, face, or the screen lock's
 * PIN, pattern or password, whichever the person has set up.
 *
 * Zaka keeps no PIN of its own. One it stored would be one more secret on the
 * device to get wrong, and a forgotten one would lock someone out of their
 * own data with no way back; the phone's own screen lock already has recovery.
 * Weak biometrics are accepted because this guards a view, not a key: nothing
 * is decrypted with the result.
 */
class DeviceAuth(private val activity: FragmentActivity) {

    /** Whether the phone has any screen lock to ask for. */
    fun available(): Boolean =
        BiometricManager.from(activity).canAuthenticate(AUTHENTICATORS) ==
            BiometricManager.BIOMETRIC_SUCCESS

    fun authenticate(title: String, subtitle: String, onSuccess: () -> Unit) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build(),
        )
    }

    private companion object {
        // Weak plus device credential is the one combination supported on
        // every version this app runs on (API 26 and up).
        const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL
    }
}
