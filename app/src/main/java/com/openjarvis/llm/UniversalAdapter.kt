package com.openjarvis.llm

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.openjarvis.llm.providers.*
import com.openjarvis.local.ModelManager

data class ProviderSettings(
    val name: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String
)

class UniversalAdapter(private val context: Context) {

    private val prefs: SharedPreferences
    private val encryptedPreferences: Boolean
    private val credentialStore by lazy { SecureCredentialStore(context.applicationContext) }

    init {
        val created = createPrefs(context)
        prefs = created.first
        encryptedPreferences = created.second
    }

    private fun createPrefs(context: Context): Pair<SharedPreferences, Boolean> {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "jarvis_encrypted_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            ) to true
        } catch (_: Exception) {
            // Non-secret preferences remain usable. API keys use AndroidKeyStore directly.
            context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE) to false
        }
    }

    fun getActiveProvider(): LLMProvider = createProvider(getProviderSettings(getProviderName()))

    fun getProvider(name: String): LLMProvider = createProvider(getProviderSettings(name))

    fun createProvider(settings: ProviderSettings): LLMProvider {
        val model = settings.model.ifBlank { getDefaultModel(settings.name) }
        return when (settings.name) {
            "Groq" -> GroqProvider(settings.apiKey, model)
            "Google Gemini", "gemini" -> GeminiProvider(settings.apiKey, model)
            "OpenRouter" -> OpenRouterProvider(settings.apiKey, model)
            "Anthropic Claude" -> AnthropicProvider(settings.apiKey, model)
            "OpenAI" -> OpenAIProvider(settings.apiKey, model)
            "Ollama (Local)" -> OllamaProvider(
                settings.baseUrl.ifBlank { getDefaultBaseUrl(settings.name) },
                model
            )
            "LM Studio (Local)" -> CustomProvider(
                settings.baseUrl.ifBlank { getDefaultBaseUrl(settings.name) },
                settings.apiKey,
                model
            )
            "Local (LlamaCpp)" -> {
                val manager = getModelManager(context)
                val tier = manager.getDownloadedTier() ?: ModelManager.ModelTier.MINIMUM
                LlamaProvider(
                    manager.getModelPath(tier),
                    model,
                    settings.baseUrl.ifBlank { getDefaultBaseUrl(settings.name) }
                )
            }
            "Custom" -> CustomProvider(settings.baseUrl, settings.apiKey, model)
            else -> throw IllegalArgumentException("Unsupported provider: ${settings.name}")
        }
    }

    suspend fun complete(systemPrompt: String, userMessage: String): Result<String> =
        getActiveProvider().complete(systemPrompt, userMessage)

    suspend fun testConnection(): Result<Long> = testGeneration(getActiveProvider())

    suspend fun testConnection(settings: ProviderSettings): Result<Long> {
        if (requiresApiKey(settings.name) && settings.apiKey.isBlank()) {
            return Result.failure(IllegalArgumentException("API key required for ${settings.name}"))
        }
        if (usesBaseUrl(settings.name) && settings.baseUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("Base URL required for ${settings.name}"))
        }
        return testGeneration(createProvider(settings))
    }

    private suspend fun testGeneration(provider: LLMProvider): Result<Long> {
        val started = System.currentTimeMillis()
        return provider.complete(
            "You are a connectivity check. Reply with exactly OK.",
            "Reply OK"
        ).fold(
            onSuccess = { text ->
                if (text.isBlank()) {
                    Result.failure(IllegalStateException("Provider returned an empty response"))
                } else {
                    Result.success(System.currentTimeMillis() - started)
                }
            },
            onFailure = { Result.failure(it) }
        )
    }

    fun getProviderSettings(name: String): ProviderSettings {
        val prefix = keyPrefix(name)
        val activeName = getProviderName()
        val legacyActive = activeName == name
        val plainScopedKey = prefs.getString("${prefix}_api_key", null)
        val plainLegacyKey = if (legacyActive) prefs.getString("provider_api_key", null) else null
        val plainKey = plainScopedKey ?: plainLegacyKey

        if (!encryptedPreferences && !plainKey.isNullOrBlank()) {
            // Migrate keys written by older versions instead of leaving them plaintext.
            runCatching {
                credentialStore.put("${prefix}_api_key", plainKey)
                prefs.edit()
                    .remove("${prefix}_api_key")
                    .remove("provider_api_key")
                    .apply()
            }
        }

        val apiKey = if (encryptedPreferences) {
            plainKey ?: ""
        } else {
            runCatching { credentialStore.get("${prefix}_api_key") }.getOrElse { plainKey ?: "" }
        }
        val baseUrl = prefs.getString("${prefix}_base_url", null)
            ?: if (legacyActive) prefs.getString("provider_base_url", null) else null
        val model = prefs.getString("${prefix}_model", null)
            ?: if (legacyActive) prefs.getString("provider_model", null) else null

        return ProviderSettings(
            name = name,
            baseUrl = baseUrl ?: getDefaultBaseUrl(name),
            apiKey = apiKey,
            model = model?.takeIf { it.isNotBlank() } ?: getDefaultModel(name)
        )
    }

    fun saveSettings(name: String, baseUrl: String, apiKey: String, model: String) {
        require(name in AVAILABLE_PROVIDERS) { "Unsupported provider: $name" }
        val prefix = keyPrefix(name)
        if (!encryptedPreferences && apiKey.isNotBlank()) {
            credentialStore.put("${prefix}_api_key", apiKey)
        }

        val editor = prefs.edit()
            .putString("provider_name", name)
            .putString("${prefix}_base_url", baseUrl)
            .putString("${prefix}_model", model)
            .putString("provider_base_url", baseUrl)
            .putString("provider_model", model)
        if (encryptedPreferences) {
            editor
                .putString("${prefix}_api_key", apiKey)
                .putString("provider_api_key", apiKey)
        } else {
            editor.remove("${prefix}_api_key").remove("provider_api_key")
        }
        check(editor.commit()) { "Could not save provider settings" }
    }

    /** True when the active provider has the configuration needed to run. */
    fun hasApiKey(): Boolean {
        val name = getProviderName()
        return !requiresApiKey(name) || getProviderSettings(name).apiKey.isNotBlank()
    }

    fun getModelName(): String = getProviderSettings(getProviderName()).model

    fun getProviderName(): String = prefs.getString("provider_name", "Groq") ?: "Groq"

    fun getProviderBaseUrl(): String = getProviderSettings(getProviderName()).baseUrl

    fun isSecureCredentialStorage(): Boolean = encryptedPreferences || runCatching {
        credentialStore.get("storage_probe")
        true
    }.getOrDefault(false)

    companion object {
        private var modelManager: ModelManager? = null

        val AVAILABLE_PROVIDERS = listOf(
            "Groq",
            "Google Gemini",
            "OpenRouter",
            "Anthropic Claude",
            "OpenAI",
            "Ollama (Local)",
            "LM Studio (Local)",
            "Local (LlamaCpp)",
            "Custom"
        )

        fun requiresApiKey(provider: String): Boolean = provider in setOf(
            "Groq", "Google Gemini", "OpenRouter", "Anthropic Claude", "OpenAI"
        )

        fun usesBaseUrl(provider: String): Boolean = provider in setOf(
            "Ollama (Local)", "LM Studio (Local)", "Local (LlamaCpp)", "Custom"
        )

        fun getDefaultBaseUrl(provider: String): String = when (provider) {
            "Ollama (Local)" -> "http://127.0.0.1:11434"
            "LM Studio (Local)" -> "http://127.0.0.1:1234/v1"
            "Local (LlamaCpp)" -> "http://127.0.0.1:8080"
            else -> ""
        }

        fun getModelManager(context: Context): ModelManager {
            return modelManager ?: synchronized(this) {
                modelManager ?: ModelManager(context.applicationContext).also { modelManager = it }
            }
        }

        fun isLocalModelLoaded(): Boolean = modelManager?.state?.value is ModelManager.ModelState.Loaded

        suspend fun loadLocalModel(tier: ModelManager.ModelTier): Result<Unit> {
            return modelManager?.loadModel(tier)
                ?: Result.failure(IllegalStateException("ModelManager not initialized"))
        }

        fun getDefaultModel(provider: String): String = when (provider) {
            "Groq" -> "llama-3.1-70b-versatile"
            "Google Gemini" -> "gemini-1.5-flash"
            "OpenRouter" -> "meta-llama/llama-3-8b-instruct:free"
            "Anthropic Claude" -> "claude-haiku-4-20250514"
            "OpenAI" -> "gpt-4o-mini"
            "Ollama (Local)" -> "llama3"
            "LM Studio (Local)" -> "local-model"
            "Local (LlamaCpp)" -> "phi3-mini"
            else -> "gpt-4o-mini"
        }

        private fun keyPrefix(provider: String): String =
            "provider_" + provider.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
    }
}
