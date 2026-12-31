package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aaasolusi.gate.AaaSolusiGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AaaSolusiGateRobolectricTest {

    @Test
    fun `gate preserves exact Firebase RTDB endpoints and url encoding`() {
        val base = "https://gpstracking-3c31a-default-rtdb.asia-southeast1.firebasedatabase.app"
        assertEquals("$base/config.json", AaaSolusiGate.getConfigUrl())
        assertEquals("$base/app_update.json", AaaSolusiGate.getUpdateUrl())
        assertEquals("$base/keys/WARKOPEDIA.json", AaaSolusiGate.getLicenseUrl("WARKOPEDIA"))
    }

    @Test
    fun `gate email id and sha256 hashing match smali specification`() {
        val idLower = AaaSolusiGate.emailToId("user@gmail.com")
        val idUpper = AaaSolusiGate.emailToId("  USER@GMAIL.COM ")
        assertEquals(24, idLower.length)
        assertEquals(idLower, idUpper)
        assertEquals(AaaSolusiGate.sha256Hex("user@gmail.com").substring(0, 24), idLower)
    }

    @Test
    fun `gate clearSavedSession clears both gate and app license preferences`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("aaasolusi_gate_pref", Context.MODE_PRIVATE)
            .edit()
            .putString("saved_license_key", "WARKOPEDIA")
            .putString("saved_email_user", "demo@gmail.com")
            .putString("saved_email_hash", "abc123")
            .commit()
        context.getSharedPreferences("aksya_license_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("license_key", "WARKOPEDIA")
            .putBoolean("is_licensed", true)
            .commit()

        AaaSolusiGate.clearSavedSession(context)

        val gatePrefs = context.getSharedPreferences("aaasolusi_gate_pref", Context.MODE_PRIVATE)
        val appPrefs = context.getSharedPreferences("aksya_license_prefs", Context.MODE_PRIVATE)
        assertEquals("", gatePrefs.getString("saved_license_key", ""))
        assertEquals("", gatePrefs.getString("saved_email_user", ""))
        assertEquals("", gatePrefs.getString("saved_email_hash", ""))
        assertFalse(appPrefs.getBoolean("is_licensed", false))
        assertTrue(AaaSolusiGate.isExpired(1_000L))
        assertFalse(AaaSolusiGate.isExpired(0L))
    }
}
