package com.openjarvis.watch

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.PowerManager
import com.openjarvis.accessibility.JarvisAccessibilityService
import com.openjarvis.accessibility.ScreenReader
import com.openjarvis.agent.AgentCore
import com.openjarvis.graphify.GraphifyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class ScreenWatcher private constructor(
    private val context: Context,
    private val agentCore: AgentCore
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var watcherJob: Job? = null

    @Volatile
    private var isActive = false

    private val _state = MutableStateFlow<WatcherState>(WatcherState.Inactive)
    val state: StateFlow<WatcherState> = _state

    private val rules = mutableListOf<WatchRule>()
    private val screenReader: ScreenReader?
        get() = JarvisAccessibilityService.instance?.let(::ScreenReader)
    private val graphifyRepo = GraphifyRepository(context)
    private val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _rulesFlow = MutableStateFlow<List<WatchRule>>(emptyList())
    val rulesFlow: StateFlow<List<WatchRule>> = _rulesFlow

    private val _eventsFlow = MutableStateFlow<List<WatchEvent>>(emptyList())
    val eventsFlow: StateFlow<List<WatchEvent>> = _eventsFlow

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError

    init {
        loadRules()
    }

    fun start() {
        if (isActive) return
        isActive = true
        _lastError.value = null
        watcherJob = scope.launch {
            _state.value = WatcherState.Active
            while (isActive) {
                if (!isScreenOn()) {
                    delay(POLL_INTERVAL_MS)
                    continue
                }
                pollAndEvaluate()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun stop() {
        isActive = false
        watcherJob?.cancel()
        watcherJob = null
        _state.value = WatcherState.Inactive
    }

    private suspend fun pollAndEvaluate() {
        try {
            val screenText = getCurrentScreenText()
            val packageName = getCurrentPackage()
            val battery = getBatteryLevel()
            val now = System.currentTimeMillis()

            rules.filter { it.enabled }.forEachIndexed { index, rule ->
                if (now - rule.lastTriggered < rule.cooldownMs) return@forEachIndexed
                val triggered = when (val trigger = rule.trigger) {
                    is WatchTrigger.TextAppears ->
                        (trigger.packageFilter == null || packageName == trigger.packageFilter) &&
                            screenText.contains(trigger.text, ignoreCase = true)
                    is WatchTrigger.TextContains -> screenText.contains(trigger.keyword, ignoreCase = true)
                    is WatchTrigger.BatteryBelow -> battery >= 0 && battery < trigger.percent
                    is WatchTrigger.AppOpened -> packageName == trigger.packageName
                    is WatchTrigger.TimeReached -> {
                        val calendar = java.util.Calendar.getInstance()
                        calendar.get(java.util.Calendar.HOUR_OF_DAY) == trigger.hour &&
                            calendar.get(java.util.Calendar.MINUTE) == trigger.minute
                    }
                }
                if (!triggered) return@forEachIndexed

                val outcome = executeAction(rule.action)
                val ruleIndex = rules.indexOfFirst { it.id == rule.id }
                if (ruleIndex >= 0) {
                    rules[ruleIndex] = rules[ruleIndex].copy(lastTriggered = now)
                    _rulesFlow.value = rules.toList()
                    persistRules()
                }
                addEvent(rule, outcome)
            }
        } catch (error: Exception) {
            _lastError.value = error.message ?: "Watch evaluation failed"
        }
    }

    private suspend fun executeAction(action: WatchAction): String {
        val outcome = when (val item = action) {
            is WatchAction.TapElement -> {
                val service = JarvisAccessibilityService.instance
                when {
                    service == null -> "Accessibility service unavailable"
                    service.tapByText(item.text) -> "Tapped ${item.text}"
                    else -> "Tap target not found: ${item.text}"
                }
            }
            is WatchAction.RunCommand -> {
                agentCore.executeTask(item.command)
                "Command queued: ${item.command}"
            }
            is WatchAction.SpeakText -> {
                com.openjarvis.voice.VoiceManager(context).speak(item.template)
                "Speech requested: ${item.template}"
            }
            is WatchAction.ShowNotification -> showNotification(item.title, item.body)
        }
        runCatching {
            graphifyRepo.logTask("watch: ${action.javaClass.simpleName}", outcome, "watch", 0)
        }
        return outcome
    }

    private fun addEvent(rule: WatchRule, outcome: String) {
        val event = WatchEvent(rule.id, rule.name, outcome)
        _eventsFlow.value = (listOf(event) + _eventsFlow.value).take(MAX_EVENTS)
    }

    private fun getCurrentScreenText(): String = try {
        screenReader?.extractAllText().orEmpty()
    } catch (_: Exception) {
        ""
    }

    private fun getCurrentPackage(): String? = try {
        JarvisAccessibilityService.instance?.rootInActiveWindow?.packageName?.toString()
    } catch (_: Exception) {
        null
    }

    private fun getBatteryLevel(): Int = try {
        batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    } catch (_: Exception) {
        -1
    }

    private fun isScreenOn(): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return powerManager.isScreenOn
    }

    private fun showNotification(title: String, body: String): String {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return "Notification permission denied"
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Screen Watch", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val notification = android.app.Notification.Builder(context, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(android.app.Notification.BigTextStyle().bigText(body))
            .setSmallIcon(com.openjarvis.R.drawable.ic_notification)
            .setAutoCancel(true)
            .build()
        manager.notify(WATCH_NOTIFICATION_ID, notification)
        return "Notification posted: $title"
    }

    private fun loadRules() {
        rules.clear()
        val saved = prefs.getString(KEY_RULES, null)
        if (saved == null) {
            rules.add(
                WatchRule(
                    id = "skip-youtube-ads",
                    name = "Auto-skip YouTube ads",
                    enabled = true,
                    trigger = WatchTrigger.TextAppears("Skip Ad", "com.google.android.youtube"),
                    action = WatchAction.TapElement("Skip Ad"),
                    cooldownMs = 10_000
                )
            )
            rules.add(
                WatchRule(
                    id = "low-battery-warning",
                    name = "Low battery helper",
                    enabled = true,
                    trigger = WatchTrigger.BatteryBelow(15),
                    action = WatchAction.ShowNotification("Low Battery", "Battery below 15%"),
                    cooldownMs = 3_600_000
                )
            )
            persistRules()
        } else {
            runCatching {
                val array = JSONArray(saved)
                for (index in 0 until array.length()) {
                    val json = array.getJSONObject(index)
                    val trigger = when (json.getString("triggerType")) {
                        "text" -> WatchTrigger.TextContains(json.getString("triggerValue"))
                        "app" -> WatchTrigger.AppOpened(json.getString("triggerValue"))
                        "battery" -> WatchTrigger.BatteryBelow(json.getInt("triggerValue"))
                        "time" -> WatchTrigger.TimeReached(
                            json.getInt("hour"),
                            json.getInt("minute")
                        )
                        else -> WatchTrigger.TextAppears(
                            json.getString("triggerValue"),
                            json.optString("packageFilter").ifBlank { null }
                        )
                    }
                    val action = when (json.getString("actionType")) {
                        "tap" -> WatchAction.TapElement(json.getString("actionValue"))
                        "command" -> WatchAction.RunCommand(json.getString("actionValue"))
                        "notification" -> WatchAction.ShowNotification(
                            json.getString("actionTitle"),
                            json.getString("actionValue")
                        )
                        else -> WatchAction.SpeakText(json.getString("actionValue"))
                    }
                    rules.add(
                        WatchRule(
                            id = json.getString("id"),
                            name = json.getString("name"),
                            enabled = json.optBoolean("enabled", true),
                            trigger = trigger,
                            action = action,
                            cooldownMs = json.optLong("cooldownMs", 30_000),
                            lastTriggered = json.optLong("lastTriggered", 0)
                        )
                    )
                }
            }.onFailure { error ->
                _lastError.value = "Saved rules could not be read: ${error.message}"
            }
        }
        _rulesFlow.value = rules.toList()
    }

    private fun persistRules() {
        val array = JSONArray()
        rules.forEach { rule ->
            val triggerType: String
            val triggerValue: String
            var hour = 0
            var minute = 0
            var packageFilter = ""
            when (val trigger = rule.trigger) {
                is WatchTrigger.TextContains -> {
                    triggerType = "text"
                    triggerValue = trigger.keyword
                }
                is WatchTrigger.AppOpened -> {
                    triggerType = "app"
                    triggerValue = trigger.packageName
                }
                is WatchTrigger.BatteryBelow -> {
                    triggerType = "battery"
                    triggerValue = trigger.percent.toString()
                }
                is WatchTrigger.TimeReached -> {
                    triggerType = "time"
                    triggerValue = ""
                    hour = trigger.hour
                    minute = trigger.minute
                }
                is WatchTrigger.TextAppears -> {
                    triggerType = "appears"
                    triggerValue = trigger.text
                    packageFilter = trigger.packageFilter.orEmpty()
                }
            }
            val actionType: String
            val actionValue: String
            var actionTitle = ""
            when (val action = rule.action) {
                is WatchAction.TapElement -> {
                    actionType = "tap"
                    actionValue = action.text
                }
                is WatchAction.RunCommand -> {
                    actionType = "command"
                    actionValue = action.command
                }
                is WatchAction.SpeakText -> {
                    actionType = "speak"
                    actionValue = action.template
                }
                is WatchAction.ShowNotification -> {
                    actionType = "notification"
                    actionValue = action.body
                    actionTitle = action.title
                }
            }
            array.put(
                JSONObject()
                    .put("id", rule.id)
                    .put("name", rule.name)
                    .put("enabled", rule.enabled)
                    .put("triggerType", triggerType)
                    .put("triggerValue", triggerValue)
                    .put("hour", hour)
                    .put("minute", minute)
                    .put("packageFilter", packageFilter)
                    .put("actionType", actionType)
                    .put("actionValue", actionValue)
                    .put("actionTitle", actionTitle)
                    .put("cooldownMs", rule.cooldownMs)
                    .put("lastTriggered", rule.lastTriggered)
            )
        }
        prefs.edit().putString(KEY_RULES, array.toString()).apply()
    }

    fun addRule(rule: WatchRule) {
        if (rules.any { it.id == rule.id }) {
            _lastError.value = "A rule with this id already exists"
            return
        }
        rules.add(rule)
        _rulesFlow.value = rules.toList()
        persistRules()
    }

    fun removeRule(id: String) {
        rules.removeAll { it.id == id }
        _rulesFlow.value = rules.toList()
        persistRules()
    }

    fun toggleRule(id: String, enabled: Boolean) {
        val index = rules.indexOfFirst { it.id == id }
        if (index >= 0) {
            rules[index] = rules[index].copy(enabled = enabled)
            _rulesFlow.value = rules.toList()
            persistRules()
        }
    }

    fun clearEvents() {
        _eventsFlow.value = emptyList()
    }

    fun getActiveRuleCount(): Int = rules.count { it.enabled }

    companion object {
        const val POLL_INTERVAL_MS = 2000L
        const val WATCH_NOTIFICATION_ID = 2001
        private const val CHANNEL_ID = "watch_channel"
        private const val PREFS_NAME = "screen_watch_rules"
        private const val KEY_RULES = "rules_json"
        private const val MAX_EVENTS = 50

        @Volatile
        private var instance: ScreenWatcher? = null

        fun getInstance(context: Context, agentCore: AgentCore): ScreenWatcher {
            return instance ?: synchronized(this) {
                instance ?: ScreenWatcher(context.applicationContext, agentCore).also { instance = it }
            }
        }
    }

    sealed class WatcherState {
        object Inactive : WatcherState()
        object Active : WatcherState()
        object Paused : WatcherState()
    }
}

data class WatchEvent(
    val ruleId: String,
    val ruleName: String,
    val outcome: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class WatchRule(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val trigger: WatchTrigger,
    val action: WatchAction,
    val cooldownMs: Long = 30_000,
    val lastTriggered: Long = 0
)

sealed class WatchTrigger {
    data class TextAppears(val text: String, val packageFilter: String? = null) : WatchTrigger()
    data class TextContains(val keyword: String) : WatchTrigger()
    data class BatteryBelow(val percent: Int) : WatchTrigger()
    data class AppOpened(val packageName: String) : WatchTrigger()
    data class TimeReached(val hour: Int, val minute: Int) : WatchTrigger()
}

sealed class WatchAction {
    data class TapElement(val text: String) : WatchAction()
    data class RunCommand(val command: String) : WatchAction()
    data class SpeakText(val template: String) : WatchAction()
    data class ShowNotification(val title: String, val body: String) : WatchAction()
}
