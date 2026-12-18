package com.example.elsa

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CommandHandler(private val context: Context) {

    companion object {
        private const val TAG = "CommandHandler"

        private val urduNumberWords = mapOf(
            "ایک" to 1, "دو" to 2, "تین" to 3, "چار" to 4, "پانچ" to 5, "چھ" to 6,
            "سات" to 7, "آٹھ" to 8, "نو" to 9, "دس" to 10, "گیارہ" to 11, "بارہ" to 12
        )

        private val englishUnits = mapOf(
            "zero" to 0, "oh" to 0, "o" to 0,
            "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
            "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
            "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14,
            "fifteen" to 15, "sixteen" to 16, "seventeen" to 17, "eighteen" to 18,
            "nineteen" to 19
        )

        private val englishTens = mapOf(
            "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50
        )

        /**
         * Parses an alarm time from either numeric ("7:30 am", "19 05") or spoken word
         * transcriptions ("seven thirty a m", "six o clock", "الارم سات بجے").
         */
        internal fun parseAlarmTime(rawText: String): Pair<Int, Int>? {
            val clean = rawText.lowercase()
                .replace(".", "")
                .replace("'", " ")
                .replace(Regex("""\bo\s+clock\b"""), " ")
                .replace(Regex("""\boclock\b"""), " ")
                .replace(Regex("""\ba\s+m\b"""), "am")
                .replace(Regex("""\bp\s+m\b"""), "pm")
                .replace(Regex("""\s+"""), " ")
                .trim()

            var period = when {
                clean.contains("pm") || clean.contains("شام") || clean.contains("رات") || clean.contains("دوپہر") -> "pm"
                clean.contains("am") || clean.contains("صبح") -> "am"
                else -> ""
            }

            var hour: Int? = null
            var minute = 0

            val digitMatch = Regex("""\b(\d{1,2})(?:[:\s](\d{1,2}))?\s*(am|pm)?\b""").find(clean)
            if (digitMatch != null) {
                hour = digitMatch.groupValues[1].toIntOrNull()
                minute = digitMatch.groupValues[2].ifEmpty { "0" }.toIntOrNull() ?: 0
                if (period.isEmpty() && digitMatch.groupValues[3].isNotEmpty()) {
                    period = digitMatch.groupValues[3]
                }
            } else {
                val tokens = clean.split(" ").filter { it.isNotEmpty() }
                val urduHour = tokens.firstNotNullOfOrNull { urduNumberWords[it] }
                if (urduHour != null) {
                    hour = urduHour
                } else {
                    val numbers = extractEnglishNumbers(tokens)
                    if (numbers.isNotEmpty()) {
                        hour = numbers[0]
                        if (numbers.size >= 2) {
                            minute = numbers[1]
                        }
                    }
                }
            }

            val parsedHour = hour ?: return null
            var adjustedHour = parsedHour
            if (period == "pm" && adjustedHour < 12) adjustedHour += 12
            if (period == "am" && adjustedHour == 12) adjustedHour = 0

            if (adjustedHour !in 0..23 || minute !in 0..59) return null
            return Pair(adjustedHour, minute)
        }

        private fun extractEnglishNumbers(tokens: List<String>): List<Int> {
            val result = mutableListOf<Int>()
            var i = 0
            while (i < tokens.size) {
                val word = tokens[i]
                when {
                    word in englishTens -> {
                        val tens = englishTens.getValue(word)
                        val next = tokens.getOrNull(i + 1)
                        val unit = if (next != null && next in englishUnits && englishUnits.getValue(next) in 1..9) {
                            i++
                            englishUnits.getValue(next)
                        } else {
                            0
                        }
                        result.add(tens + unit)
                    }
                    word in englishUnits -> {
                        val value = englishUnits.getValue(word)
                        // Handle spoken "oh five" -> 5 as a single minute value
                        if (value == 0 && (word == "oh" || word == "o") && result.isNotEmpty()) {
                            val next = tokens.getOrNull(i + 1)
                            val nextUnit = next?.let { englishUnits[it] }
                            if (nextUnit != null && nextUnit in 1..9) {
                                result.add(nextUnit)
                                i++
                            }
                        } else {
                            result.add(value)
                        }
                    }
                }
                i++
            }
            return result
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    // Jis zabaan mein command aayi, usi mein jawab diya jaye
    private var urdu = false

    init {
        Speaker.init(context)
    }

    // Yahan apne contacts ke naam add karein.
    private val callAliases = mapOf(
        "امی" to listOf("ami", "ammi", "mummy", "mama", "mom", "امی"),
        "امی جان" to listOf("ami", "ammi", "mummy", "mama", "mom"),
        "ابو" to listOf("abu", "abbu", "papa", "dad", "ابو"),
        "بھائی" to listOf("bhai", "bhaiya", "بھائی"),
        "باجی" to listOf("baji", "api", "آپی", "باجی"),
        "amy" to listOf("ami", "ammi", "mummy", "mama")
    )

    private val appNames = listOf(
        "انسٹاگرام" to "instagram",
        "انسٹا گرام" to "instagram",
        "فیس بک" to "facebook",
        "فیسبک" to "facebook",
        "واٹس ایپ" to "whatsapp",
        "واٹس اپ" to "whatsapp",
        "یوٹیوب" to "youtube",
        "گوگل" to "google",
        "کروم" to "chrome",
        "ٹک ٹاک" to "tiktok",
        "سنیپ چیٹ" to "snapchat",
        "ٹیلی گرام" to "telegram",
        "جی میل" to "gmail",
        "میپس" to "maps",
        "سیٹنگ" to "settings",
        "گیلری" to "gallery",
        "کیلکولیٹر" to "calculator",
        "میسج" to "messages",
        "فون" to "phone"
    )

    private fun normalize(raw: String): String {
        val urduDigits = "۰۱۲۳۴۵۶۷۸۹"
        val arabicDigits = "٠١٢٣٤٥٦٧٨٩"
        val sb = StringBuilder()
        for (c in raw.lowercase().trim()) {
            val i1 = urduDigits.indexOf(c)
            val i2 = arabicDigits.indexOf(c)
            sb.append(
                when {
                    i1 >= 0 -> '0' + i1
                    i2 >= 0 -> '0' + i2
                    c == 'ي' -> 'ی'
                    c == 'ك' -> 'ک'
                    else -> c
                }
            )
        }
        return sb.toString().replace("،", " ").replace("؟", " ").replace("۔", " ")
    }

    private fun has(text: String, vararg words: String) = words.any { text.contains(it) }

    private fun hasWord(text: String, word: String) = text.split(" ").contains(word)

    private fun say(english: String, urduText: String) {
        Speaker.speak(if (urdu) urduText else english, urdu)
    }

    fun handle(rawText: String) {
        urdu = rawText.any { it in '\u0600'..'\u06FF' }
        val text = normalize(rawText)
        when {
            has(text, "search", "سرچ", "تلاش", "ڈھونڈ") -> handleSearch(text)
            has(text, "call", "dial", "کال", "فون ملا", "فون کر") -> makeCall(text)
            has(text, "alarm", "الارم") -> setAlarm(text)
            has(text, "volume", "والیوم", "ولیوم", "آواز", "ساؤنڈ", "ساونڈ") -> changeVolume(text)
            has(text, "flashlight", "torch", "flash", "ٹارچ", "ٹورچ", "فلیش", "فلیس", "لائٹ") ||
                hasWord(text, "light") || hasWord(text, "lights") -> {
                val turnOff = has(
                    text, "off", "close", "بند", "آف", "اف", "اوف", "بجھا", "ختم"
                )
                setFlashlight(!turnOff)
            }
            has(text, "battery", "بیٹری") -> tellBattery()
            hasWord(text, "time") || has(text, "ٹائم", "وقت") -> tellTime()
            hasWord(text, "date") || has(text, "تاریخ", "ڈیٹ") -> tellDate()
            has(text, "open", "launch", "کھول", "اوپن", "چلاؤ", "چلا") -> openApp(text)
            else -> {
                toast("I did not understand: $rawText")
                say("Sorry, I did not understand", "معاف کیجیے، مجھے سمجھ نہیں آیا")
            }
        }
    }

    private fun toast(message: String) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        } else {
            mainHandler.post { Toast.makeText(context, message, Toast.LENGTH_LONG).show() }
        }
    }

    private fun launch(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun tellBattery() {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        toast("Battery: $level%")
        say("Battery is at $level percent", "بیٹری $level فیصد ہے")
    }

    private fun tellTime() {
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR)
        val h12 = if (hour == 0) 12 else hour
        val minute = cal.get(Calendar.MINUTE)
        val pm = cal.get(Calendar.AM_PM) == Calendar.PM
        val shown = "%d:%02d %s".format(h12, minute, if (pm) "PM" else "AM")
        toast(shown)
        say("It is $shown", "اس وقت $h12 بج کر $minute منٹ ہوئے ہیں")
    }

    private fun tellDate() {
        val now = Date()
        val shown = SimpleDateFormat("EEEE, d MMMM", Locale.ENGLISH).format(now)
        val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        toast(shown)
        say("Today is $shown", "آج $day تاریخ ہے")
    }

    private fun makeCall(text: String) {
        val filler = setOf(
            "call", "calling", "dial", "phone", "please", "to", "the", "a", "make",
            "کال", "کرو", "کریں", "کر", "دو", "دیں", "ملاؤ", "ملا", "فون",
            "کو", "پلیز", "لگاؤ", "لگا", "ذرا"
        )
        val name = text.split(" ")
            .filter { it.isNotEmpty() && it !in filler }
            .joinToString(" ")

        if (name.isEmpty()) {
            toast("Say who to call, like: call Ali")
            say("Who should I call?", "کس کو کال کروں؟")
            return
        }

        if (!hasPermission(Manifest.permission.CALL_PHONE)) {
            toast("Phone permission is missing. Open the Elsa app and tap Allow.")
            return
        }

        val digits = name.replace(" ", "")
        val number: String
        val shownName: String

        if (Regex("^\\+?[0-9]{5,}$").matches(digits)) {
            number = digits
            shownName = digits
        } else {
            if (!hasPermission(Manifest.permission.READ_CONTACTS)) {
                toast("Contacts permission is missing. Open the Elsa app and tap Allow.")
                return
            }
            val found = findContact(name)
            if (found == null) {
                toast("I could not find a contact named \"$name\"")
                say("I could not find that contact", "یہ نمبر مجھے نہیں ملا")
                return
            }
            shownName = found.first
            number = found.second
        }

        val cleanNumber = number.replace(Regex("[^+0-9]"), "")
        try {
            toast("Calling $shownName")
            say("Calling $shownName", "$shownName کو کال کر رہی ہوں")
            launch(Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleanNumber")))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to place call", e)
            toast("Could not make the call")
        }
    }

    private fun findContact(spoken: String): Pair<String, String>? {
        val candidates = mutableListOf(spoken)
        callAliases[spoken]?.let { candidates.addAll(it) }

        for (candidate in candidates) {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$candidate%"),
                null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    return Pair(it.getString(0), it.getString(1))
                }
            }
        }
        return null
    }

    private fun openApp(original: String) {
        var text = original
        if (has(text, "camera", "کیمرہ", "کیمرا")) {
            try {
                say("Opening camera", "کیمرہ کھول رہی ہوں")
                launch(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to open camera", e)
                toast("Could not open camera")
            }
            return
        }

        for ((urduName, english) in appNames) text = text.replace(urduName, english)

        val filler = setOf(
            "open", "launch", "the", "app", "please",
            "کھولو", "کھول", "کھولیں", "اوپن", "کرو", "کریں", "دو", "دیں",
            "کر", "ایپ", "پلیز", "کو", "چلاؤ", "چلا"
        )
        val name = text.split(" ")
            .filter { it.isNotEmpty() && it !in filler }
            .joinToString(" ")

        if (name.isEmpty()) {
            toast("Say which app to open, like: open Instagram")
            say("Which app should I open?", "کون سی ایپ کھولوں؟")
            return
        }

        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcher, 0)

        val match = apps.firstOrNull { it.loadLabel(pm).toString().lowercase() == name }
            ?: apps.firstOrNull { it.loadLabel(pm).toString().lowercase().contains(name) }

        if (match == null) {
            toast("I could not find an app named \"$name\"")
            say("I could not find that app", "یہ ایپ مجھے نہیں ملی")
            return
        }

        val label = match.loadLabel(pm).toString()
        val launchIntent = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
        if (launchIntent != null) {
            try {
                say("Opening $label", "$label کھول رہی ہوں")
                launch(launchIntent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to open $name", e)
                toast("Could not open $name")
            }
        } else {
            toast("Could not open $name")
        }
    }

    private fun handleSearch(text: String) {
        val useYoutube = has(text, "youtube", "یوٹیوب")

        var query = text
        listOf(
            "on youtube", "in youtube", "youtube", "یوٹیوب پر", "یوٹیوب",
            "on google", "in google", "google", "گوگل پر", "گوگل",
            "search", "open", "سرچ", "تلاش", "ڈھونڈو", "ڈھونڈ"
        ).forEach { query = query.replace(it, " ") }

        val filler = setOf(
            "the", "and", "for", "please", "on", "in", "a",
            "کرو", "کریں", "کر", "دو", "دیں", "پلیز", "پر", "میں", "کے", "لیے"
        )
        var words = query.split(" ").filter { it.isNotEmpty() }
        while (words.isNotEmpty() && words.first() in filler) words = words.drop(1)
        while (words.isNotEmpty() && words.last() in filler) words = words.dropLast(1)
        query = words.joinToString(" ")

        if (query.isEmpty()) {
            toast("Say what to search, like: search happy on youtube")
            say("What should I search for?", "کیا تلاش کروں؟")
            return
        }

        val url = if (useYoutube) {
            "https://www.youtube.com/results?search_query=" + Uri.encode(query)
        } else {
            "https://www.google.com/search?q=" + Uri.encode(query)
        }

        try {
            say("Searching for $query", "$query تلاش کر رہی ہوں")
            launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open search", e)
            toast("Could not open search")
        }
    }

    private fun setFlashlight(on: Boolean) {
        try {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId == null) {
                toast("Flashlight is not available on this device")
                return
            }
            manager.setTorchMode(cameraId, on)
            if (on) {
                say("Flashlight is on", "ٹارچ آن ہو گئی")
            } else {
                say("Flashlight is off", "ٹارچ بند ہو گئی")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle flashlight", e)
            toast("Flashlight is not available")
        }
    }

    private fun changeVolume(text: String) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val stream = AudioManager.STREAM_MUSIC
        val maxVolume = audio.getStreamMaxVolume(stream)

        when {
            has(text, "max", "full", "میکس", "میکسیمم", "فل", "پوری", "زیادہ سے زیادہ") -> {
                audio.setStreamVolume(stream, maxVolume, AudioManager.FLAG_SHOW_UI)
                say("Volume is at maximum", "آواز پوری کر دی")
            }
            has(text, "mute", "minimum", "میوٹ", "خاموش", "بالکل کم") -> {
                audio.setStreamVolume(stream, 0, AudioManager.FLAG_SHOW_UI)
            }
            has(text, "down", "low", "decrease", "lower", "quiet", "softer",
                "ڈاؤن", "ڈاون", "ڈون", "لو", "کم", "نیچے", "دھیم", "آہستہ", "گھٹا") -> {
                repeat(3) {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                }
                say("Volume decreased", "آواز کم کر دی")
            }
            has(text, "up", "high", "increase", "raise", "louder",
                "اپ", "آپ", "ہائی", "بڑھا", "اونچ", "زیادہ", "تیز", "اوپر") -> {
                repeat(3) {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                }
                say("Volume increased", "آواز بڑھا دی")
            }
            else -> toast("Say volume up, down, or max")
        }
    }

    private fun setAlarm(text: String) {
        val parsed = parseAlarmTime(text)
        if (parsed == null) {
            toast("Say a time, like: set alarm for 7 30 am")
            say("What time should I set the alarm for?", "الارم کس وقت کا لگاؤں؟")
            return
        }
        val (hour, minute) = parsed

        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Elsa alarm")
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        }
        try {
            launch(intent)
            toast("Alarm set for %02d:%02d".format(hour, minute))
            val h12 = if (hour % 12 == 0) 12 else hour % 12
            val ampm = if (hour >= 12) "PM" else "AM"
            say(
                "Alarm set for %d:%02d %s".format(h12, minute, ampm),
                "الارم لگا دیا"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set alarm", e)
            toast("Could not set alarm")
        }
    }
}
