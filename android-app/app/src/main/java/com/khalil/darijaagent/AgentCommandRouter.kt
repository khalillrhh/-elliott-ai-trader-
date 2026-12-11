package com.khalil.darijaagent

/**
 * Conservative Darija/French/Arabic command router.
 * It only routes a small set of actions that the Accessibility bridge can actually perform.
 * Unknown or ambiguous requests go back to chat/clarification; they are never guessed.
 */
sealed class AgentRoute {
    data object NotADeviceCommand : AgentRoute()
    data class Clarify(val question: String) : AgentRoute()
    data class OpenApp(val appName: String) : AgentRoute()
    data object Back : AgentRoute()
    data object Home : AgentRoute()
    data object ScrollDown : AgentRoute()
    data object ScrollUp : AgentRoute()
    data class Click(val label: String) : AgentRoute()
    data class Type(val value: String) : AgentRoute()
}

object AgentCommandRouter {
    private fun clean(value: String): String = value.trim()
        .lowercase()
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        .replace('ى', 'ي').replace('ة', 'ه')
        .replace(Regex("[،؛,.!?؟]+"), " ")
        .replace(Regex("\\s+"), " ")

    fun route(raw: String): AgentRoute {
        val s = clean(raw)
        if (s.isBlank()) return AgentRoute.NotADeviceCommand

        if (s in setOf("رجع", "رجعني", "رجع للور", "رجع لور", "back", "retour", "reviens")) return AgentRoute.Back
        if (s in setOf("الرئيسيه", "للرئيسيه", "سير للرئيسيه", "home", "accueil")) return AgentRoute.Home
        if (s in setOf("هبط", "هبط لتحت", "نزل", "سكرول لتحت", "scroll down", "descends")) return AgentRoute.ScrollDown
        if (s in setOf("طلع", "طلع لفوق", "طلع الفوق", "سكرول لفوق", "scroll up", "monte")) return AgentRoute.ScrollUp

        val openPrefixes = listOf(
            "حل ليا ", "حل ", "افتح ليا ", "افتح ", "فتح ليا ", "فتح ",
            "بغيت نحل ", "بغيت نفتح ", "دخلني ل ", "دخلني ", "سير ل ",
            "مشي ل ", "بغيت نمشي ل ", "ouvrir ", "ouvre ", "lance ", "open "
        )
        val openPrefix = openPrefixes.firstOrNull { s.startsWith(it) }
        if (openPrefix != null) {
            val target = s.removePrefix(openPrefix).trim()
            return if (target.isBlank()) AgentRoute.Clarify("شنو هو التطبيق اللي بغيتي نفتح؟")
            else AgentRoute.OpenApp(target)
        }

        val clickPrefixes = listOf("ضغط على ", "كليكي على ", "كليك على ", "نقر على ", "اختار ", "كليكّي على ", "click on ", "clique sur ")
        val clickPrefix = clickPrefixes.firstOrNull { s.startsWith(it) }
        if (clickPrefix != null) {
            val target = s.removePrefix(clickPrefix).trim()
            return if (target.isBlank()) AgentRoute.Clarify("شنو هو العنصر اللي بغيتي نضغط عليه؟")
            else AgentRoute.Click(target)
        }

        val typePrefixes = listOf("كتب ", "كتب ليا ", "دخل النص ", "كتب النص ", "type ", "saisis ")
        val typePrefix = typePrefixes.firstOrNull { s.startsWith(it) }
        if (typePrefix != null) {
            val value = raw.trim().substringAfter(typePrefix, "").trim()
            return if (value.isBlank()) AgentRoute.Clarify("شنو هو النص اللي بغيتي نكتب؟")
            else AgentRoute.Type(value)
        }

        val likelyControl = listOf("حل ", "افتح ", "فتح ", "بغيت نفتح", "دخلني", "ضغط على", "كليكي", "نقر على", "كتب ف", "هبط", "طلع", "سكرول", "رجع للور")
            .any { s.contains(it) }
        if (likelyControl) return AgentRoute.Clarify("فهمت أنك باغي نتحكم فالتطبيق، ولكن الأمر ما واضحش كفاية. عاود قولو ليا: شنو التطبيق؟ وشنو بالضبط ندير فيه؟")
        return AgentRoute.NotADeviceCommand
    }
}
