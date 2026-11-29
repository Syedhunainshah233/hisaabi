package com.syedhunain.hisaabi.util

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.syedhunain.hisaabi.ui.Str

/** Fingerprint / face unlock on top of the PIN. The PIN always keeps working. */
object Bio {
    // Android 10+ only: older phones use the library's own fingerprint dialog, which needs an
    // AppCompat theme that Hisaabi does not use (it would crash there).
    fun available(ctx: Context): Boolean = Build.VERSION.SDK_INT >= 29 && runCatching {
        BiometricManager.from(ctx).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)

    fun prompt(activity: FragmentActivity, s: Str, onSuccess: () -> Unit) {
        runCatching {
            val prompt = BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onSuccess()
                    }
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Hisaabi")
                .setSubtitle(s.bioSubtitle)
                .setNegativeButtonText(s.usePin)
                .setAllowedAuthenticators(BIOMETRIC_WEAK)
                .build()
            prompt.authenticate(info)
        }
    }
}
