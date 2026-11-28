package com.dayflow.app

import android.app.TimePickerDialog
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun Ring(frac: Float, label: String) {
    val p = pal
    val a by animateFloatAsState(frac, tween(700), label = "ring")
    Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val st = 6.dp.toPx()
            val s = Size(this.size.width - st, this.size.height - st)
            drawArc(p.line, -90f, 360f, false, Offset(st / 2, st / 2), s, style = Stroke(st))
            drawArc(p.accent, -90f, 360f * a, false, Offset(st / 2, st / 2), s, style = Stroke(st, cap = StrokeCap.Round))
        }
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun HomeScreen() {
    val d = Store.data
    val pr = d.prefs
    val p = pal
    val ctx = LocalContext.current
    var filter by remember { mutableStateOf("all") }
    var text by remember { mutableStateOf("") }
    var pri by remember { mutableStateOf(1) }
    var catSel by remember { mutableStateOf("") }
    var showTime by remember { mutableStateOf(false) }
    var tFrom by remember { mutableStateOf("") }
    var tTo by remember { mutableStateOf("") }
    var showAddCat by remember { mutableStateOf(false) }
    var newCat by remember { mutableStateOf("") }
    var delCat by remember { mutableStateOf<Cat?>(null) }
    val open = remember { mutableStateMapOf<String, Boolean>() }
    val shown = d.tasks
        .filter { (filter == "all" || (filter == "overdue" && overdue(it)) || it.cat == filter) && !(pr.hideDone && it.done) }
        .sortedWith(compareBy<Task>({ it.done }, { it.pri }))
    val total = d.tasks.size
    val left = d.tasks.count { !it.done }
    val od = d.tasks.count { overdue(it) }
    val date = LocalDate.now()
    val q = QUOTES[(date.toEpochDay() % QUOTES.size).toInt()]

    fun pickTime(onPick: (String) -> Unit) {
        val n = LocalTime.now()
        TimePickerDialog(ctx, { _, h, m -> onPick("%02d:%02d".format(h, m)) }, n.hour, n.minute, pr.h24).show()
    }

    fun add() {
        val t = text.trim()
        if (t.isEmpty()) return
        val swap = tFrom.isNotEmpty() && tTo.isNotEmpty() && tTo < tFrom
        val f = if (swap) tTo else tFrom
        val e = if (swap) tFrom else tTo
        Store.update { s -> s.copy(tasks = listOf(Task(uid(), t, catSel, pri, false, emptyList(), f, e, todayStr())) + s.tasks) }
        text = ""
        tFrom = ""
        tTo = ""
        showTime = false
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pr.pet) item { PetBar() }
        item {
            val greet = if (pr.name.isNotBlank()) "Hi ${pr.name}. " else ""
            val status = if (total == 0) "a clear day" else "$left left"
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Head(date.format(DateTimeFormatter.ofPattern("EEEE")), greet + date.format(DateTimeFormatter.ofPattern("d MMMM")) + ", " + status)
                }
                Ring(if (total == 0) 0f else (total - left).toFloat() / total, "${total - left}/$total")
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CatChip("All  $total", filter == "all", { filter = "all" }, null)
                CatChip("\u26A0 $od", filter == "overdue", { filter = "overdue" }, null, if (od > 0) Red else null)
                d.cats.forEach { c ->
                    CatChip("${c.name}  ${d.tasks.count { it.cat == c.id }}", filter == c.id, { filter = c.id }, { delCat = c })
                }
                CatChip("+", false, { showAddCat = true }, null)
            }
        }
        item {
            Panel {
                Field(text, { text = it }, "Add a task", Modifier.fillMaxWidth(), onDone = { add() })
                Spacer(Modifier.height(10.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0..2) {
                        Pill(priName(i), pri == i, priColor(i)) { pri = i }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("No category", catSel == "") { catSel = "" }
                    d.cats.forEach { c -> Pill(c.name, catSel == c.id) { catSel = c.id } }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("\u23F1", fontSize = 22.sp, modifier = Modifier.clickable { showTime = !showTime }.padding(4.dp))
                    if (showTime) {
                        Pill(if (tFrom.isEmpty()) "From" else fmtT(tFrom, pr.h24), tFrom.isNotEmpty()) { pickTime { tFrom = it } }
                        Text("to", color = p.muted, fontSize = 13.sp)
                        Pill(if (tTo.isEmpty()) "Until" else fmtT(tTo, pr.h24), tTo.isNotEmpty()) { pickTime { tTo = it } }
                    }
                    Spacer(Modifier.weight(1f))
                    Btn("Add task") { add() }
                }
            }
        }
        items(shown, key = { it.id }) { t ->
            TaskRow(t, d.cats.find { it.id == t.cat }, open[t.id] == true, pr.h24) { open[t.id] = !(open[t.id] ?: false) }
        }
        if (d.tasks.any { it.done }) {
            item {
                Text(
                    "Clear completed", color = p.muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { Store.update { s -> s.copy(tasks = s.tasks.filter { !it.done }) } }.padding(6.dp)
                )
            }
        }
        if (pr.quote) {
            item {
                Panel {
                    Text("TODAY\u2019S THOUGHT", color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("\u201C${q.first}\u201D", fontSize = 19.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic)
                    Spacer(Modifier.height(6.dp))
                    Text("\u2014 ${q.second}", color = p.muted, fontSize = 13.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic)
                }
            }
            item {
                Text(
                    "\u2726 one day at a time \u2726", color = p.muted, fontSize = 14.sp,
                    fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showAddCat) {
        AlertDialog(
            onDismissRequest = { showAddCat = false },
            containerColor = p.bg, titleContentColor = p.ink, textContentColor = p.ink,
            title = { Text("New category") },
            text = { Field(newCat, { newCat = it }, "e.g. Fitness", Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = {
                    val n = newCat.trim()
                    if (n.isNotEmpty()) {
                        val c = Cat(uid(), n)
                        Store.update { s -> s.copy(cats = s.cats + c) }
                        filter = c.id
                    }
                    newCat = ""
                    showAddCat = false
                }) { Text("Add", color = p.ink) }
            },
            dismissButton = { TextButton(onClick = { showAddCat = false }) { Text("Cancel", color = p.muted) } }
        )
    }
    val dc = delCat
    if (dc != null) {
        AlertDialog(
            onDismissRequest = { delCat = null },
            containerColor = p.bg, titleContentColor = p.ink, textContentColor = p.ink,
            title = { Text("Delete \u201C${dc.name}\u201D?") },
            text = { Text("Its tasks stay in your list without a category.") },
            confirmButton = {
                TextButton(onClick = {
                    Store.update { s ->
                        s.copy(
                            cats = s.cats.filter { it.id != dc.id },
                            tasks = s.tasks.map { if (it.cat == dc.id) it.copy(cat = "") else it }
                        )
                    }
                    if (filter == dc.id) filter = "all"
                    if (catSel == dc.id) catSel = ""
                    delCat = null
                }) { Text("Delete", color = Red) }
            },
            dismissButton = { TextButton(onClick = { delCat = null }) { Text("Cancel", color = p.muted) } }
        )
    }
}

@Composable
fun CatChip(text: String, selected: Boolean, onTap: () -> Unit, onLong: (() -> Unit)?, tint: Color? = null) {
    val p = pal
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) p.accent else p.field)
            .pointerInput(text) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLong?.invoke() })
            }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) p.onAccent else (tint ?: p.muted)
        )
    }
}

@Composable
fun TaskRow(t: Task, cat: Cat?, expanded: Boolean, h24: Boolean, onOpen: () -> Unit) {
    val p = pal
    val c = priColor(t.pri)
    val late = overdue(t)
    var sub by remember(t.id) { mutableStateOf("") }
    fun upd(f: (Task) -> Task) {
        Store.update { s -> s.copy(tasks = s.tasks.map { if (it.id == t.id) f(it) else it }) }
    }
    fun addSub() {
        val v = sub.trim()
        if (v.isEmpty()) return
        upd { x -> x.copy(subs = x.subs + Sub(uid(), v, false)) }
        sub = ""
    }
    val timeText = when {
        t.tFrom.isNotEmpty() && t.tTo.isNotEmpty() -> fmtT(t.tFrom, h24) + " to " + fmtT(t.tTo, h24)
        t.tFrom.isNotEmpty() -> "Starts " + fmtT(t.tFrom, h24)
        t.tTo.isNotEmpty() -> "By " + fmtT(t.tTo, h24)
        else -> ""
    }
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(t.done, c) { upd { it.copy(done = !it.done) } }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t.text, fontSize = 17.sp, fontWeight = FontWeight.Medium,
                    color = if (t.done) p.muted else p.ink,
                    textDecoration = if (t.done) TextDecoration.LineThrough else null
                )
                if (timeText.isNotEmpty()) {
                    Text(
                        if (late) "$timeText, overdue" else timeText,
                        color = if (late) Red else p.muted, fontSize = 13.sp,
                        fontWeight = if (late) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(priName(t.pri), color = c, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    if (cat != null) Text(cat.name, color = p.muted, fontSize = 12.sp)
                    val sc = if (t.subs.isNotEmpty()) " ${t.subs.count { it.done }}/${t.subs.size}" else ""
                    Text("Sub-targets$sc", color = p.muted, fontSize = 12.sp, modifier = Modifier.clickable { onOpen() })
                }
            }
            Text(
                "\u00D7", color = p.muted, fontSize = 22.sp,
                modifier = Modifier.clickable { Store.update { s -> s.copy(tasks = s.tasks.filter { it.id != t.id }) } }.padding(8.dp)
            )
        }
        if (expanded) {
            Column(Modifier.padding(start = 40.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                t.subs.forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Dot(s.done, p.ink, 20.dp) {
                            upd { x -> x.copy(subs = x.subs.map { if (it.id == s.id) it.copy(done = !it.done) else it }) }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            s.text, modifier = Modifier.weight(1f), fontSize = 15.sp,
                            color = if (s.done) p.muted else p.ink,
                            textDecoration = if (s.done) TextDecoration.LineThrough else null
                        )
                        Text(
                            "\u00D7", color = p.muted, fontSize = 18.sp,
                            modifier = Modifier.clickable { upd { x -> x.copy(subs = x.subs.filter { it.id != s.id }) } }.padding(6.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field(sub, { sub = it }, "Add a sub-target", Modifier.weight(1f), onDone = { addSub() })
                    Btn("Add") { addSub() }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
    }
}
