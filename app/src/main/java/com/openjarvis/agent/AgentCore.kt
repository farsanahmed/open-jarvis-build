package com.openjarvis.agent

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Environment
import com.openjarvis.accessibility.JarvisAccessibilityService
import com.openjarvis.accessibility.ScreenReader
import com.openjarvis.graphify.AnalysisEngine
import com.openjarvis.graphify.GraphifyRepository
import com.openjarvis.intelligence.AIAppInteractor
import com.openjarvis.intelligence.AIApps
import com.openjarvis.intelligence.AppAnalyzer
import com.openjarvis.intelligence.ClipboardIntelligence
import com.openjarvis.intelligence.TaskRouter
import com.openjarvis.intelligence.TaskWorkingMemory
import com.openjarvis.llm.UniversalAdapter
import com.openjarvis.mcp.MCPManager
import com.openjarvis.skills.SkillEngine
import com.openjarvis.vision.ScreenshotCapture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class AgentCore(private val context: Context) {

    private val graphifyRepo = GraphifyRepository(context)
    private val analysisEngine = AnalysisEngine(context)
    private val universalAdapter = UniversalAdapter(context)
    private val providerFallback = ProviderFallbackChain(context)
    private val taskRouter = TaskRouter(context)
    private val appAnalyzer = AppAnalyzer(context)
    private val aiAppInteractor = AIAppInteractor(context)
    private val skillEngine = SkillEngine(context)
    private val riskyConfirmation = RiskyActionConfirmation(context)
    private val clipboard = ClipboardIntelligence(context)
    private val mcpManager by lazy { MCPManager(context) }
    private val screenReader: ScreenReader?
        get() = JarvisAccessibilityService.instance?.let(::ScreenReader)

    private var workingMemory = TaskWorkingMemory()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val taskMutex = Mutex()
    private val _state = MutableStateFlow<AgentState>(AgentState.Idle)
    val state: StateFlow<AgentState> = _state

    private var currentJob: Job? = null
    private var currentPackage: String? = null
    private var executionSummary = ""
    private var confirmationHandler: (suspend (RiskyActionConfirmation.ActionPreview) -> Boolean)? = null

    fun isRunning(): Boolean = currentJob?.isActive == true

    fun stopTask() {
        currentJob?.cancel()
        currentJob = null
        if (_state.value is AgentState.Running) _state.value = AgentState.Done("Stopped")
    }

    fun setConfirmationHandler(handler: (suspend (RiskyActionConfirmation.ActionPreview) -> Boolean)?) {
        confirmationHandler = handler
    }

    private val systemPrompt = """
You are Open Jarvis, an Android device-control agent. Return ONLY a valid JSON array.
No explanation or markdown fences. Use the fewest safe actions needed.

AVAILABLE ACTIONS:
open_app      {"action":"open_app","package":"com.package","label":"AppName"}
tap           {"action":"tap","text":"Button text"}
tap_coords    {"action":"tap_coords","x":540,"y":960}
long_press    {"action":"long_press","text":"Element text"}
type          {"action":"type","value":"text to type"}
clear_type    {"action":"clear_type","value":"replacement text"}
swipe         {"action":"swipe","direction":"up|down|left|right","distance":"short|medium|long"}
scroll        {"action":"scroll","direction":"up|down"}
press_back    {"action":"press_back"}
press_home    {"action":"press_home"}
press_recents {"action":"press_recents"}
wait_for      {"action":"wait_for","text":"expected text","timeout_ms":3000}
screenshot    {"action":"screenshot"}
read_screen   {"action":"read_screen"}
extract_text  {"action":"extract_text","outputKey":"page_text"}
ai_prompt     {"action":"ai_prompt","package":"com.openai.chatgpt","prompt":"question","outputKey":"result"}
respond       {"action":"respond","message":"direct answer for the user"}
error         {"action":"error","message":"reason the request cannot be completed"}

CURRENT SCREEN CONTENT: {SCREEN_OCR}
APP SELECTION REASONING: {APP_REASONING}
INSTALLED AI APPS: {AI_APPS}
RECENT MEMORY CONTEXT: {GRAPHIFY_CONTEXT}

RULES:
- Use respond for questions and requests that need no device action.
- Start app-control tasks with open_app and add wait_for to verify the app loaded.
- Never claim an action succeeded without executing and verifying it.
- Keep plans between 1 and 8 actions.
- If a request is unsafe or impossible, return one error action.
""".trimIndent()

    fun executeTask(command: String): Job {
        currentJob?.cancel()
        val job = scope.launch {
            taskMutex.withLock {
                try {
                    workingMemory = TaskWorkingMemory()
                    executionSummary = ""
                    if (command.isBlank()) {
                        _state.value = AgentState.Error("Enter a command first")
                        return@withLock
                    }

                    when (val sanitized = PromptSanitizer.sanitize(command)) {
                        is PromptSanitizer.SanitizeResult.Rejected -> {
                            _state.value = AgentState.Error(sanitized.reason)
                            safeLogTask(command, "rejected: ${sanitized.reason}", 0)
                            return@withLock
                        }
                        else -> Unit
                    }
                    val cleanCommand = when (val sanitized = PromptSanitizer.sanitize(command)) {
                        is PromptSanitizer.SanitizeResult.Suspicious -> sanitized.sanitized
                        is PromptSanitizer.SanitizeResult.Clean -> sanitized.text
                        else -> command
                    }

                    _state.value = AgentState.Running("Analyzing task")
                    skillEngine.ensureLoaded()
                    val skill = skillEngine.findMatch(cleanCommand)
                    if (skill != null) {
                        _state.value = AgentState.Running("Running skill: ${skill.name}")
                        val outcome = executeActions(skill.actionTemplate)
                        runCatching { skillEngine.recordUsage(skill.id, outcome.success) }
                        if (outcome.success) {
                            val message = executionSummary.ifBlank { "Skill ${skill.name} completed" }
                            safeLogTask(cleanCommand, message, 0)
                            _state.value = AgentState.Done(message)
                        } else {
                            safeLogTask(cleanCommand, "failed: ${outcome.message}", 0)
                            _state.value = AgentState.Error(outcome.message)
                        }
                        return@withLock
                    }

                    val plan = taskRouter.analyze(cleanCommand)
                    _state.value = AgentState.Running("Reading screen and memory")
                    val screenText = screenReader?.extractAllText().orEmpty()
                    val memoryContext = graphifyRepo.buildMemoryContext(cleanCommand)
                    val fullSystem = systemPrompt
                        .replace("{SCREEN_OCR}", screenText.take(2000))
                        .replace("{APP_REASONING}", plan.reasoning)
                        .replace("{AI_APPS}", getInstalledAIApps())
                        .replace("{GRAPHIFY_CONTEXT}", memoryContext.ifBlank { "No recent tasks" })

                    _state.value = AgentState.Running("Contacting ${universalAdapter.getProviderName()}")
                    val started = System.currentTimeMillis()
                    val response = providerFallback.completeWithFallback(fullSystem, cleanCommand)
                    val rawJson = response.getOrElse { error ->
                        val message = JarvisErrorTranslator.translate(error, universalAdapter.getProviderName())
                        safeLogTask(cleanCommand, "failed: $message", System.currentTimeMillis() - started)
                        _state.value = AgentState.Error(message)
                        return@withLock
                    }

                    _state.value = AgentState.Running("Validating action plan")
                    val validation = LLMResponseValidator.validate(rawJson)
                    if (!validation.isValid) {
                        val message = "Invalid AI response: ${validation.errors.firstOrNull() ?: "no actions returned"}"
                        safeLogTask(cleanCommand, "failed: $message", 0)
                        _state.value = AgentState.Error(message)
                        return@withLock
                    }

                    val outcome = executeActions(validation.actions)
                    val latency = System.currentTimeMillis() - started
                    if (outcome.success) {
                        val message = executionSummary.ifBlank { "Completed ${validation.actions.size} actions in ${latency}ms" }
                        safeLogTask(cleanCommand, message, latency)
                        runCatching { analysisEngine.analyzeLastTask() }
                        _state.value = AgentState.Done(message)
                    } else {
                        safeLogTask(cleanCommand, "failed: ${outcome.message}", latency)
                        _state.value = AgentState.Error(outcome.message)
                    }
                } catch (cancelled: CancellationException) {
                    if (_state.value is AgentState.Running) _state.value = AgentState.Done("Stopped")
                    throw cancelled
                } catch (error: Exception) {
                    val message = error.message ?: "Unknown execution error"
                    safeLogTask(command, "failed: $message", 0)
                    _state.value = AgentState.Error(message)
                }
            }
        }
        currentJob = job
        job.invokeOnCompletion {
            if (currentJob === job) currentJob = null
        }
        return job
    }

    suspend fun awaitTask(command: String): Result<String> {
        val job = executeTask(command)
        job.join()
        return when (val result = _state.value) {
            is AgentState.Done -> Result.success(result.result)
            is AgentState.Error -> Result.failure(IllegalStateException(result.message))
            else -> Result.failure(IllegalStateException("Task did not complete"))
        }
    }

    suspend fun testConnection(): Result<Long> = universalAdapter.testConnection()
    fun getStateFlow(): StateFlow<AgentState> = state
    fun getCurrentProviderName(): String = universalAdapter.getProviderName()
    suspend fun getAnalyzedAppCount(): Int = appAnalyzer.getAnalyzedCount()
    suspend fun getAIAppCount(): Int = appAnalyzer.getAICount()

    private suspend fun executeActions(actions: List<Action>): ExecutionOutcome {
        for ((index, originalAction) in actions.withIndex()) {
            currentCoroutineContext().ensureActive()
            val action = if (originalAction.packageName == null && originalAction.action == Action.TYPE) {
                originalAction.copy(packageName = currentPackage)
            } else originalAction
            _state.value = AgentState.Running("${action.action} (${index + 1}/${actions.size})")

            if (riskyConfirmation.isEnabled() && riskyConfirmation.shouldConfirm(action)) {
                val handler = confirmationHandler
                    ?: return ExecutionOutcome(false, "Confirmation required for ${action.action}. Open Jarvis and approve the action.")
                val approved = handler(riskyConfirmation.buildPreview(action))
                if (!approved) return ExecutionOutcome(false, "Action cancelled by user")
            }

            val service = JarvisAccessibilityService.instance
            val result = try {
                when (action.action) {
                    Action.OPEN_APP -> {
                        val packageName = action.packageName ?: action.label?.let(::findPackageByLabel)
                            ?: return ExecutionOutcome(false, "App not found: ${action.label ?: "missing label"}")
                        val launched = service?.openAppByPackage(packageName) ?: launchPackage(packageName)
                        if (!launched) return ExecutionOutcome(false, "Could not open $packageName")
                        currentPackage = packageName
                        graphifyRepo.logAppOpened(packageName, action.label ?: packageName)
                        null
                    }
                    Action.TAP -> service.require().tapByText(action.text.require("Tap text")).asFailure("Could not tap ${action.text}")
                    Action.TAP_COORDS -> service.require().tapByCoords(
                        action.x ?: return ExecutionOutcome(false, "Missing x coordinate"),
                        action.y ?: return ExecutionOutcome(false, "Missing y coordinate")
                    ).asFailure("Could not tap coordinates")
                    Action.LONG_PRESS -> service.require().longPress(action.text.require("Long-press text"))
                        .asFailure("Could not long-press ${action.text}")
                    Action.TYPE -> service.require().typeText(action.value.require("Text to type"))
                        .asFailure("Could not type into the focused field")
                    Action.CLEAR_TYPE -> service.require().clearText(action.value.require("Text to type"))
                        .asFailure("Could not replace field text")
                    Action.SWIPE -> service.require().swipe(action.direction ?: "up", action.distance ?: "medium")
                        .asFailure("Swipe failed")
                    Action.SCROLL -> service.require().scroll(action.direction ?: "up").asFailure("Scroll failed")
                    Action.PRESS_BACK -> service.require().pressBack().asFailure("Back action failed")
                    Action.PRESS_HOME -> service.require().pressHome().asFailure("Home action failed")
                    Action.PRESS_RECENTS -> service.require().pressRecents().asFailure("Recents action failed")
                    Action.WAIT_FOR -> service.require().waitForText(
                        action.text.require("Expected screen text"),
                        action.timeoutMs
                    ).asFailure("Expected text did not appear: ${action.text}")
                    Action.READ_SCREEN, Action.EXTRACT_TEXT -> {
                        val text = screenReader?.extractAllText().orEmpty()
                        if (text.isBlank()) return ExecutionOutcome(false, "No readable screen content. Enable accessibility and try again.")
                        workingMemory.set(action.outputKey ?: "page_text", text)
                        executionSummary = text
                        null
                    }
                    Action.SCREENSHOT -> captureScreenshot()
                    Action.AI_PROMPT -> runAiPrompt(action)
                    Action.RESPOND -> {
                        executionSummary = action.message ?: action.value ?: action.text
                            ?: return ExecutionOutcome(false, "Response action contained no message")
                        null
                    }
                    Action.READ_CLIPBOARD -> {
                        executionSummary = clipboard.read() ?: return ExecutionOutcome(false, "Clipboard is empty")
                        null
                    }
                    Action.WRITE_CLIPBOARD -> {
                        clipboard.write(action.value ?: action.text ?: return ExecutionOutcome(false, "No clipboard text supplied"))
                        executionSummary = "Copied to clipboard"
                        null
                    }
                    Action.MCP_CALL -> runMcpCall(action)
                    Action.ERROR -> return ExecutionOutcome(false, action.message ?: "Task failed")
                    else -> return ExecutionOutcome(false, "Unsupported action: ${action.action}")
                }
            } catch (error: Exception) {
                return ExecutionOutcome(false, error.message ?: "${action.action} failed")
            }
            if (result != null) return ExecutionOutcome(false, result)
            delay(500)
        }
        return ExecutionOutcome(true, executionSummary)
    }

    private suspend fun runAiPrompt(action: Action): String? {
        val packageName = action.packageName ?: return "AI app package missing"
        val meta = AIApps.KNOWN_AI_APPS[packageName] ?: return "Unsupported AI app: $packageName"
        if (!aiAppInteractor.openAIApp(meta)) return "Could not open ${meta.appName}"
        delay(2000)
        if (!aiAppInteractor.typePrompt(action.prompt.require("AI prompt"))) return "Could not enter AI prompt"
        val response = aiAppInteractor.waitForResponse()
        if (response.isBlank()) return "AI app returned no readable response"
        workingMemory.set(action.outputKey ?: "result", response)
        executionSummary = response
        return null
    }

    private suspend fun runMcpCall(action: Action): String? {
        val serverId = action.packageName ?: return "MCP server id missing"
        val toolName = action.text ?: return "MCP tool name missing"
        val arguments = try {
            JSONObject(action.value ?: "{}")
        } catch (error: Exception) {
            return "Invalid MCP arguments: ${error.message}"
        }
        val response = mcpManager.callTool(serverId, toolName, arguments)
        if (response.startsWith("Error") || response == "Server not found") return response
        executionSummary = response
        return null
    }

    private fun captureScreenshot(): String? {
        val bitmap = ScreenshotCapture.getInstance(context).capture()
            ?: return "Screen capture is not authorized. Grant it from Screen Vision first."
        val directory = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
            ?: File(context.filesDir, "pictures")
        directory.mkdirs()
        val output = File(directory, "jarvis-${System.currentTimeMillis()}.png")
        FileOutputStream(output).use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) return "Could not save screenshot"
        }
        executionSummary = output.absolutePath
        return null
    }

    private fun launchPackage(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private fun findPackageByLabel(label: String): String? {
        val apps = context.packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER),
            0
        )
        val normalized = label.lowercase().trim()
        return apps.firstOrNull { resolve ->
            val appLabel = resolve.loadLabel(context.packageManager).toString().lowercase()
            appLabel == normalized || appLabel.contains(normalized) || normalized.contains(appLabel)
        }?.activityInfo?.packageName
    }

    private fun getInstalledAIApps(): String = AIApps.KNOWN_AI_APPS.keys.joinToString(", ")

    private suspend fun safeLogTask(command: String, result: String, latency: Long) {
        runCatching {
            graphifyRepo.logTask(command, result, universalAdapter.getProviderName(), latency)
        }
    }

    private fun JarvisAccessibilityService?.require(): JarvisAccessibilityService =
        this ?: throw IllegalStateException("Accessibility service is not enabled")

    private fun String?.require(label: String): String =
        this ?: throw IllegalArgumentException("$label missing")

    private fun Boolean.asFailure(message: String): String? = if (this) null else message

    private data class ExecutionOutcome(val success: Boolean, val message: String)
}
