package com.lonrad.coachesassistant.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.lonrad.coachesassistant.R

/**
 * Asks for the phone's own unlock (PIN, pattern, password, or a fingerprint or face) before a
 * sensitive action: showing an API key, moving a backup in or out, or deleting data. [onConfirmed]
 * runs only after the unlock succeeds. With no screen lock set there's nothing to check against, so
 * the action goes ahead. If the lock can't be checked right now, the action is refused with a message.
 */
fun Context.confirmDeviceUnlock(title: String, onConfirmed: () -> Unit) {
    val activity = findActivity() as? FragmentActivity ?: return
    if (activity.getSystemService(KeyguardManager::class.java)?.isDeviceSecure != true) {
        onConfirmed()
        return
    }
    val authenticators = unlockAuthenticators()
    if (BiometricManager.from(activity).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
        Toast.makeText(activity, R.string.auth_unavailable, Toast.LENGTH_LONG).show()
        return
    }
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onConfirmed()
    }
    BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback).authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setAllowedAuthenticators(authenticators)
            .build(),
    )
}

/**
 * What [confirmDeviceUnlock] accepts. Android 11 and later can ask for the screen lock alone. Before
 * that, the screen lock can only be offered alongside a fingerprint or face, so those count too.
 */
internal fun unlockAuthenticators(sdkInt: Int = Build.VERSION.SDK_INT): Int =
    if (sdkInt >= Build.VERSION_CODES.R) DEVICE_CREDENTIAL else BIOMETRIC_WEAK or DEVICE_CREDENTIAL

/** The activity this context belongs to, looking through any wrappers, or null. */
fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
