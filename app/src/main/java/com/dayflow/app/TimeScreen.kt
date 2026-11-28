package com.dayflow.app

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun NumField(v: String, unit: String, onChange: (String) -> Unit) {
    val p = pal
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = v,
            onValueChange = { s -> onChange(s.filter { c -> c.isDigit() }.take(3)) },
            singleLine = true,
            modifier = Modifier.width(72.dp),
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(textAlign = TextAlign.Center, fontSize = 18.sp, color = p.ink),
            colors = fieldColors()
        )
        Text(unit, color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
fun TimeScreen() {
    val p = pal
    val d = Store.data
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var hh by remember { mutableStateOf("0") }
    var mm by remember { mutableStateOf("5") }
    var ss by remember { mutableStateOf("0") }
    var label by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }

    fun read(): Long =
        ((hh.toLongOrNull() ?: 0L) * 3600L + (mm.toLongOrNull() ?: 0L) * 60L + (ss.toLongOrNull() ?: 0L)) * 1000L

    fun sync() {
        if (!Timers.tRun && !Timers.tPaused) Timers.tLeft = read()
    }

    fun preset(sec: Long) {
        Timers.resetT()
        hh = (sec / 3600).toString()
        mm = (sec % 3600 / 60).toString()
        ss = (sec % 60).toString()
        Timers.tLeft = sec * 1000L
    }

    fun pickDate() {
        val n = LocalDate.now()
        DatePickerDialog(
            ctx,
            { _, y, m, dd -> date = LocalDate.of(y, m + 1, dd).toString() },
            n.year, n.monthValue - 1, n.dayOfMonth
        ).show()
    }

    fun addDay() {
        val l = label.trim()
        if (l.isEmpty() || date.isEmpty()) return
        Store.update { s -> s.copy(days = s.days + Countdown(uid(), l, date)) }
        label = ""
        date = ""
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Head("Time", "Timer, focus and countdowns")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Timer", tab == 0) { tab = 0 }
            Pill("Pomodoro", tab == 1) { tab = 1 }
        }
        Spacer(Modifier.height(12.dp))
        if (tab == 0) {
            Panel {
                Text(
                    fmtMs(Timers.tLeft), fontSize = 60.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Text(Timers.tMsg, color = p.muted, fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(10.dp))
                Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumField(hh, "h") { hh = it; sync() }
                    NumField(mm, "m") { mm = it; sync() }
                    NumField(ss, "s") { ss = it; sync() }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("5 min", false) { preset(300L) }
                    Pill("10 min", false) { preset(600L) }
                    Pill("15 min", false) { preset(900L) }
                    Pill("30 min", false) { preset(1800L) }
                    Pill("1 hr", false) { preset(3600L) }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn(if (Timers.tRun) "Pause" else if (Timers.tPaused) "Resume" else "Start") { Timers.toggleT(read()) }
                    Btn("Reset", filled = false) {
                        Timers.resetT()
                        Timers.tLeft = read()
                    }
                }
            }
        } else {
            val n = if (d.pomoDay == todayStr()) d.pomoN else 0
            val f = if (n > 0 && n % 4 == 0) 4 else n % 4
            Panel {
                Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Focus", Timers.pMode == 25) { Timers.setP(25) }
                    Pill("Short", Timers.pMode == 5) { Timers.setP(5) }
                    Pill("Long", Timers.pMode == 15) { Timers.setP(15) }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    fmtMs(Timers.pLeft), fontSize = 60.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Text(Timers.pMsg, color = p.muted, fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.align(Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (i in 0..3) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(if (i < f) p.accent else p.line))
                    }
                    Text("$n done today", color = p.muted, fontSize = 13.sp)
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn(if (Timers.pRun) "Pause" else "Start") { Timers.toggleP() }
                    Btn("Reset", filled = false) { Timers.setP(Timers.pMode) }
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        Text("Day counter", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Panel {
            Field(label, { label = it }, "What is it for? (exam, deadline...)", Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(if (date.isEmpty()) "Pick a date" else date, filled = false) { pickDate() }
                Btn("Add") { addDay() }
            }
        }
        d.days.sortedBy { it.date }.forEach { c -> DayRow(c) }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun DayRow(c: Countdown) {
    val p = pal
    val target = LocalDate.parse(c.date)
    val n = ChronoUnit.DAYS.between(LocalDate.now(), target).toInt()
    val a = Math.abs(n)
    Panel(Modifier.padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(84.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (n == 0) "Today" else "$a",
                    fontSize = if (n == 0) 24.sp else 34.sp, fontWeight = FontWeight.ExtraBold,
                    color = if (n < 0) p.muted else p.ink
                )
                val unit = if (n == 0) "" else (if (a == 1) "day" else "days") + (if (n < 0) " ago" else " left")
                Text(unit, color = p.muted, fontSize = 12.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(c.label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(target.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")), color = p.muted, fontSize = 13.sp)
            }
            Text(
                "\u00D7", color = p.muted, fontSize = 22.sp,
                modifier = Modifier.clickable { Store.update { s -> s.copy(days = s.days.filter { it.id != c.id }) } }.padding(8.dp)
            )
        }
    }
}
