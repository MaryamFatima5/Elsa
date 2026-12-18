package com.example.elsa

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

object Speaker {

    private var tts: TextToSpeech? = null
    private var prefs: SharedPreferences? = null
    private var ready = false
    private var speaking = false
    private var lastEnd = 0L
    private var pending: Pair<String, Boolean>? = null
    private val main = Handler(Looper.getMainLooper())

    // false = Elsa sirf kaam karegi, bolegi nahi
    var enabled = false
        private set

    var onSpeakingChanged: ((Boolean) -> Unit)? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences("elsa", Context.MODE_PRIVATE)
            enabled = prefs?.getBoolean("speak_replies", false) ?: false
        }
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ready = true
                tts?.setPitch(1.2f)
                tts?.setSpeechRate(0.95f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        setSpeaking(true)
                    }

                    override fun onDone(utteranceId: String?) {
                        setSpeaking(false)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        setSpeaking(false)
                    }
                })
                pending?.let { speak(it.first, it.second) }
                pending = null
            }
        }
    }

    fun setEnabled(on: Boolean) {
        enabled = on
        prefs?.edit()?.putBoolean("speak_replies", on)?.apply()
        if (!on) {
            pending = null
            tts?.stop()
            setSpeaking(false)
        }
    }

    private fun setSpeaking(on: Boolean) {
        speaking = on
        if (!on) lastEnd = System.currentTimeMillis()
        main.post { onSpeakingChanged?.invoke(on) }
    }

    fun speak(text: String, urdu: Boolean) {
        if (!enabled) return
        val engine = tts
        if (engine == null || !ready) {
            pending = Pair(text, urdu)
            return
        }
        val locale = if (urdu) Locale("ur", "PK") else Locale.US
        val result = engine.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            return
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "elsa")
    }

    // Background listening ko Elsa ki apni awaaz sunne se rokta hai
    fun shouldIgnoreMic(): Boolean {
        return speaking || System.currentTimeMillis() - lastEnd < 1500
    }
}