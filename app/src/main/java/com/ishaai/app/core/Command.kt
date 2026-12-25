package com.ishaai.app.core

/** Allowlist: anything the model returns outside this is ignored. */
enum class Kind { OPEN_APP, CLICK, TYPE, SCROLL_DOWN, SCROLL_UP, BACK, HOME, READ_SCREEN,
    WIFI_SETTINGS, BLUETOOTH_SETTINGS, TORCH_ON, TORCH_OFF, VOLUME_UP, VOLUME_DOWN, BATTERY }

data class Action(val kind: Kind, val arg: String = "")

fun parseAction(type: String, arg: String): Action? =
    Kind.entries.firstOrNull { it.name == type }?.let { Action(it, arg.trim()) }

private val risky = Regex("send|pay|buy|order|delete|remove|post|publish|share|transfer|confirm|call|भेज|हट", RegexOption.IGNORE_CASE)

/** Buttons that 99 must never press by itself. */
fun isRisky(label: String) = risky.containsMatchIn(label)

/** Checked locally, so stopping never waits for the network. */
fun isStop(text: String): Boolean {
    val words = text.lowercase().split(Regex("[\\s,.!]+")).filter { it.isNotEmpty() }
    return words.size <= 4 && words.any { it in setOf("stop", "स्टॉप", "ruko", "रुको") }
}
