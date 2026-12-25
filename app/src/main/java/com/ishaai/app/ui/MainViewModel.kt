package com.ishaai.app.ui

import android.app.Application
import androidx.lifecycle.*
import com.ishaai.app.core.*
import com.ishaai.app.gemini.GeminiClient
import com.ishaai.app.phonecontrol.ActionEngine
import com.ishaai.app.security.ApiKeyStore
import com.ishaai.app.voice.VoiceEngine
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject

data class UiState(
    val status: String = "Ready",
    val log: List<String> = emptyList(),
    val hasKey: Boolean = false
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val keys = ApiKeyStore(app)
    private val prefs = app.getSharedPreferences("99ai_local_memory", 0)
    private val gemini = GeminiClient()
    private val voice = VoiceEngine(app)
    private val engine = ActionEngine(app)
    private val history = mutableListOf<Pair<String, String>>()
    private var job: Job? = null

    private val _state = MutableStateFlow(
        UiState(
            status = "Ready",
            log = loadLog(),
            hasKey = keys.load().isNotEmpty()
        )
    )
    val state = _state.asStateFlow()

    init { loadHistory() }

    fun saveKey(key: String) {
        keys.save(key.trim())
        _state.update { it.copy(hasKey = key.isNotBlank()) }
        status(if (key.isBlank()) "API key removed" else "API key saved securely")
    }

    private fun status(s: String) = _state.update { it.copy(status = s) }

    private fun log(line: String) {
        _state.update { it.copy(log = (it.log + line).takeLast(100)) }
        persistLog()
    }

    private fun persistLog() {
        val array = JSONArray()
        _state.value.log.forEach { array.put(it) }
        prefs.edit().putString("chat_log", array.toString()).apply()
    }

    private fun loadLog(): List<String> = runCatching {
        val a = JSONArray(prefs.getString("chat_log", "[]"))
        (0 until a.length()).map { a.getString(it) }.takeLast(100)
    }.getOrDefault(emptyList())

    private fun persistHistory() {
        val a = JSONArray()
        history.takeLast(12).forEach { (u, assistant) ->
            a.put(JSONObject().put("user", u).put("assistant", assistant))
        }
        prefs.edit().putString("conversation_memory", a.toString()).apply()
    }

    private fun loadHistory() {
        runCatching {
            val a = JSONArray(prefs.getString("conversation_memory", "[]"))
            for (i in 0 until a.length()) {
                val item = a.getJSONObject(i)
                history.add(item.optString("user") to item.optString("assistant"))
            }
        }
    }

    fun clearMemory() {
        job?.cancel()
        history.clear()
        prefs.edit().remove("conversation_memory").remove("chat_log").apply()
        _state.update { it.copy(log = emptyList(), status = "Local chat memory cleared") }
    }

    fun listen() {
        job?.cancel()
        status("Listening…")
        voice.listen(::handle, ::status)
    }

    fun stop() {
        job?.cancel()
        voice.stop()
        status("Stopped — pending actions cancelled")
    }

    fun handle(input: String, model: String = "gemini-3.5-flash-lite") {
        val prompt = input.trim()
        if (prompt.isEmpty()) return
        log("You: $prompt")
        if (isStop(prompt)) return stop()
        job?.cancel()
        job = viewModelScope.launch {
            status("99 AI is thinking…")
            try {
                val apiKey = keys.load()
                if (apiKey.isBlank()) {
                    status("Pehle Gemini API key save kijiye.")
                    return@launch
                }
                val r = gemini.ask(apiKey, model, history.takeLast(6), prompt)
                ensureActive()
                log("99: ${r.text}")
                voice.speak(r.text)
                val result = engine.run(r.steps)
                ensureActive()
                if (result != null) {
                    log("99: $result")
                    voice.speak(result)
                }
                history.add(prompt to r.text)
                while (history.size > 12) history.removeAt(0)
                persistHistory()
                status("Ready")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status(e.message ?: "Request failed")
            }
        }
    }

    override fun onCleared() = voice.release()
}
