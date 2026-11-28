package com.dayflow.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

fun relevantHabits(d: AppData, k: String): List<Habit> = d.habits.filter { it.created <= k }

fun dayState(d: AppData, k: String): Int {
    val r = relevantHabits(d, k)
    if (r.isEmpty()) return 0
    val n = r.count { k in it.done }
    return if (n == r.size) 2 else if (n * 2 >= r.size) 1 else 0
}

fun streak(h: Habit): Int {
    var n = 0
    var k = LocalDate.now()
    if (k.toString() !in h.done) k = k.minusDays(1)
    while (k.toString() in h.done) {
        n++
        k = k.minusDays(1)
    }
    return n
}

@Composable
fun HabitsScreen() {
    val d = Store.data
    val p = pal
    var hDay by remember { mutableStateOf(LocalDate.now()) }
    var hMon by remember { mutableStateOf(YearMonth.now()) }
    val today = LocalDate.now()
    val key = hDay.toString()
    val future = hDay.isAfter(today)
    val dn = d.habits.count { key in it.done }
    val dayName = if (hDay == today) "Today" else hDay.format(DateTimeFormatter.ofPattern("EEEE, d MMM"))
    val sub = if (d.habits.isEmpty()) "Add habits to each part of your day"
    else if (future) dayName else "$dayName, $dn of ${d.habits.size} done"

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Head("Habits", sub)
        Panel {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("\u2039", fontSize = 24.sp, modifier = Modifier.clickable { hDay = hDay.minusDays(7) }.padding(6.dp))
                val letters = weekLetters(d.prefs.mon)
                weekOf(hDay, d.prefs.mon).forEachIndexed { i, day ->
                    val sel = day == hDay
                    Column(Modifier.weight(1f).clickable { hDay = day }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(letters[i], color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Box(
                            Modifier.padding(top = 4.dp).size(34.dp).clip(CircleShape)
                                .then(
                                    if (sel) Modifier.background(p.accent)
                                    else if (day == today) Modifier.border(1.5.dp, p.ink, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${day.dayOfMonth}", color = if (sel) p.onAccent else p.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            Modifier.padding(top = 3.dp).size(5.dp).clip(CircleShape)
                                .background(if (dayState(d, day.toString()) == 2) p.accent else Color.Transparent)
                        )
                    }
                }
                Text("\u203A", fontSize = 24.sp, modifier = Modifier.clickable { hDay = hDay.plusDays(7) }.padding(6.dp))
            }
        }
        HabitSection("morning", "Morning", d, key, future)
        HabitSection("afternoon", "Afternoon", d, key, future)
        HabitSection("night", "Night", d, key, future)
        MonthCard(hMon, d) { hMon = it }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun HabitSection(id: String, label: String, d: AppData, key: String, future: Boolean) {
    val p = pal
    var name by remember { mutableStateOf("") }
    var emo by remember { mutableStateOf("") }
    val list = d.habits.filter { it.sec == id }
    fun add() {
        val n = name.trim()
        if (n.isEmpty()) return
        val h = Habit(uid(), n, emo.trim().take(8), id, todayStr(), emptySet())
        Store.update { s -> s.copy(habits = s.habits + h) }
        name = ""
        emo = ""
    }
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (list.isNotEmpty()) Text("${list.count { key in it.done }}/${list.size}", color = p.muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Field(emo, { emo = it.take(8) }, "\uD83D\uDE42", Modifier.width(72.dp))
            Field(name, { name = it }, "Add a ${label.lowercase()} habit", Modifier.weight(1f), onDone = { add() })
            Btn("Add") { add() }
        }
        if (list.isEmpty()) Text("No habits yet.", color = p.muted, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp))
        list.forEach { h -> HabitRow(h, key, future) }
    }
}

@Composable
fun HabitRow(h: Habit, key: String, future: Boolean) {
    val p = pal
    val done = key in h.done
    val s = streak(h)
    Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(1.dp).background(p.line))
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Dot(done, p.accent) {
            if (!future) {
                Store.update { st ->
                    st.copy(habits = st.habits.map {
                        if (it.id == h.id) it.copy(done = if (done) it.done - key else it.done + key) else it
                    })
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        if (h.emo.isNotBlank()) {
            Text(h.emo, fontSize = 20.sp)
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                h.name, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                color = if (done) p.muted else p.ink,
                textDecoration = if (done) TextDecoration.LineThrough else null
            )
            if (s > 0) Text("$s-day streak", color = p.muted, fontSize = 12.sp)
        }
        Text(
            "\u00D7", color = p.muted, fontSize = 20.sp,
            modifier = Modifier.clickable { Store.update { st -> st.copy(habits = st.habits.filter { it.id != h.id }) } }.padding(8.dp)
        )
    }
}

@Composable
fun MonthCard(ym: YearMonth, d: AppData, onMonth: (YearMonth) -> Unit) {
    val p = pal
    val today = LocalDate.now()
    val perfect = (1..ym.lengthOfMonth()).count { dayState(d, ym.atDay(it).toString()) == 2 }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("$perfect perfect ${if (perfect == 1) "day" else "days"}", color = p.muted, fontSize = 13.sp)
            }
            Text("\u2039", fontSize = 26.sp, modifier = Modifier.clickable { onMonth(ym.minusMonths(1)) }.padding(10.dp))
            Text("\u203A", fontSize = 26.sp, modifier = Modifier.clickable { onMonth(ym.plusMonths(1)) }.padding(10.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            weekLetters(d.prefs.mon).forEach { l ->
                Text(l, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, color = p.muted, fontSize = 12.sp)
            }
        }
        monthRows(ym, d.prefs.mon).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { n ->
                    if (n == 0) {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val date = ym.atDay(n)
                        val st = dayState(d, date.toString())
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).padding(3.dp).clip(CircleShape)
                                .then(
                                    if (st == 2) Modifier.background(p.accent)
                                    else if (st == 1) Modifier.background(p.half)
                                    else Modifier
                                )
                                .then(
                                    if (date == today) Modifier.border(1.5.dp, if (st == 2) p.onAccent else p.ink, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$n", fontSize = 14.sp, color = if (st == 2) p.onAccent else p.ink, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}
