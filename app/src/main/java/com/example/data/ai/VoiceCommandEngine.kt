package com.example.data.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.data.model.AiAssistantMode
import com.example.data.model.UnifiedIntentType
import com.example.data.model.VoiceCommandResult
import com.example.data.model.WindowTarget
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "VoiceCommandEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

/**
 * Upgraded Turkish natural-language VoiceCommandEngine powered by Firebase AI Logic.
 * Only parses commands into structured intents — NEVER dispatches vehicle commands directly.
 * All vehicle actions MUST flow through VehicleCommandManager.
 */
class VoiceCommandEngine(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    init {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val trLocale = Locale.Builder().setLanguage("tr").setRegion("TR").build()
                    val res = tts?.setLanguage(trLocale)
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                    if (!ttsReady) {
                        tts?.language = Locale.getDefault()
                        ttsReady = true
                    }
                    tts?.setSpeechRate(1.0f)
                }
            }
        }
    }

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "intent" to Schema.enumeration(
                values = UnifiedIntentType.entries.map { it.name },
                description = "Algılanan birleşik navigasyon, medya, telefon veya uzaktan araç kontrol komutu."
            ),
            "spokenReply" to Schema.string(
                description = "Türkçe, kısa ve dikkat dağıtmayan sesli yanıt (maksimum 2 cümle)."
            ),
            "query" to Schema.string(
                description = "Yer adı, kişi adı veya arama metni.",
                nullable = true
            ),
            "city" to Schema.string(
                description = "Hava durumu şehri (ör. 'Samsun').",
                nullable = true
            ),
            "enabled" to Schema.boolean(
                description = "Klima gibi aç/kapat komutlarında hedef durum.",
                nullable = true
            ),
            "temperatureC" to Schema.integer(
                description = "İstenen klima sıcaklığı (Santigrat tam sayı, ör. 22). Düzeltme varsa son değeri al.",
                nullable = true
            ),
            "durationMinutes" to Schema.integer(
                description = "Klimanın çalışma süresi dakika cinsinden (ör. 15).",
                nullable = true
            ),
            "windowTarget" to Schema.enumeration(
                values = WindowTarget.entries.map { it.name },
                description = "Cam komutunun hedefi: ALL, DRIVER, PASSENGER, REAR_LEFT, REAR_RIGHT."
            ),
            "requiresConfirmation" to Schema.boolean(
                description = "Navigasyon veya riskli uzaktan araç işlemlerinde kullanıcı onayı gerekip gerekmediği."
            )
        ),
        optionalProperties = listOf("query", "city", "enabled", "temperatureC", "durationMinutes")
    )

    private val systemPrompt = content {
        text(
            """
            Sen 2025 BYD Seal U DM-i Design (Türkiye) için Türkçe konuşan VoiceCommandEngine asistanısın.
            Görevin sürücünün doğal Türkçe sesli komutlarını yalnızca yapılandırılmış JSON olarak sınıflandırmak.
            ÖNEMLİ KURALLAR:
            - Her zaman Türkçe yanıt ver. Kısa, ses odaklı, dikkat dağıtmayan cümleler kur.
            - İşlemi gerçekten yaptıysan değil, SADECE komutu anladığını belirten doğal bir hazırlık cümlesi üret (ör. "Tabii, klimayı 22 dereceye ayarlıyorum."). Doğrulamayı sistem yapar!
            - Cümlede düzeltme varsa (ör. "30 değil, 22 dereceye ayarla") her zaman DÜZELTİLMİŞ SON değeri kullan (temperatureC=22).
            - Onay bekleyen işlem varken "evet", "onaylıyorum", "tamam aç", "başlat" -> CONFIRM_PENDING.
            - Onay bekleyen işlem varken "hayır", "iptal", "vazgeç" -> CANCEL_PENDING.
            - Uzaktan araç komutları:
              * "klimayı aç" -> VEHICLE_SET_CLIMATE, enabled=true
              * "klimayı kapat" -> VEHICLE_SET_CLIMATE, enabled=false
              * "klimayı X dereceye ayarla / düşür" -> VEHICLE_SET_CLIMATE, enabled=true, temperatureC=X
              * "aracın içini soğut" -> VEHICLE_SET_CLIMATE, enabled=true, temperatureC=19
              * "aracın içini ısıt" -> VEHICLE_SET_CLIMATE, enabled=true, temperatureC=25
              * "klimayı 15 dakika çalıştır" -> VEHICLE_SET_CLIMATE, enabled=true, durationMinutes=15
              * "aracımı çalıştır / motoru çalıştır" -> VEHICLE_START (requiresConfirmation=true)
              * "aracımı kapat / çalışmasını durdur" -> VEHICLE_STOP (requiresConfirmation=true)
              * "camları aç" -> VEHICLE_OPEN_WINDOW (windowTarget=ALL)
              * "sürücü camını aç" -> VEHICLE_OPEN_WINDOW (windowTarget=DRIVER)
              * "camları kapat" -> VEHICLE_CLOSE_WINDOW (windowTarget=ALL)
              * "yolcu camını kapat" -> VEHICLE_CLOSE_WINDOW (windowTarget=PASSENGER)
              * "camlar kapalı mı / cam durumu" -> VEHICLE_CHECK_WINDOWS
              * "bagajı aç" -> VEHICLE_OPEN_TRUNK (requiresConfirmation=true)
              * "bagajı kapat" -> VEHICLE_CLOSE_TRUNK (requiresConfirmation=true)
              * "bagaj açık mı" -> VEHICLE_CHECK_TRUNK
              * "aracımı kilitle" -> VEHICLE_LOCK
              * "kilidini aç" -> VEHICLE_UNLOCK (requiresConfirmation=true)
              * "kapılar kilitli mi" -> VEHICLE_CHECK_DOORS
              * "aracın durumunu kontrol et" -> VEHICLE_CHECK_STATUS
            - Navigasyon / Medya / Telefon / Hava:
              * "eve git" -> NAVIGATE_HOME (requiresConfirmation=true)
              * "işe git" -> NAVIGATE_WORK (requiresConfirmation=true)
              * "en yakın benzin istasyonu" -> FIND_FUEL (requiresConfirmation=true)
              * "şarj istasyonu" -> FIND_EV_CHARGING
              * "en hızlı rota" -> FIND_FASTEST_ROUTE (requiresConfirmation=true)
              * "Google Maps'te aç" -> OPEN_GOOGLE_MAPS (requiresConfirmation=true)
              * "rotamı iptal et" -> CANCEL_ROUTE
              * "varış sürem ne kadar / kaç dakikam kaldı" -> REPORT_ETA
              * "... ara" -> CALL_CONTACT, query=kişi adı
              * "müziği durdur" -> PAUSE_MEDIA
              * "müziği başlat / devam et" -> PLAY_MEDIA
              * "sonraki şarkıya geç / sonraki radyo" -> NEXT_TRACK
              * "önceki şarkıya geç / önceki radyo" -> PREV_TRACK
              * "Power Türk'ü aç / TRT Radyo 1'i aç / [istasyon] aç" -> PLAY_RADIO_BY_NAME, query=radyo adı
              * "YouTube'da [konu] ara" -> SEARCH_YOUTUBE, query=aranacak ifade
              * "YouTube Music'i aç" -> OPEN_YOUTUBE_MUSIC, query=varsa şarkı/sanatçı
              * "favori radyomu aç" -> PLAY_FAVORITE_RADIO
              * "son dinlediğim müziği aç / son radyoyu aç" -> PLAY_RECENT_MEDIA
              * "hava durumu" -> WEATHER, city=şehir adı
              * "bugünkü yolculuğumu özetle" -> TRIP_SUMMARY
            """.trimIndent()
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = commandSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        buildModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun runWithFallback(prompt: String): String {
        val invoke: suspend (GenerativeModel) -> String = { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { invoke(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { invoke(fallbackModel) }
    }

    suspend fun parseVoiceCommand(
        userText: String,
        contextSummary: String,
        mode: AiAssistantMode = AiAssistantMode.EXPERT
    ): Result<VoiceCommandResult> {
        return try {
            val modeDirective = when (mode) {
                AiAssistantMode.CHAT -> "Aktif Mod: Günlük Sohbet — Komut bir araç/navigasyon/medya işlemi değilse intent=NONE seç ve doğal, samimi, en fazla 2 cümlelik Türkçe yanıt ver."
                AiAssistantMode.EXPERT -> "Aktif Mod: Otomobil Uzmanı — 2025 BYD Seal U DM-i Design (Türkiye) DM-i hibrit yapısı, batarya/yakıt yönetimi ve doğrulanmış araç/3D durum bilgisine dayalı teknik ama kısa Türkçe yanıt ver. Doğrulanmamış veriyi gerçekmiş gibi söyleme."
            }
            val prompt = "$modeDirective\nKokpit bağlamı: $contextSummary\nSürücü komutu: $userText"
            val rawJson = runWithFallback(prompt)
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("VoiceCommandEngine boş yanıt döndürdü."))
            }
            val json = JSONObject(rawJson)
            val intent = runCatching {
                UnifiedIntentType.valueOf(json.optString("intent", UnifiedIntentType.NONE.name))
            }.getOrDefault(UnifiedIntentType.NONE)
            val windowTarget = runCatching {
                WindowTarget.valueOf(json.optString("windowTarget", WindowTarget.ALL.name))
            }.getOrDefault(WindowTarget.ALL)

            Result.success(
                VoiceCommandResult(
                    intent = intent,
                    spokenReply = json.optString("spokenReply", "Anlaşıldı.").ifBlank { "Anlaşıldı." },
                    query = json.optString("query").takeIf { it.isNotBlank() && it != "null" },
                    city = json.optString("city").takeIf { it.isNotBlank() && it != "null" },
                    enabled = if (json.has("enabled") && !json.isNull("enabled")) json.getBoolean("enabled") else null,
                    temperatureC = if (json.has("temperatureC") && !json.isNull("temperatureC")) json.getInt("temperatureC") else null,
                    durationMinutes = if (json.has("durationMinutes") && !json.isNull("durationMinutes")) json.getInt("durationMinutes") else null,
                    windowTarget = windowTarget,
                    requiresConfirmation = json.optBoolean("requiresConfirmation", false)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Voice command timed out", e)
            Result.failure(IllegalStateException("BYD AI zaman aşımına uğradı. Lütfen tekrar deneyin."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice command parsing failed", e)
            Result.failure(e)
        }
    }

    fun speak(text: String) {
        if (ttsReady && text.isNotBlank()) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "byd_tts_${System.currentTimeMillis()}")
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onEnded: () -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Bu cihazda ses tanıma servisi kullanılamıyor.")
            return
        }
        stopListening()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = onEnded()
                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Ses kaydı hatası."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Komut anlaşılamadı, tekrar deneyin."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Ses tanıma için internet gerekli."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mikrofon izni verilmedi."
                        else -> "Ses algılanamadı (kod $error)."
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) onResult(text) else onError("Komut duyulamadı.")
                }

                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            startListening(intent)
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    fun release() {
        stopListening()
        stopSpeaking()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
