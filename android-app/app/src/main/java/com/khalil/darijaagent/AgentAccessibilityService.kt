package com.khalil.darijaagent

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** User-enabled bridge restricted to the user's explicit app allowlist. */
class AgentAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() { super.onServiceConnected(); instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* No event data is stored or transmitted. */ }
    override fun onInterrupt() {}
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }

    private fun currentAppAllowed(): Boolean = allowed(rootInActiveWindow?.packageName?.toString())

    private fun allowed(pkg: String?): Boolean {
        if (pkg.isNullOrBlank() || pkg == applicationContext.packageName) return false
        return pkg in getSharedPreferences(PREFS, MODE_PRIVATE).getStringSet(KEY_SELECTED, emptySet()).orEmpty()
    }

    fun openSelectedApp(labelOrPackage: String): String {
        val pm = packageManager
        val selected = getSharedPreferences(PREFS, MODE_PRIVATE).getStringSet(KEY_SELECTED, emptySet()).orEmpty()
        for (pkg in selected) {
            val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrNull()
            if (pkg.equals(labelOrPackage, true) || label?.equals(labelOrPackage, true) == true) {
                val launch = pm.getLaunchIntentForPackage(pkg) ?: return "ما لقيتش طريقة لفتح هاد التطبيق."
                return runCatching { launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(launch); "طلبت من Android يفتح $label." }
                    .getOrElse { "فشل فتح التطبيق: ${it.message ?: "خطأ غير معروف"}" }
            }
        }
        return "هاد التطبيق ما مختارش فالقائمة المسموح بها."
    }

    fun goBack(): String { if (!currentAppAllowed()) return "التحكم مسموح غير فالتطبيقات اللي اخترتي. حل تطبيقاً من اللائحة أولاً."; val ok = performGlobalAction(GLOBAL_ACTION_BACK); return if (ok) "رجعت للور." else "Android ما قدرش ينفذ الرجوع دابا." }
    fun goHome(): String { if (!currentAppAllowed()) return "التحكم مسموح غير فالتطبيقات اللي اخترتي. حل تطبيقاً من اللائحة أولاً."; val ok = performGlobalAction(GLOBAL_ACTION_HOME); return if (ok) "مشيت للشاشة الرئيسية." else "Android ما قدرش يرجعك للرئيسية." }

    fun scroll(forward: Boolean): String {
        val root = rootInActiveWindow ?: return "ما قدرتش نوصل لعناصر الشاشة."
        if (!allowed(root.packageName?.toString())) { root.recycle(); return "هاد التطبيق ماشي ضمن التطبيقات المختارة." }
        val node = findScrollable(root)
        val action = if (forward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        val ok = node?.performAction(action) == true
        root.recycle()
        return if (ok) "تم التمرير." else "ما لقيتش منطقة قابلة للتمرير."
    }

    fun clickVisibleText(target: String): String {
        val root = rootInActiveWindow ?: return "ما قدرتش نقرا الشاشة."
        if (!allowed(root.packageName?.toString())) { root.recycle(); return "هاد التطبيق ماشي مسموح به." }
        val node = findText(root, target)
        val ok = node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
        root.recycle()
        return if (ok) "ضغطت على $target." else "ما لقيتش عنصر قابل للضغط بهاد الاسم."
    }

    fun typeText(value: String): String {
        if (value.length > 500) return "النص طويل بزاف؛ الحد الأقصى 500 حرف."
        val root = rootInActiveWindow ?: return "ما كاين حتى حقل ظاهر."
        if (!allowed(root.packageName?.toString())) { root.recycle(); return "هاد التطبيق ماشي مسموح به." }
        val field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (field == null || field.isPassword || !field.isEditable) {
            root.recycle(); return "ما لقيتش خانة كتابة آمنة. كلمات السر ممنوع الكتابة فيها."
        }
        val args = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value) }
        val ok = field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        root.recycle()
        return if (ok) "كتبت النص فخانة الكتابة." else "التطبيق ما سمحش بالكتابة."
    }

    private fun findScrollable(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (n.isScrollable) return n
        for (i in 0 until n.childCount) {
            val found = n.getChild(i)?.let { findScrollable(it) }
            if (found != null) return found
        }
        return null
    }

    private fun findText(n: AccessibilityNodeInfo, target: String): AccessibilityNodeInfo? {
        if (!n.isPassword && (n.text?.toString()?.contains(target, true) == true ||
                    n.contentDescription?.toString()?.contains(target, true) == true)) {
            if (n.isClickable) return n
            if (n.parent?.isClickable == true) return n.parent
        }
        for (i in 0 until n.childCount) {
            val found = n.getChild(i)?.let { findText(it, target) }
            if (found != null) return found
        }
        return null
    }

    companion object {
        const val PREFS = "darija_agent"
        const val KEY_SELECTED = "selected_control_packages"
        @Volatile var instance: AgentAccessibilityService? = null
            private set
    }
}