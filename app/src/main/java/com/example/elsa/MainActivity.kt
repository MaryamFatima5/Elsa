package com.example.elsa

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
    }

    private enum class OfflineStrategy {
        ON_DEVICE,
        PREFER_OFFLINE_LANG,
        PREFER_OFFLINE_DEFAULT
    }

    private lateinit var txtResult: TextView
    private lateinit var txtStatus: TextView
    private lateinit var txtSpeaker: ImageButton
    private lateinit var btnLang: Button
    private lateinit var btnSpeak: Button
    private lateinit var elsaView: ElsaView
    private lateinit var commands: CommandHandler

    // false = English (default), true = Urdu
    private var urduMode = false

    private val handler = Handler(Looper.getMainLooper())
    private var watchdog: Runnable? = null

    private var recognizer: SpeechRecognizer? = null
    private var listeningNow = false
    private var gotAnything = false
    private var currentStrategy = OfflineStrategy.ON_DEVICE
    private var retryCount = 0

    private val micLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startVoiceInput()
            } else {
                Toast.makeText(this, "Microphone permission is needed", Toast.LENGTH_LONG).show()
            }
        }

    private val callPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            elsaView.setListening(true)
        }

        override fun onBeginningOfSpeech() {
            gotAnything = true
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            if (!partial.isNullOrEmpty()) {
                gotAnything = true
                txtResult.text = partial
            }
        }

        override fun onResults(results: Bundle?) {
            if (!listeningNow) return
            val heard = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            finishListening()
            if (!heard.isNullOrEmpty()) {
                txtResult.text = "You said: $heard"
                elsaView.celebrate()
                commands.handle(heard)
            } else {
                txtResult.text = notHeardMessage()
            }
        }

        override fun onError(error: Int) {
            if (!listeningNow) return
            Log.w(TAG, "Offline SpeechRecognizer failed with code $error on $currentStrategy")

            when (error) {
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                SpeechRecognizer.ERROR_NO_MATCH -> {
                    finishListening()
                    txtResult.text = notHeardMessage()
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    finishListening()
                    txtResult.text = "Microphone permission is missing"
                }
                SpeechRecognizer.ERROR_SERVER_DISCONNECTED,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    if (retryCount < 2) {
                        retryCount++
                        restartWithStrategy(currentStrategy, delayMs = 300L)
                    } else {
                        tryNextFallback(error)
                    }
                }
                else -> tryNextFallback(error)
            }
        }

        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        txtResult = findViewById(R.id.txtResult)
        txtStatus = findViewById(R.id.txtStatus)
        txtSpeaker = findViewById(R.id.txtSpeaker)
        btnLang = findViewById(R.id.btnLang)
        btnSpeak = findViewById(R.id.btnSpeak)
        elsaView = findViewById(R.id.elsaView)
        commands = CommandHandler(this)
        Speaker.init(this)
        Speaker.onSpeakingChanged = { on -> elsaView.setSpeaking(on) }

        setStatus("Ready")

        updateSpeakerIcon()
        txtSpeaker.setOnClickListener {
            val turnOn = !Speaker.enabled
            Speaker.setEnabled(turnOn)
            updateSpeakerIcon()
            if (turnOn) {
                Toast.makeText(this, "Voice replies ON", Toast.LENGTH_SHORT).show()
                Speaker.speak("Okay, I will reply with my voice", false)
            } else {
                Toast.makeText(this, "Voice replies OFF", Toast.LENGTH_SHORT).show()
            }
        }

        updateLangButton()
        btnLang.setOnClickListener {
            urduMode = !urduMode
            updateLangButton()
            txtResult.text = if (urduMode) "اردو میں بولیں" else "Say a command"
        }

        btnSpeak.setOnClickListener { startVoiceInput() }

        val callPerms = listOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS
        ).filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (callPerms.isNotEmpty()) {
            callPermissionLauncher.launch(callPerms.toTypedArray())
        }
    }

    private fun setStatus(text: String) {
        txtStatus.text = text
    }

    private fun updateLangButton() {
        if (urduMode) {
            btnLang.text = "اردو"
            btnLang.contentDescription = "Language: Urdu. Tap to switch to English."
        } else {
            btnLang.text = "English"
            btnLang.contentDescription = "Language: English. Tap to switch to Urdu."
        }
    }

    private fun updateSpeakerIcon() {
        if (Speaker.enabled) {
            txtSpeaker.setImageResource(R.drawable.ic_volume_up)
            txtSpeaker.alpha = 1f
            txtSpeaker.contentDescription = "Voice replies are on. Tap to turn off."
        } else {
            txtSpeaker.setImageResource(R.drawable.ic_volume_off)
            txtSpeaker.alpha = 0.7f
            txtSpeaker.contentDescription = "Voice replies are off. Tap to turn on."
        }
    }

    private fun canUseOnDeviceRecognizer(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(this)
    }

    private fun hasAnyOfflineRecognizer(): Boolean {
        return canUseOnDeviceRecognizer() || SpeechRecognizer.isRecognitionAvailable(this)
    }

    private fun startVoiceInput() {
        if (listeningNow) {
            if (recognizer == null) {
                finishListening()
                txtResult.text = "Stopped"
            } else {
                recognizer?.stopListening()
            }
            return
        }

        if (!hasMicPermission()) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        if (!hasAnyOfflineRecognizer()) {
            txtResult.text = "Voice input is not available on this phone"
            return
        }

        retryCount = 0
        val initialStrategy = if (canUseOnDeviceRecognizer()) {
            OfflineStrategy.ON_DEVICE
        } else {
            OfflineStrategy.PREFER_OFFLINE_LANG
        }
        startOfflineListening(initialStrategy)
    }

    private fun tryNextFallback(lastError: Int) {
        val next = when (currentStrategy) {
            OfflineStrategy.ON_DEVICE -> {
                if (SpeechRecognizer.isRecognitionAvailable(this)) {
                    OfflineStrategy.PREFER_OFFLINE_LANG
                } else {
                    null
                }
            }
            OfflineStrategy.PREFER_OFFLINE_LANG -> {
                if (!urduMode) OfflineStrategy.PREFER_OFFLINE_DEFAULT else null
            }
            OfflineStrategy.PREFER_OFFLINE_DEFAULT -> null
        }

        if (next != null) {
            restartWithStrategy(next, delayMs = 0L)
            return
        }

        finishListening()
        txtResult.text = when (lastError) {
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                if (urduMode) {
                    "اس زبان کا آف لائن پیک فون میں موجود نہیں ہے"
                } else {
                    "Please download the offline speech language pack in phone Settings"
                }
            }
            else -> notHeardMessage()
        }
    }

    private fun restartWithStrategy(strategy: OfflineStrategy, delayMs: Long) {
        watchdog?.let { handler.removeCallbacks(it) }
        recognizer?.destroy()
        recognizer = null
        if (delayMs > 0L) {
            handler.postDelayed({
                if (listeningNow) startOfflineListening(strategy)
            }, delayMs)
        } else {
            startOfflineListening(strategy)
        }
    }

    private fun startOfflineListening(strategy: OfflineStrategy) {
        recognizer?.destroy()
        recognizer = null
        gotAnything = false
        currentStrategy = strategy
        listeningNow = true

        val useOnDevice = strategy == OfflineStrategy.ON_DEVICE && canUseOnDeviceRecognizer()
        val newRecognizer = if (useOnDevice) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
        } else {
            SpeechRecognizer.createSpeechRecognizer(this)
        }
        newRecognizer.setRecognitionListener(listener)
        recognizer = newRecognizer

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            when (strategy) {
                OfflineStrategy.ON_DEVICE,
                OfflineStrategy.PREFER_OFFLINE_LANG -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (urduMode) "ur-PK" else "en-US")
                }
                OfflineStrategy.PREFER_OFFLINE_DEFAULT -> {
                    // Leave language unset so the device uses its installed offline voice pack.
                }
            }
        }

        btnSpeak.text = if (urduMode) "سن رہی ہوں... روکنے کے لیے دبائیں" else "Listening... tap to stop"
        txtResult.text = if (urduMode) "سن رہی ہوں..." else "Listening..."
        setStatus("Listening…")
        elsaView.setListening(true)

        try {
            newRecognizer.startListening(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Could not start offline SpeechRecognizer", e)
            tryNextFallback(SpeechRecognizer.ERROR_CLIENT)
            return
        }

        watchdog?.let { handler.removeCallbacks(it) }
        val timeout = Runnable {
            if (listeningNow && !gotAnything) {
                recognizer?.cancel()
                finishListening()
                txtResult.text = notHeardMessage()
            }
        }
        watchdog = timeout
        handler.postDelayed(timeout, 10000)
    }

    private fun notHeardMessage(): String {
        return if (urduMode) {
            "آواز سنائی نہیں دی، دوبارہ کوشش کریں"
        } else {
            "I did not hear anything, try again"
        }
    }

    private fun finishListening() {
        listeningNow = false
        watchdog?.let { handler.removeCallbacks(it) }
        recognizer?.destroy()
        recognizer = null
        btnSpeak.text = "Tap and Speak"
        setStatus("Ready")
        elsaView.setListening(false)
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    override fun onDestroy() {
        Speaker.onSpeakingChanged = null
        watchdog?.let { handler.removeCallbacks(it) }
        recognizer?.destroy()
        recognizer = null
        super.onDestroy()
    }
}
