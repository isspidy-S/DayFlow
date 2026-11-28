package com.dayflow.app

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val EMOS = listOf("\uD83C\uDF82", "\uD83C\uDF89", "\uD83D\uDC8D", "\u2708\uFE0F", "\uD83C\uDFE5", "\uD83D\uDCDA", "\uD83C\uDF93", "\u26BD")

@Composable
fun CalendarScreen() {
    val d = Store.data
    val p = pal
    var ym by remember { mutableStateOf(YearMonth.now()) }
    var sel by remember { mutableStateOf(LocalDate.now()) }
    var markFor by remember { mutableStateOf<LocalDate?>(null) }
    var slot by remember { mutableStateOf<Int?>(null) }
    val today = LocalDate.now()
    val h24 = d.prefs.h24
    val mk = d.marks[sel.toString()]

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Head(ym.month.getDisplayName(TextStyle.FULL, Locale.getDefault()), "${ym.year}. Press and hold a date to mark it.")
            }
            Text("\u2039", fontSize = 28.sp, modifier = Modifier.clickable { ym = ym.minusMonths(1) }.padding(12.dp))
            Text("\u203A", fontSize = 28.sp, modifier = Modifier.clickable { ym = ym.plusMonths(1) }.padding(12.dp))
        }
        Panel {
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
                            val key = date.toString()
                            DayCell(date, n, date == sel, date == today, d.marks[key], (d.plans[key] ?: emptyList()).isNotEmpty(), { sel = date }, { markFor = date })
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Text(sel.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (mk != null && (mk.imp || mk.ev)) {
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (mk.imp) Text("Important", color = Red, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                if (mk.ev) Text("${mk.emo.ifBlank { "\uD83D\uDCCC" }} ${mk.text}", color = p.muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Press and hold an hour to add a task.", color = p.muted, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Schedule(sel, d, h24) { slot = it }
        Spacer(Modifier.height(22.dp))
        MonthlyPlan(ym)
        Spacer(Modifier.height(24.dp))
    }

    val mf = markFor
    if (mf != null) MarkDialog(mf) { markFor = null }
    val sl = slot
    if (sl != null) SlotDialog(sel, sl, h24) { slot = null }
}

@Composable
fun RowScope.DayCell(
    date: LocalDate, n: Int, selected: Boolean, today: Boolean,
    mark: Mark?, hasPlan: Boolean, onTap: () -> Unit, onLong: () -> Unit
) {
    val p = pal
    Box(
        Modifier
            .weight(1f)
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .then(
                if (selected) Modifier.background(p.accent)
                else if (today) Modifier.border(1.5.dp, p.ink, CircleShape)
                else Modifier
            )
            .pointerInput(date) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLong() })
            },
        contentAlignment = Alignment.Center
    ) {
        Text("$n", color = if (selected) p.onAccent else p.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        if (mark != null && mark.imp) {
            Box(Modifier.align(Alignment.TopStart).padding(top = 5.dp, start = 7.dp).size(6.dp).clip(CircleShape).background(Red))
        }
        if (mark != null && mark.ev) {
            Text(
                if (mark.emo.isBlank()) "\uD83D\uDCCC" else mark.emo, fontSize = 10.sp,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 3.dp)
            )
        }
        if (hasPlan) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp).size(4.dp).clip(CircleShape).background(if (selected) p.onAccent else p.accent))
        }
    }
}

@Composable
fun Schedule(sel: LocalDate, d: AppData, h24: Boolean, onLong: (Int) -> Unit) {
    val p = pal
    val key = sel.toString()
    val plans = d.plans[key] ?: emptyList()
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30000)
            now = LocalTime.now()
        }
    }
    val isToday = sel == LocalDate.now()
    val st = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(0, (if (isToday) now.hour else 7) - 1))
    Surface(
        Modifier.fillMaxWidth().height(400.dp),
        shape = RoundedCornerShape(22.dp), color = p.bg, border = BorderStroke(1.dp, p.line)
    ) {
        LazyColumn(state = st) {
            items(24) { h ->
                val its = plans.filter { it.hour == h }
                Box(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 58.dp)
                            .pointerInput(h, key) { detectTapGestures(onLongPress = { onLong(h) }) }
                    ) {
                        Text(
                            hourLabel(h, h24),
                            modifier = Modifier.width(62.dp).padding(top = 8.dp, end = 10.dp),
                            textAlign = TextAlign.End, color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                        )
                        Column(Modifier.weight(1f).padding(vertical = 5.dp, horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            its.forEach { pl -> PlanItem(pl, key) }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
                    if (isToday && now.hour == h) {
                        Box(Modifier.offset(y = 58.dp * (now.minute / 60f)).fillMaxWidth().height(2.dp).background(p.accent))
                    }
                }
            }
        }
    }
}

@Composable
fun PlanItem(pl: Plan, key: String) {
    val p = pal
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(p.field).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dot(pl.done, p.accent, 18.dp) {
            Store.update { s ->
                val list = (s.plans[key] ?: emptyList()).map { if (it.id == pl.id) it.copy(done = !it.done) else it }
                s.copy(plans = s.plans + (key to list))
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            pl.text, modifier = Modifier.weight(1f), fontSize = 14.sp,
            color = if (pl.done) p.muted else p.ink,
            textDecoration = if (pl.done) TextDecoration.LineThrough else null
        )
        Text(
            "\u00D7", color = p.muted, fontSize = 18.sp,
            modifier = Modifier.clickable {
                Store.update { s ->
                    val list = (s.plans[key] ?: emptyList()).filter { it.id != pl.id }
                    s.copy(plans = s.plans + (key to list))
                }
            }.padding(4.dp)
        )
    }
}

@Composable
fun SlotDialog(date: LocalDate, h: Int, h24: Boolean, onClose: () -> Unit) {
    val p = pal
    var t by remember { mutableStateOf("") }
    val key = date.toString()
    fun save() {
        val v = t.trim()
        if (v.isEmpty()) return
        Store.update { s ->
            val list = (s.plans[key] ?: emptyList()) + Plan(uid(), v, h, false)
            s.copy(plans = s.plans + (key to list))
        }
        onClose()
    }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = p.bg, titleContentColor = p.ink, textContentColor = p.ink,
        title = { Text("Add a task at ${hourLabel(h, h24)}") },
        text = { Field(t, { t = it }, "What are you doing?", Modifier.fillMaxWidth(), onDone = { save() }) },
        confirmButton = { TextButton(onClick = { save() }) { Text("Add", color = p.ink) } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel", color = p.muted) } }
    )
}

@Composable
fun MarkDialog(date: LocalDate, onClose: () -> Unit) {
    val p = pal
    val key = date.toString()
    val cur = Store.data.marks[key] ?: Mark()
    var editing by remember { mutableStateOf(false) }
    var emo by remember { mutableStateOf(cur.emo) }
    var txt by remember { mutableStateOf(cur.text) }
    fun put(m: Mark) {
        Store.update { s -> s.copy(marks = if (!m.imp && !m.ev) s.marks - key else s.marks + (key to m)) }
    }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = p.bg, titleContentColor = p.ink, textContentColor = p.ink,
        title = { Text(date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Pill(if (cur.imp) "Remove important" else "Mark as important", cur.imp, Red) { put(cur.copy(imp = !cur.imp)) }
                when {
                    editing -> {
                        Field(emo, { emo = it.take(8) }, "Type any emoji", Modifier.fillMaxWidth())
                        Row(Modifier.horizontalScroll(rememberScrollState())) {
                            EMOS.forEach { e -> Text(e, fontSize = 24.sp, modifier = Modifier.clickable { emo = e }.padding(4.dp)) }
                        }
                        Field(txt, { txt = it }, "Write about the event", Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Btn("Save event") {
                                put(cur.copy(ev = true, emo = emo.trim(), text = txt.trim()))
                                editing = false
                            }
                            Btn("Cancel", filled = false) { editing = false }
                        }
                    }
                    cur.ev -> {
                        Text("${cur.emo.ifBlank { "\uD83D\uDCCC" }} ${cur.text}", fontSize = 16.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill("Edit event", false) { editing = true }
                            Pill("Remove event", false) { put(cur.copy(ev = false, emo = "", text = "")) }
                        }
                    }
                    else -> Pill("Mark as event", false) { editing = true }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close", color = p.ink) } }
    )
}

@Composable
fun GoalRow(g: Goal, onToggle: () -> Unit, onDelete: () -> Unit) {
    val p = pal
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Dot(g.done, p.accent, 22.dp) { onToggle() }
        Spacer(Modifier.width(10.dp))
        Text(
            g.text, modifier = Modifier.weight(1f), fontSize = 15.sp,
            color = if (g.done) p.muted else p.ink,
            textDecoration = if (g.done) TextDecoration.LineThrough else null
        )
        Text("\u00D7", color = p.muted, fontSize = 20.sp, modifier = Modifier.clickable { onDelete() }.padding(6.dp))
    }
}

@Composable
fun MonthlyPlan(ym: YearMonth) {
    val d = Store.data
    val p = pal
    val key = ym.toString()
    val mp = d.months[key] ?: MonthPlan()
    var wk by remember(key) { mutableStateOf(0) }
    var mtxt by remember(key) { mutableStateOf("") }
    var wtxt by remember(key) { mutableStateOf("") }
    val wi = minOf(wk, mp.weeks.size - 1)

    fun save(m: MonthPlan) {
        Store.update { s -> s.copy(months = s.months + (key to m)) }
    }
    fun addM() {
        val v = mtxt.trim()
        if (v.isEmpty()) return
        save(mp.copy(goals = mp.goals + Goal(uid(), v, false)))
        mtxt = ""
    }
    fun editW(f: (List<Goal>) -> List<Goal>) {
        save(mp.copy(weeks = mp.weeks.mapIndexed { i, g -> if (i == wi) f(g) else g }))
    }
    fun addW() {
        val v = wtxt.trim()
        if (v.isEmpty()) return
        editW { l -> l + Goal(uid(), v, false) }
        wtxt = ""
    }

    Panel {
        Text("Monthly plan", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(mtxt, { mtxt = it }, "Add a target for this month", Modifier.weight(1f), onDone = { addM() })
            Btn("Add") { addM() }
        }
        mp.goals.forEach { g ->
            GoalRow(
                g,
                { save(mp.copy(goals = mp.goals.map { if (it.id == g.id) it.copy(done = !it.done) else it })) },
                { save(mp.copy(goals = mp.goals.filter { it.id != g.id })) }
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.padding(start = 10.dp).width(2.dp).fillMaxHeight().background(p.line))
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text("Weekly plan", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    mp.weeks.forEachIndexed { i, _ -> CatChip("Week ${i + 1}", i == wi, { wk = i }, null) }
                    if (mp.weeks.size < 5) {
                        CatChip("+", false, {
                            save(mp.copy(weeks = mp.weeks.plusElement(emptyList())))
                            wk = mp.weeks.size
                        }, null)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field(wtxt, { wtxt = it }, "Add a target for week ${wi + 1}", Modifier.weight(1f), onDone = { addW() })
                    Btn("Add") { addW() }
                }
                mp.weeks[wi].forEach { g ->
                    GoalRow(
                        g,
                        { editW { l -> l.map { if (it.id == g.id) it.copy(done = !it.done) else it } } },
                        { editW { l -> l.filter { it.id != g.id } } }
                    )
                }
                if (mp.weeks.size > 1 && wi == mp.weeks.size - 1) {
                    Text(
                        "Remove this week", color = p.muted, fontSize = 13.sp,
                        modifier = Modifier.padding(top = 12.dp).clickable {
                            save(mp.copy(weeks = mp.weeks.dropLast(1)))
                            wk = mp.weeks.size - 2
                        }
                    )
                }
            }
        }
    }
}
