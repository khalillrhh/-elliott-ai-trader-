package com.khalil.darijaagent

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class ChatMessage(val fromUser: Boolean, val text: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AgentHome() }
    }
}

private const val MODEL_URL = "https://huggingface.co/litert-community/Qwen2-0.5B-Instruct/resolve/main/Qwen2_0.5B_Instruct.litertlm"
private const val MODEL_FILE = "Qwen2_0.5B_Instruct.litertlm"
private const val MODEL_SIZE = 647L * 1024L * 1024L

@Composable
private fun AgentHome() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("darija_agent", 0) }
    val modelFile = remember { File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), MODEL_FILE) }
    val ai = remember { LocalAiEngine(context) }
    val messages = remember {
        mutableStateListOf<ChatMessage>().apply {
            runCatching {
                val saved = prefs.getString("messages", null)
                if (!saved.isNullOrBlank()) {
                    val array = JSONArray(saved)
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        add(ChatMessage(item.optBoolean("user"), item.optString("text")))
                    }
                }
            }
            if (isEmpty()) add(ChatMessage(false, "سلام! حمّل نموذج الذكاء الاصطناعي مرة وحدة، ومن بعد تقدر تهضر معايا حتى بلا إنترنت."))
        }
    }
    var draft by remember { mutableStateOf("") }
    var speechError by remember { mutableStateOf<String?>(null) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var aiReady by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var packageEntry by remember { mutableStateOf("") }
    var selectedApps by remember { mutableStateOf(prefs.getStringSet(AgentAccessibilityService.KEY_SELECTED, emptySet()).orEmpty().toSet()) }
    var pendingSensitive by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var aiStatus by remember { mutableStateOf(if (modelFile.exists() && modelFile.length() > 100_000_000L) "النموذج موجود؛ جاري التحضير..." else "خاص تحميل نموذج AI أولاً") }

    fun persist() {
        val array = JSONArray()
        messages.forEach { array.put(JSONObject().put("user", it.fromUser).put("text", it.text)) }
        prefs.edit().putString("messages", array.toString()).apply()
    }

    fun loadModel() {
        aiStatus = "كنوجد النموذج... أول تشغيل يقدر ياخذ شوية الوقت"
        ai.load(modelFile) { result ->
            result.onSuccess { aiReady = true; aiStatus = "الذكاء الاصطناعي واجد • كيخدم محلياً" }
                .onFailure { aiReady = false; aiStatus = "تعذر تشغيل النموذج: ${it.message ?: "خطأ غير معروف"}" }
        }
    }

    DisposableEffect(ai) { onDispose { ai.close() } }
    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) tts?.setLanguage(Locale("ar", "MA"))
        }
        tts = engine
        onDispose { engine.stop(); engine.shutdown(); tts = null }
    }

    LaunchedEffect(Unit) {
        if (modelFile.exists() && modelFile.length() > 100_000_000L) loadModel()
    }

    fun downloadModel() {
        if (downloading) return
        val free = modelFile.parentFile?.usableSpace ?: 0L
        if (free < MODEL_SIZE + 300L * 1024L * 1024L) {
            aiStatus = "المساحة غير كافية. خاص تقريباً 1 GB فارغة."
            return
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(MODEL_URL))
            .setTitle("نموذج مساعدي الذكي")
            .setDescription("تحميل نموذج ذكاء اصطناعي محلي")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, MODEL_FILE)
        val id = runCatching { manager.enqueue(request) }.getOrElse {
            aiStatus = "تعذر بدء التحميل: ${it.message}"; return
        }
        downloading = true
        aiStatus = "تحميل نموذج AI (حوالي 647 MB)... استعمل Wi-Fi"
        scope.launch {
            var done = false
            while (!done) {
                val cursor = withContext(Dispatchers.IO) { manager.query(DownloadManager.Query().setFilterById(id)) }
                cursor.use { c ->
                    if (c != null && c.moveToFirst()) {
                        val status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val got = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        if (total > 0) progress = (got.toFloat() / total).coerceIn(0f, 1f)
                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                done = true; downloading = false
                                if (modelFile.exists() && modelFile.length() > 100_000_000L) loadModel()
                                else aiStatus = "الملف اللي تحمّل ناقص. عاود التحميل."
                            }
                            DownloadManager.STATUS_FAILED -> {
                                done = true; downloading = false
                                val reason = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                                aiStatus = "فشل التحميل (رمز $reason). تحقق من الإنترنت والمساحة."
                            }
                            else -> {
                                val pct = if (total > 0) got * 100L / total else 0
                                aiStatus = "تحميل نموذج AI... $pct%"
                            }
                        }
                    } else { done = true; downloading = false; aiStatus = "تعذر تتبع التحميل. عاود المحاولة." }
                }
                if (!done) delay(1000)
            }
        }
    }

    fun sendMessage(raw: String, confirmed: Boolean = false) {
        val prompt = raw.trim()
        val sensitive = listOf("صيفط", "رسل", "حذف", "مسح", "نشر", "شري", "شراء", "خلص", "دفع", "تداول", "بيع", "سحب")
        if (!confirmed && sensitive.any { prompt.contains(it, true) }) { pendingSensitive = prompt; return }
        val route = AgentCommandRouter.route(prompt)
        if (route is AgentRoute.Clarify || route !is AgentRoute.NotADeviceCommand) {
            messages.add(ChatMessage(true, prompt))
            val service = AgentAccessibilityService.instance
            val reply = when (route) {
                is AgentRoute.Clarify -> route.question
                else -> if (service == null) {
                    "فهمت أنك باغي أمر فالهاتف، ولكن خدمة التحكم ما مفعلاش. فعّل Accessibility من الإعدادات، وتأكد أن التطبيق داخل اللائحة المختارة."
                } else when (route) {
                    is AgentRoute.OpenApp -> service.openSelectedApp(route.appName)
                    AgentRoute.Back -> service.goBack()
                    AgentRoute.Home -> service.goHome()
                    AgentRoute.ScrollDown -> service.scroll(true)
                    AgentRoute.ScrollUp -> service.scroll(false)
                    is AgentRoute.Click -> service.clickVisibleText(route.label)
                    is AgentRoute.Type -> service.typeText(route.value)
                    else -> "ما فهمتش الأمر. عاود شرحو ليا بطريقة أخرى."
                }
            }
            messages.add(ChatMessage(false, reply)); draft = ""; persist(); return
        }
        if (confirmed) {
            messages.add(ChatMessage(true, prompt))
            messages.add(ChatMessage(false, "التأكيد ديالك وصل، ولكن هاد العملية الحساسة ما عندهاش موصل تنفيذ آمن فهاد النسخة. ما نفذت حتى إرسال أو حذف أو دفع أو تداول."))
            draft = ""; persist(); return
        }
        if (prompt.isEmpty() || aiBusy) return
        messages.add(ChatMessage(true, prompt)); draft = ""; persist()
        if (!aiReady) {
            messages.add(ChatMessage(false, "حمّل نموذج AI الأول من الزر اللي فوق، ومن بعد نقدر نجاوبك محلياً."))
            persist(); return
        }
        aiBusy = true
        ai.send(prompt) { result ->
            aiBusy = false
            messages.add(ChatMessage(false, result.getOrElse { "وقع خطأ: ${it.message ?: "حاول مرة أخرى"}" }))
            persist()
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) { speechError = null; sendMessage(spoken) }
        else if (result.resultCode == android.app.Activity.RESULT_OK) speechError = "ما وصلني حتى كلام واضح. عاود جرب."
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF0B1220)) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Column {
                    Text("مساعدي الذكي", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("صوتك هو الأمر • كنفهمو الدارجة خطوة بخطوة", color = Color(0xFFB8C5DA), fontSize = 13.sp)
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17243A)), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("حالة الذكاء الاصطناعي", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(aiStatus, color = if (aiReady) Color(0xFF9FE3B0) else Color(0xFFFFD28A), fontSize = 12.sp)
                        if (downloading) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                        if (!aiReady && !downloading) {
                            Button(onClick = { if (modelFile.exists() && modelFile.length() > 100_000_000L) loadModel() else downloadModel() }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (modelFile.exists()) "تشغيل نموذج AI" else "تحميل نموذج AI (647 MB)")
                            }
                        }
                        Text("أول تحميل خاصو إنترنت. من بعد، المحادثة كتخدم بلا إنترنت. النموذج صغير وجودة الدارجة كتختلف حسب الهاتف.", color = Color(0xFF9FB0C8), fontSize = 11.sp)
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF17243A))) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("التحكم فالتطبيقات المختارة", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(if (AgentAccessibilityService.instance != null) "الخدمة مفعلة" else "خاص تفعيل Accessibility يدوياً", color = Color(0xFFFFD28A), fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicTextField(value = packageEntry, onValueChange = { packageEntry = it }, modifier = Modifier.weight(1f).background(Color(0xFF0B1220), RoundedCornerShape(8.dp)).padding(10.dp), textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 12.sp), decorationBox = { inner -> if (packageEntry.isEmpty()) Text("Package ديال التطبيق", color = Color.Gray); inner() })
                            Button(onClick = { val pkg = packageEntry.trim(); if (pkg.isNotEmpty()) { selectedApps = selectedApps + pkg; prefs.edit().putStringSet(AgentAccessibilityService.KEY_SELECTED, selectedApps).apply(); packageEntry = "" } }) { Text("إضافة") }
                        }
                        Text("التطبيقات المسموح بها: " + selectedApps.joinToString().ifBlank { "مازال والو" }, color = Color(0xFF9FB0C8), fontSize = 10.sp)
                        OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, modifier = Modifier.fillMaxWidth()) { Text("تفعيل خدمة التحكم") }
                        Text("أوامر صوتية: حل [التطبيق]، رجع للور، هبط، طلع، ضغط على [النص]، كتب [النص].", color = Color(0xFF9FB0C8), fontSize = 11.sp)
                    }
                }
                Text("المحادثة", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(messages) { message ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.Start else Arrangement.End) {
                            Card(Modifier.fillMaxWidth(0.90f), colors = CardDefaults.cardColors(containerColor = if (message.fromUser) Color(0xFF24466B) else Color(0xFF1A293D)), shape = RoundedCornerShape(14.dp)) {
                                Text(message.text, Modifier.padding(12.dp), color = Color.White, fontSize = 14.sp)
                            }
                        }
                    }
                }
                if (speechError != null) Text(speechError!!, color = Color(0xFFFFB4AB), fontSize = 12.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicTextField(
                        value = draft, onValueChange = { draft = it },
                        modifier = Modifier.weight(1f).background(Color(0xFF17243A), RoundedCornerShape(12.dp)).padding(14.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                        decorationBox = { inner -> if (draft.isEmpty()) Text("كتب ليا هنا...", color = Color(0xFF8192AA)); inner() }
                    )
                    Button(onClick = { sendMessage(draft) }, enabled = !aiBusy) { Text(if (aiBusy) "..." else "إرسال") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-MA")
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-MA")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "هضر معايا بالدارجة")
                        }
                        runCatching { voiceLauncher.launch(intent) }.onFailure { speechError = "خدمة التعرف على الصوت ما متوفراش فهاد الجهاز." }
                    }, modifier = Modifier.weight(1f)) { Text("🎙️ هضر") }
                    OutlinedButton(onClick = {
                        messages.lastOrNull { !it.fromUser }?.text?.let { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "agent_reply") }
                    }, modifier = Modifier.weight(1f)) { Text("🔊 سمع الجواب") }
                }
                Divider(color = Color(0xFF30415A))
                Text("التحكم محدود بالتطبيقات المختارة وبما تسمح به واجهة Android.", color = Color(0xFF9FB0C8), fontSize = 11.sp)
                Text("ما تشاركش كلمات السر أو مفاتيح المحافظ. لا معاملات مالية بلا تأكيد منفصل.", color = Color(0xFFFFD28A), fontSize = 11.sp)
                if (pendingSensitive != null) {
                    AlertDialog(onDismissRequest = { pendingSensitive = null }, title = { Text("تأكيد عملية حساسة") }, text = { Text("واش متأكد بغيتي تنفذ هاد الأمر؟ " + pendingSensitive) }, confirmButton = { TextButton(onClick = { val task = pendingSensitive; pendingSensitive = null; if (task != null) sendMessage(task, true) }) { Text("تأكيد") } }, dismissButton = { TextButton(onClick = { pendingSensitive = null }) { Text("إلغاء") } })
                }
            }
        }
    }
}
