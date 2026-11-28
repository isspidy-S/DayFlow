package com.dayflow.app

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.gson.Gson
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID

data class Cat(val id: String, val name: String)
data class Sub(val id: String, val text: String, val done: Boolean)
data class Task(
    val id: String, val text: String, val cat: String, val pri: Int, val done: Boolean, val subs: List<Sub>,
    val tFrom: String = "", val tTo: String = "", val day: String = ""
)
data class Goal(val id: String, val text: String, val done: Boolean)
data class MonthPlan(val goals: List<Goal> = emptyList(), val weeks: List<List<Goal>> = listOf(emptyList()))
data class Habit(val id: String, val name: String, val emo: String, val sec: String, val created: String, val done: Set<String>)
data class Countdown(val id: String, val label: String, val date: String)
data class Mark(val imp: Boolean = false, val ev: Boolean = false, val emo: String = "", val text: String = "")
data class Plan(val id: String, val text: String, val hour: Int, val done: Boolean)
data class Prefs(
    val theme: Int = 1,
    val accent: Int = 0,
    val font: Int = 0,
    val size: Int = 1,
    val name: String = "",
    val mon: Boolean = false,
    val h24: Boolean = false,
    val quote: Boolean = true,
    val pet: Boolean = true,
    val hideDone: Boolean = false,
    val sound: Boolean = true,
    val vib: Boolean = true,
    val remOn: Boolean = false,
    val remH: Int = 18,
    val remM: Int = 0,
    val remEvery: Int = 0,
    val widgetShape: Int = 0
)
data class AppData(
    val cats: List<Cat> = listOf(Cat("c1", "Household"), Cat("c2", "Study"), Cat("c3", "Work")),
    val tasks: List<Task> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val days: List<Countdown> = emptyList(),
    val marks: Map<String, Mark> = emptyMap(),
    val plans: Map<String, List<Plan>> = emptyMap(),
    val months: Map<String, MonthPlan> = emptyMap(),
    val pomoDay: String = "",
    val pomoN: Int = 0,
    val prefs: Prefs = Prefs()
)

object Store {
    var data by mutableStateOf(AppData())
        private set
    private var sp: SharedPreferences? = null
    private var appCtx: Context? = null
    private val gson = Gson()

    fun init(ctx: Context) {
        if (sp != null) return
        val p = ctx.applicationContext.getSharedPreferences("dayflow", Context.MODE_PRIVATE)
        sp = p
        appCtx = ctx.applicationContext
        val s = p.getString("data", null)
        if (s != null) {
            try {
                val loaded = gson.fromJson(s, AppData::class.java)
                if (loaded != null) data = loaded
            } catch (e: Exception) {
            }
        }
    }

    fun update(f: (AppData) -> AppData) {
        data = f(data)
        sp?.edit()?.putString("data", gson.toJson(data))?.apply()
        val c = appCtx
        if (c != null) {
            try {
                Widgets.refresh(c)
            } catch (e: Exception) {
            }
        }
    }

    fun json(): String = gson.toJson(data)

    fun restore(s: String): Boolean {
        return try {
            val d = gson.fromJson(s, AppData::class.java)
            if (d == null) {
                false
            } else {
                update { d }
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    fun reset() {
        update { AppData() }
    }
}

fun uid(): String = UUID.randomUUID().toString().take(8)
fun todayStr(): String = LocalDate.now().toString()

fun fmtT(v: String, h24: Boolean): String {
    return try {
        LocalTime.parse(v).format(DateTimeFormatter.ofPattern(if (h24) "HH:mm" else "h:mm a"))
    } catch (e: Exception) {
        v
    }
}

fun overdue(t: Task): Boolean {
    if (t.done) return false
    val v = if (t.tTo.isNotEmpty()) t.tTo else t.tFrom
    if (v.isEmpty() || t.day.isEmpty()) return false
    return try {
        LocalDateTime.of(LocalDate.parse(t.day), LocalTime.parse(v)).isBefore(LocalDateTime.now())
    } catch (e: Exception) {
        false
    }
}

fun hourLabel(h: Int, h24: Boolean): String =
    if (h24) "%02d:00".format(h) else "${if (h % 12 == 0) 12 else h % 12} ${if (h < 12) "AM" else "PM"}"

fun fmtMs(ms: Long): String {
    val s = (ms + 999) / 1000
    val h = s / 3600
    val m = s % 3600 / 60
    val c = s % 60
    return (if (h > 0) "$h:" else "") + "%02d:%02d".format(m, c)
}

fun weekLetters(mon: Boolean): List<String> =
    if (mon) listOf("M", "T", "W", "T", "F", "S", "S") else listOf("S", "M", "T", "W", "T", "F", "S")

fun monthRows(ym: YearMonth, mon: Boolean): List<List<Int>> {
    val first = ym.atDay(1).dayOfWeek.value
    val lead = if (mon) first - 1 else first % 7
    val cells = List(lead) { 0 } + (1..ym.lengthOfMonth()).toList()
    val padded = cells + List((7 - cells.size % 7) % 7) { 0 }
    return padded.chunked(7)
}

fun weekOf(day: LocalDate, mon: Boolean): List<LocalDate> {
    val dow = day.dayOfWeek.value
    val off = if (mon) dow - 1 else dow % 7
    val start = day.minusDays(off.toLong())
    return List(7) { start.plusDays(it.toLong()) }
}

object Timers {
    var tRun by mutableStateOf(false)
    var tPaused by mutableStateOf(false)
    var tLeft by mutableStateOf(300000L)
    var tEnd = 0L
    var tMsg by mutableStateOf("")
    var pRun by mutableStateOf(false)
    var pLeft by mutableStateOf(1500000L)
    var pEnd = 0L
    var pMode by mutableStateOf(25)
    var pMsg by mutableStateOf("Focus session")

    fun alert(ctx: Context) {
        val pr = Store.data.prefs
        if (pr.sound) {
            try {
                ToneGenerator(AudioManager.STREAM_ALARM, 90).startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 700)
            } catch (e: Exception) {
            }
        }
        if (pr.vib) {
            try {
                val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                v?.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
            } catch (e: Exception) {
            }
        }
    }

    fun toggleT(readMs: Long) {
        val now = SystemClock.elapsedRealtime()
        if (tRun) {
            tLeft = maxOf(0L, tEnd - now)
            tRun = false
            tPaused = true
        } else {
            if (!tPaused) tLeft = readMs
            if (tLeft <= 0L) return
            tEnd = now + tLeft
            tRun = true
            tPaused = false
            tMsg = ""
        }
    }

    fun resetT() {
        tRun = false
        tPaused = false
        tMsg = ""
    }

    fun toggleP() {
        val now = SystemClock.elapsedRealtime()
        if (pRun) {
            pLeft = maxOf(0L, pEnd - now)
            pRun = false
        } else {
            pEnd = now + pLeft
            pRun = true
        }
    }

    fun setP(m: Int, msg: String? = null) {
        pMode = m
        pRun = false
        pLeft = m * 60000L
        pMsg = msg ?: when (m) {
            25 -> "Focus session"
            5 -> "Short break"
            else -> "Long break"
        }
    }

    fun tick(ctx: Context) {
        val now = SystemClock.elapsedRealtime()
        if (tRun) {
            val l = tEnd - now
            if (l <= 0L) {
                tRun = false
                tPaused = false
                tLeft = 0L
                tMsg = "Time\u2019s up!"
                alert(ctx)
            } else {
                tLeft = l
            }
        }
        if (pRun) {
            val l = pEnd - now
            if (l <= 0L) {
                alert(ctx)
                pRun = false
                if (pMode == 25) {
                    var n = 0
                    Store.update { d ->
                        val same = d.pomoDay == todayStr()
                        n = (if (same) d.pomoN else 0) + 1
                        d.copy(pomoDay = todayStr(), pomoN = n)
                    }
                    setP(if (n % 4 == 0) 15 else 5, "Focus done! Time for a break.")
                } else {
                    setP(25, "Break over. Ready to focus?")
                }
            } else {
                pLeft = l
            }
        }
    }
}

val QUOTES: List<Pair<String, String>> = listOf(
    "The only way to do great work is to love what you do." to "Steve Jobs",
    "Well done is better than well said." to "Benjamin Franklin",
    "Do what you can, with what you have, where you are." to "Theodore Roosevelt",
    "A journey of a thousand miles begins with a single step." to "Lao Tzu",
    "Imagination is more important than knowledge." to "Albert Einstein",
    "Education is the most powerful weapon which you can use to change the world." to "Nelson Mandela",
    "Genius is one percent inspiration and ninety-nine percent perspiration." to "Thomas Edison",
    "Waste no more time arguing what a good man should be. Be one." to "Marcus Aurelius",
    "You miss 100% of the shots you don\u2019t take." to "Wayne Gretzky",
    "Nothing in this world can take the place of persistence." to "Calvin Coolidge",
    "I attribute my success to this: I never gave or took any excuse." to "Florence Nightingale",
    "Success is the sum of small efforts, repeated day in and day out." to "Robert Collier",
    "Energy and persistence conquer all things." to "Benjamin Franklin",
    "Your time is limited, so don\u2019t waste it living someone else\u2019s life." to "Steve Jobs",
    "It does not matter how slowly you go as long as you do not stop." to "Confucius",
    "You must do the thing you think you cannot do." to "Eleanor Roosevelt",
    "Great things are done by a series of small things brought together." to "Vincent van Gogh",
    "The only thing we have to fear is fear itself." to "Franklin D. Roosevelt",
    "Knowing is not enough; we must apply. Willing is not enough; we must do." to "Johann Wolfgang von Goethe",
    "Failure is simply the opportunity to begin again, this time more intelligently." to "Henry Ford",
    "It is not the mountain we conquer, but ourselves." to "Edmund Hillary",
    "Life is 10% what happens to you and 90% how you react to it." to "Charles R. Swindoll",
    "He who has a why to live can bear almost any how." to "Friedrich Nietzsche",
    "Never put off till tomorrow what you can do today." to "Thomas Jefferson",
    "Do the difficult things while they are easy." to "Lao Tzu",
    "Great works are performed not by strength but by perseverance." to "Samuel Johnson",
    "I\u2019m not afraid of storms, for I\u2019m learning how to sail my ship." to "Louisa May Alcott",
    "Knowledge is power." to "Francis Bacon",
    "Time is what we want most, but what we use worst." to "William Penn",
    "Stay hungry, stay foolish." to "Steve Jobs",
    "Excellence is not an act, but a habit." to "Will Durant",
    "Lost time is never found again." to "Benjamin Franklin",
    "Those who cannot change their minds cannot change anything." to "George Bernard Shaw",
    "Wisely and slow; they stumble that run fast." to "William Shakespeare",
    "Start where you are. Use what you have. Do what you can." to "Arthur Ashe"
)
