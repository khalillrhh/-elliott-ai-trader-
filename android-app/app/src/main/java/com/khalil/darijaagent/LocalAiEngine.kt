package com.khalil.darijaagent

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.util.concurrent.Executors

/**
 * Owns one LiteRT-LM Engine and Conversation on a single background thread.
 * Model weights stay in app-specific storage; no user data leaves the device.
 */
class LocalAiEngine(context: Context) {
    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    fun load(modelFile: File, onResult: (Result<Unit>) -> Unit) {
        executor.execute {
            try {
                if (!modelFile.exists() || modelFile.length() < 100_000_000L) {
                    error("ملف النموذج ناقص أو غير موجود. عاود تحميله.")
                }
                if (conversation == null) {
                    val newEngine = Engine(
                        EngineConfig(
                            modelPath = modelFile.absolutePath,
                            backend = Backend.CPU(),
                            cacheDir = appContext.cacheDir.absolutePath
                        )
                    )
                    newEngine.initialize()
                    val newConversation = newEngine.createConversation(
                        ConversationConfig(
                            systemInstruction = Contents.of(
                                "You are a helpful personal assistant. The user speaks Moroccan Darija, Arabic, French and English. " +
                                "Reply naturally in Moroccan Darija by default, using simple clear language. " +
                                "Be honest about uncertainty and never claim to perform actions you cannot perform. " +
                                "Never request passwords, seed phrases, private keys, or one-time codes. " +
                                "Never initiate financial transactions or trades. Ask the user to verify important information."
                            )
                        )
                    )
                    engine = newEngine
                    conversation = newConversation
                }
                main.post { onResult(Result.success(Unit)) }
            } catch (t: Throwable) {
                main.post { onResult(Result.failure(t)) }
            }
        }
    }

    fun send(prompt: String, onResult: (Result<String>) -> Unit) {
        executor.execute {
            try {
                val active = conversation ?: error("حمّل نموذج الذكاء الاصطناعي الأول.")
                val response = active.sendMessage(prompt).toString()
                val cleaned = response.trim().ifBlank { "ما قدرتش نولد جواب. جرب بصياغة أخرى." }
                main.post { onResult(Result.success(cleaned)) }
            } catch (t: Throwable) {
                main.post { onResult(Result.failure(t)) }
            }
        }
    }

    fun close() {
        executor.execute {
            runCatching { conversation?.close() }
            conversation = null
            runCatching { engine?.close() }
            engine = null
            executor.shutdown()
        }
    }
}
