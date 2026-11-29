package com.openjarvis.agent

/**
 * Rewrites RiskyActionConfirmation.kt with a pure, testable classifier.
 * The instance methods delegate to the companion so behavior is unchanged.
 */
class RiskyActionConfirmation(private val context: android.content.Context) {

    private val prefs = context.getSharedPreferences("risky_prefs", android.content.Context.MODE_PRIVATE)

    fun shouldConfirm(action: Action): Boolean = classify(action, isEnabled()) != null

    fun getRiskLevel(action: Action): RiskLevel = classify(action, enabled = true) ?: RiskLevel.LOW

    fun buildPreview(action: Action): ActionPreview {
        val risk = getRiskLevel(action)
        return ActionPreview(
            riskLevel = risk,
            summary = buildSummary(action),
            details = buildDetails(action),
            canUndo = false
        )
    }

    private fun buildSummary(action: Action): String = when (action.action) {
        Action.TYPE -> "Type into ${action.packageName ?: "current app"}: \"${action.value?.take(40)}\""
        Action.WRITE_CLIPBOARD -> "Copy to clipboard: \"${(action.value ?: action.text ?: "").take(40)}\""
        Action.OPEN_APP -> "Open ${action.label ?: action.packageName}"
        Action.MCP_CALL -> "Call MCP tool ${action.text} on ${action.packageName}"
        Action.REPLY_NOTIFICATION -> "Reply to notification: ${action.value ?: action.text ?: ""}"
        else -> "Execute: ${action.action}"
    }

    private fun buildDetails(action: Action): List<String> = listOfNotNull(
        "This action will interact with ${action.packageName ?: "the current app"}",
        "No action runs until you approve",
        "You can cancel anytime before execution",
        if (getRiskLevel(action) == RiskLevel.HIGH) "HIGH RISK: this can send, publish, pay, or delete" else null
    )

    fun isEnabled(): Boolean = prefs.getBoolean("risky_confirmation_enabled", true)
    fun setEnabled(enabled: Boolean) = prefs.edit().putBoolean("risky_confirmation_enabled", enabled).apply()

    data class ActionPreview(
        val riskLevel: RiskLevel,
        val summary: String,
        val details: List<String>,
        val canUndo: Boolean
    )

    enum class RiskLevel { LOW, MEDIUM, HIGH }

    companion object {
        /**
         * Pure classification: returns the risk level when the action needs
         * confirmation, or null when it is safe to run without asking.
         */
        fun classify(action: Action, enabled: Boolean): RiskLevel? {
            if (!enabled) return null
            return when (action.action) {
                Action.TYPE, Action.WRITE_CLIPBOARD -> {
                    val packageName = action.packageName
                    when {
                        packageName == null || packageName in messagingPackages -> RiskLevel.HIGH
                        else -> null
                    }
                }
                Action.OPEN_APP -> {
                    val pkg = action.packageName ?: return null
                    when {
                        pkg in financialPackages -> RiskLevel.HIGH
                        pkg in socialPackages -> RiskLevel.MEDIUM
                        else -> null
                    }
                }
                Action.MCP_CALL, Action.REPLY_NOTIFICATION -> RiskLevel.HIGH
                else -> if (isConsequentialText(action)) RiskLevel.HIGH else null
            }
        }

        fun isConsequentialText(action: Action): Boolean {
            val text = (action.value ?: action.text ?: action.message ?: action.prompt ?: "").lowercase()
            if (text.isBlank()) return false
            val verbs = listOf("send", "post", "publish", "delete", "remove", "buy", "purchase", "pay", "call", "dial", "message")
            val targets = listOf("message", "sms", "email", "post", "tweet", "comment", "story")
            val destructiveVerbs = setOf("delete", "remove", "buy", "purchase", "pay")
            val verb = verbs.firstOrNull { text.contains(it) } ?: return false
            return text.contains(targets) || verb in destructiveVerbs
        }

        private fun String.contains(list: List<String>): Boolean = list.any { contains(it) }

        private val messagingPackages = listOf(
            "com.whatsapp",
            "com.google.android.apps.messaging",
            "com.instagram.android",
            "com.facebook.orca",
            "org.telegram.messenger",
            "com.discord"
        )

        private val financialPackages = listOf(
            "com.google.android.apps.wallet",
            "com.paytm",
            "com.phonepe",
            "com.razorpay"
        )

        private val socialPackages = listOf(
            "com.instagram.android",
            "com.twitter.android",
            "com.facebook.katana",
            "com.snapchat.android",
            "com.tiktok"
        )
    }
}
