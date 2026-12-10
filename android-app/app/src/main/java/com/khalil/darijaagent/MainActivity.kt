package com.khalil.darijaagent

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class ChatMessage(val fromUser: Boolean, val text: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AgentHome() }
    }
}

@Composable
private fun AgentHome() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("darija_agent", 0) }
    val messages = remember {
        mutableStateListOf<ChatMessage>().apply {
            val raw = prefs.getString("messages", null)
            if (!raw.isNullOrBlank()) {
                runCatching {
                    val array = JSONArray(raw)
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        add(ChatMessage(item.optBoolean("user"), item.optString("text")))
                    }
                }
            }
            if (isEmpty()) add(ChatMessage(false, "سلام! أنا مساعدك الذكي. تقدر تكتب ليا أو تضغط على الميكروفون وتهضر بالدارجة. هادي نسخة أولية، والذكاء الاصطناعي المحلي وربط الأدوات مازال غادي نزيدوه بالتدريج."))
        }
    }
    var draft by remember { mutableStateOf("") }
    var speechError by remember { mutableStateOf<String?>(null) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale("ar", "MA"))
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale("ar"))
                }
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            tts = null
        }
    }

    fun persist() {
        val array = JSONArray()
        messages.forEach { message ->
            array.put(JSONObject().put("user", message.fromUser).put("text", message.text))
        }
        prefs.edit().putString("messages", array.toString()).apply()
    }

    fun sendMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        messages.add(ChatMessage(true, clean))
        val answer = when {
            clean.contains("سلام") || clean.contains("salam", true) ->
                "وعليكم السلام! مرحبا بيك. قول ليا شنو بغيتي ندير ليك."
            clean.contains("شنو تقدر") || clean.contains("اش كتقدر") ->
                "دابا هاد النسخة كتجرب الكتابة والصوت وحفظ المحادثة. البحث فالويب، فهم الفيديوهات، والتحكم فالتطبيقات وربط المحافظ غادي نضيفوهم من بعد مع الصلاحيات والحماية."
            else ->
                "وصلاتني رسالتك: «$clean». هاد النسخة التجريبية مازال ما مربوطةش بمحرك AI، لذلك ما غاديش ندّعي أنني فهمت أو نفذت مهمة خارج التطبيق. المرحلة الجاية هي ربط نموذج صغير مناسب لذاكرة 4GB."
        }
        messages.add(ChatMessage(false, answer))
        draft = ""
        persist()
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            speechError = null
            sendMessage(spoken)
        } else if (result.resultCode == android.app.Activity.RESULT_OK) {
            speechError = "ما وصلني حتى كلام واضح. عاود جرب."
        }
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0B1220)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text("مساعدي الذكي", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("نسخة Android التجريبية • الدارجة المغربية", color = Color(0xFF9FB0C8), fontSize = 13.sp)
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF17243A)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("حالة الجهاز", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("RAM: 4 GB • وضع خفيف", color = Color(0xFFB9C8DC), fontSize = 13.sp)
                        Text("النموذج المحلي: غير محمّل بعد", color = Color(0xFFFFD28A), fontSize = 13.sp)
                        Text("ما غادي نحملو حتى نموذج حتى نتأكدو من المساحة المتوفرة.", color = Color(0xFF9FB0C8), fontSize = 12.sp)
                    }
                }
                Text("المحادثة", color = Color.White, fontWeight = FontWeight.Bold)
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { message ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (message.fromUser) Arrangement.Start else Arrangement.End
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(0.90f),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (message.fromUser) Color(0xFF24466B) else Color(0xFF1A293D)
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    message.text,
                                    modifier = Modifier.padding(12.dp),
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                if (speechError != null) Text(speechError!!, color = Color(0xFFFFB4AB), fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.weight(1f).background(Color(0xFF17243A), RoundedCornerShape(12.dp)).padding(14.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                        decorationBox = { inner ->
                            if (draft.isEmpty()) Text("كتب ليا هنا...", color = Color(0xFF8192AA), fontSize = 14.sp)
                            inner()
                        }
                    )
                    Button(onClick = { sendMessage(draft) }) { Text("إرسال") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-MA")
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-MA")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "هضر معايا بالدارجة")
                            }
                            runCatching { voiceLauncher.launch(intent) }
                                .onFailure { speechError = "خدمة التعرف على الصوت ما متوفراش فهاد الجهاز." }
                        }
                    ) { Text("🎙️ هضر") }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val lastReply = messages.lastOrNull { !it.fromUser }?.text
                            if (!lastReply.isNullOrBlank()) {
                                tts?.speak(lastReply, TextToSpeech.QUEUE_FLUSH, null, "agent_reply")
                            }
                        }
                    ) { Text("🔊 سمع الجواب") }
                }
                Divider(color = Color(0xFF30415A))
                Text(
                    "قريباً: AI محلي • البحث • فهم الفيديو • مهام الهاتف • مراقبة المحافظ (قراءة فقط)",
                    color = Color(0xFF9FB0C8),
                    fontSize = 11.sp
                )
                Text(
                    "الحماية: لا مفاتيح سرية ولا تحويلات أو صفقات حقيقية بلا تأكيد منفصل منك.",
                    color = Color(0xFFFFD28A),
                    fontSize = 11.sp
                )
            }
        }
    }
}
