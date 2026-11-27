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
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen() {
    val d = Store.data
    val p = pal
    var filter by remember { mutableStateOf("all") }
    var text by remember { mutableStateOf("") }
    var pri by remember { mutableStateOf(1) }
    var catSel by remember { mutableStateOf("") }
    var showAddCat by remember { mutableStateOf(false) }
    var newCat by remember { mutableStateOf("") }
    var delCat by remember { mutableStateOf<Cat?>(null) }
    val open = remember { mutableStateMapOf<String, Boolean>() }
    val shown = d.tasks.filter { filter == "all" || it.cat == filter }
        .sortedWith(compareBy<Task>({ it.done }, { it.pri }))
    val left = d.tasks.count { !it.done }
    val date = LocalDate.now()
    val q = QUOTES[(date.toEpochDay() % QUOTES.size).toInt()]

    fun add() {
        val t = text.trim()
        if (t.isEmpty()) return
        Store.update { s -> s.copy(tasks = listOf(Task(uid(), t, catSel, pri, false, emptyList())) + s.tasks) }
        text = ""
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val greet = if (d.prefs.name.isNotBlank()) "Hi ${d.prefs.name}. " else ""
            val status = if (d.tasks.isEmpty()) "a clear day" else "$left left"
            Head(date.format(DateTimeFormatter.ofPattern("EEEE")), greet + date.format(DateTimeFormatter.ofPattern("d MMMM")) + ", " + status)
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CatChip("All  ${d.tasks.size}", filter == "all", { filter = "all" }, null)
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
                Spacer(Modifier.height(12.dp))
                Btn("Add task", Modifier.align(Alignment.End)) { add() }
            }
        }
        items(shown, key = { it.id }) { t ->
            TaskRow(t, d.cats.find { it.id == t.cat }, open[t.id] == true) { open[t.id] = !(open[t.id] ?: false) }
        }
        if (d.prefs.quote) {
            item {
                Panel {
                    Text("TODAY\u2019S THOUGHT", color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("\u201C${q.first}\u201D", fontSize = 19.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic)
                    Spacer(Modifier.height(6.dp))
                    Text("\u2014 ${q.second}", color = p.muted, fontSize = 13.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic)
                }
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
fun CatChip(text: String, selected: Boolean, onTap: () -> Unit, onLong: (() -> Unit)?) {
    val p = pal
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) p.ink else p.field)
            .pointerInput(text) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLong?.invoke() })
            }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, color = if (selected) p.bg else p.muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TaskRow(t: Task, cat: Cat?, expanded: Boolean, onOpen: () -> Unit) {
    val p = pal
    val c = priColor(t.pri)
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
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(t.done, c) { upd { it.copy(done = !it.done) } }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t.text, fontSize = 17.sp, fontWeight = FontWeight.Medium,
                    color = if (t.done) p.muted else p.ink,
                    textDecoration = if (t.done) TextDecoration.LineThrough else null
                )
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
