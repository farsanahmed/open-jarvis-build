package com.openjarvis

import com.openjarvis.agent.Action
import com.openjarvis.agent.RiskyActionConfirmation
import com.openjarvis.agent.RiskyActionConfirmation.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Plain-JUnit tests for the risky-action safety classifier. These run without
 * Robolectric because classify() is pure.
 */
class RiskyActionTest {

    private fun classify(action: Action, enabled: Boolean = true) =
        RiskyActionConfirmation.classify(action, enabled)

    @Test
    fun typingIntoWhatsAppRequiresConfirmation() {
        val action = Action(Action.TYPE, packageName = "com.whatsapp", value = "hi")
        assertEquals(RiskLevel.HIGH, classify(action))
    }

    @Test
    fun typingIntoCalculatorDoesNot() {
        val action = Action(Action.TYPE, packageName = "com.android.calculator2", value = "1+1")
        assertNull(classify(action))
    }

    @Test
    fun openingWalletRequiresConfirmation() {
        assertEquals(RiskLevel.HIGH, classify(Action(Action.OPEN_APP, packageName = "com.google.android.apps.wallet")))
    }

    @Test
    fun openingSocialAppIsMediumRisk() {
        assertEquals(RiskLevel.MEDIUM, classify(Action(Action.OPEN_APP, packageName = "com.instagram.android")))
    }

    @Test
    fun openingCalculatorIsSafe() {
        assertNull(classify(Action(Action.OPEN_APP, packageName = "com.android.calculator2")))
    }

    @Test
    fun mcpCallAndNotificationReplyAlwaysRequireConfirmation() {
        assertEquals(RiskLevel.HIGH, classify(Action(Action.MCP_CALL, packageName = "home_assistant", text = "lights.on")))
        assertEquals(RiskLevel.HIGH, classify(Action(Action.REPLY_NOTIFICATION, value = "ok")))
    }

    @Test
    fun consequentialTextRequiresConfirmation() {
        assertEquals(RiskLevel.HIGH, classify(Action(Action.RESPOND, message = "send message to John")))
        assertEquals(RiskLevel.HIGH, classify(Action(Action.RESPOND, message = "delete this post")))
        assertEquals(RiskLevel.HIGH, classify(Action(Action.RESPOND, message = "buy the ticket")))
    }

    @Test
    fun benignTextIsSafe() {
        assertNull(classify(Action(Action.RESPOND, message = "what is the weather today")))
    }

    @Test
    fun disabledConfirmationSkipsEverything() {
        assertNull(classify(Action(Action.TYPE, packageName = "com.whatsapp", value = "hi"), enabled = false))
        assertNull(classify(Action(Action.OPEN_APP, packageName = "com.paytm"), enabled = false))
    }

    @Test
    fun clipboardWriteRequiresConfirmation() {
        assertEquals(RiskLevel.HIGH, classify(Action(Action.WRITE_CLIPBOARD, value = "secret")))
    }
}
