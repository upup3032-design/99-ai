package com.ishaai.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.ishaai.app.core.*

class AutomationService : AccessibilityService() {
    companion object { var instance: AutomationService? = null }
    override fun onServiceConnected() { instance = this }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private fun nodes(n: AccessibilityNodeInfo?): List<AccessibilityNodeInfo> =
        if (n == null) emptyList() else listOf(n) + (0 until n.childCount).flatMap { nodes(n.getChild(it)) }

    private fun label(n: AccessibilityNodeInfo) =
        if (n.isPassword) "" else "${n.text ?: ""} ${n.contentDescription ?: ""}".trim()

    /** Returns null on success, otherwise the reason. */
    fun run(a: Action): String? {
        when (a.kind) {
            Kind.BACK -> return result(performGlobalAction(GLOBAL_ACTION_BACK))
            Kind.HOME -> return result(performGlobalAction(GLOBAL_ACTION_HOME))
            else -> {}
        }
        val root = rootInActiveWindow ?: return "Screen padh nahi pa raha."
        if (root.packageName == packageName) return "Pehle woh app kholne ko bolo."
        val all = nodes(root)
        return when (a.kind) {
            Kind.CLICK -> {
                if (a.arg.isBlank()) return "Button ka naam chahiye."
                val hit = all.firstOrNull { label(it).equals(a.arg, true) }
                    ?: all.firstOrNull { label(it).contains(a.arg, true) } ?: return "${a.arg} nahi mila."
                val target = generateSequence(hit) { it.parent }.firstOrNull { it.isClickable }
                    ?: return "${a.arg} click nahi ho sakta."
                if (isRisky(a.arg) || nodes(target).any { isRisky(label(it)) }) "Yeh button aap khud dabaiye."
                else result(target.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            }
            Kind.TYPE -> {
                val field = all.firstOrNull { it.isEditable && it.isFocused && !it.isPassword }
                    ?: all.firstOrNull { it.isEditable && !it.isPassword } ?: return "Text box nahi mila."
                val args = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, a.arg) }
                result(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args))
            }
            Kind.SCROLL_DOWN, Kind.SCROLL_UP -> {
                val box = all.firstOrNull { it.isScrollable } ?: return "Scroll nahi ho sakta."
                result(box.performAction(if (a.kind == Kind.SCROLL_DOWN) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                    else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD))
            }
            else -> "Supported nahi hai."
        }
    }

    fun readScreen(): String = nodes(rootInActiveWindow).map(::label).filter { it.isNotEmpty() }
        .distinct().joinToString(". ").take(1500)

    private fun result(ok: Boolean) = if (ok) null else "Action fail hua."
}
