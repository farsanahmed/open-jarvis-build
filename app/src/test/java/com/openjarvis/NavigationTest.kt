package com.openjarvis

import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.openjarvis.ui.CrashReportActivity
import com.openjarvis.ui.MainActivity
import com.openjarvis.ui.SettingsActivity
import com.openjarvis.ui.onboarding.OnboardingActivity
import com.openjarvis.ui.runBlockedReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Every navigation target must open without throwing, and the Run button must
 * explain itself. Robolectric is not a device: this proves the screens build and
 * their first composition does not crash.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class NavigationTest {

    private fun open(clazz: Class<out android.app.Activity>) {
        val controller = Robolectric.buildActivity(clazz).setup()
        assertNotNull(controller.get())
    }

    @Test
    fun homeOpens() {
        open(MainActivity::class.java)
    }

    @Test
    fun settingsOpens() {
        open(SettingsActivity::class.java)
    }

    @Test
    fun onboardingOpens() {
        open(OnboardingActivity::class.java)
    }

    @Test
    fun crashReportOpens() {
        open(CrashReportActivity::class.java)
    }

    @Test
    fun runIsBlockedWithoutAccessibilityAndKey() {
        val perms = com.openjarvis.ui.Permissions(false, false, false, false, false)
        assertEquals(
            "Turn on the Jarvis accessibility service",
            runBlockedReason(perms, hasApiKey = false)
        )
        assertEquals(
            "Turn on the Jarvis accessibility service",
            runBlockedReason(perms, hasApiKey = true)
        )
    }

    @Test
    fun runIsBlockedWithoutKeyWhenAccessibilityIsOn() {
        val perms = com.openjarvis.ui.Permissions(true, true, true, true, true)
        assertEquals("Add an API key in Settings", runBlockedReason(perms, hasApiKey = false))
    }

    @Test
    fun runIsReadyWhenBothAreSatisfied() {
        val perms = com.openjarvis.ui.Permissions(true, true, true, true, true)
        assertEquals(null, runBlockedReason(perms, hasApiKey = true))
    }

    @Test
    fun everyScreenRouteIsDeclared() {
        val routes = com.openjarvis.ui.Screen.values().map { it.name }
        listOf(
            "Home", "Settings", "Onboarding", "Dashboard", "Skills", "Mcp",
            "Automation", "Memory", "Diagnostics", "Prompts", "Tutorial"
        ).forEach { assertTrue("missing route $it", it in routes) }
    }

    @Test
    fun launcherIntentResolvesToMainActivity() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage("com.openjarvis")
        }
        val resolved = context.packageManager.resolveActivity(intent, 0)
        assertNotNull("launcher intent unresolved", resolved)
        assertEquals("com.openjarvis.ui.MainActivity", resolved!!.activityInfo.name)
    }
}
