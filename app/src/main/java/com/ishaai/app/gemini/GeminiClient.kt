package com.ishaai.app.gemini

import com.ishaai.app.core.*
import kotlinx.coroutines.*
import org.json.*
import java.net.*

data class Reply(val text: String, val steps: List<Action>)

class GeminiClient {
    private val system = """You are 99, a phone assistant. Reply in the user's language (Hindi, Hinglish or English), briefly.
Return only JSON: {"reply":"...","steps":[{"type":"...","arg":"..."}]}. Use [] for plain chat.
Types: ${Kind.entries.joinToString()}.
arg: app name for OPEN_APP, visible button label for CLICK, text for TYPE.
Never press send, pay, delete or post. Do not say a step succeeded; say what you are trying."""

    private fun message(role: String, text: String) =
        JSONObject().put("role", role).put("parts", JSONArray().put(JSONObject().put("text", text)))

    suspend fun ask(key: String, model: String, history: List<Pair<String, String>>, input: String): Reply =
        withContext(Dispatchers.IO) {
            val contents = JSONArray()
            history.forEach { (user, ai) -> contents.put(message("user", user)).put(message("model", ai)) }
            contents.put(message("user", input))
            val body = JSONObject()
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
                .put("contents", contents)
                .put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
            val c = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                .openConnection() as HttpURLConnection
            try {
                c.requestMethod = "POST"; c.doOutput = true
                c.connectTimeout = 15000; c.readTimeout = 30000
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("x-goog-api-key", key)
                c.outputStream.use { it.write(body.toString().toByteArray()) }
                if (c.responseCode != 200) {
    val errorBody = c.errorStream?.bufferedReader()?.use { it.readText() }
        ?: "No error details received"
    error("Gemini error ${c.responseCode}: $errorBody")
                }
                val parts = JSONObject(c.inputStream.bufferedReader().readText())
                    .getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                val raw = (0 until parts.length()).map { parts.getJSONObject(it) }
                    .filterNot { it.optBoolean("thought") }.joinToString("") { it.optString("text") }
                val j = JSONObject(raw)
                val list = j.optJSONArray("steps") ?: JSONArray()
                val steps = (0 until list.length()).mapNotNull {
                    val s = list.getJSONObject(it); parseAction(s.optString("type"), s.optString("arg"))
                }
                Reply(j.optString("reply"), steps)
            } finally { c.disconnect() }
        }
}
