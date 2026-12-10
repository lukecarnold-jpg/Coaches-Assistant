package com.lonrad.coachesassistant.ui

import android.app.KeyguardManager
import android.hardware.biometrics.BiometricManager as PlatformBiometricManager
import androidx.biometric.BiometricManager
import androidx.fragment.app.FragmentActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBiometricManager
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class DeviceAuthTest {

    private val activity = Robolectric.buildActivity(FragmentActivity::class.java).setup().get()

    private fun setScreenLock(set: Boolean) {
        shadowOf(activity.getSystemService(KeyguardManager::class.java)).setIsDeviceSecure(set)
    }

    /** Asks for the unlock, and returns whether the action went ahead straight away. */
    private fun confirm(): Boolean {
        var confirmed = false
        activity.confirmDeviceUnlock("Confirm it's you") { confirmed = true }
        ShadowLooper.idleMainLooper()
        return confirmed
    }

    /** Whether the unlock prompt is up: the biometric library hosts it in a fragment of its own. */
    private fun promptShown() = activity.supportFragmentManager.fragments.any { it.javaClass.name.startsWith("androidx.biometric.") }

    // Android 8 to 10 can't ask for the screen lock alone, which used to make these actions do nothing there.
    @Test
    @Config(sdk = [26])
    fun withAScreenLock_onAndroid8_theUnlockIsAskedFor() {
        setScreenLock(true)

        assertFalse(confirm())
        assertTrue(promptShown())
        assertNull(ShadowToast.getLatestToast())
    }

    @Test
    @Config(sdk = [29])
    fun withAScreenLock_onAndroid10_theUnlockIsAskedFor() {
        setScreenLock(true)

        assertFalse(confirm())
        assertTrue(promptShown())
        assertNull(ShadowToast.getLatestToast())
    }

    @Test
    @Config(sdk = [30])
    fun withAScreenLock_onAndroid11_theUnlockIsAskedFor() {
        setScreenLock(true)

        assertFalse(confirm())
        assertTrue(promptShown())
    }

    @Test
    @Config(sdk = [26])
    fun withNoScreenLock_onAndroid8_theActionGoesAhead() {
        setScreenLock(false)

        assertTrue(confirm())
        assertFalse(promptShown())
    }

    @Test
    @Config(sdk = [30])
    fun withNoScreenLock_onAndroid11_theActionGoesAhead() {
        setScreenLock(false)

        assertTrue(confirm())
        assertFalse(promptShown())
    }

    @Test
    @Config(sdk = [30])
    fun whenTheLockCantBeChecked_theActionIsRefusedWithAMessage() {
        setScreenLock(true)
        Shadow.extract<ShadowBiometricManager>(activity.getSystemService(PlatformBiometricManager::class.java)).setCanAuthenticate(false)

        assertFalse(confirm())
        assertFalse(promptShown())
        assertNotNull(ShadowToast.getLatestToast())
        assertEquals("Couldn't check your screen lock, so this wasn't done. Please try again.", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun beforeAndroid11_aFingerprintOrFaceCanAlsoUnlock() {
        val weakOrLock = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        assertEquals(weakOrLock, unlockAuthenticators(sdkInt = 26))
        assertEquals(weakOrLock, unlockAuthenticators(sdkInt = 29))
        assertEquals(BiometricManager.Authenticators.DEVICE_CREDENTIAL, unlockAuthenticators(sdkInt = 30))
    }
}
