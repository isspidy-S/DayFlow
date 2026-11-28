package com.dayflow.app

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*

@Composable
fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title.uppercase(), color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp, modifier = Modifier.padding(start = 6.dp, top = 14.dp)
    )
    Panel(content = content)
}

@Composable
fun SRow(label: String, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
fun SBlock(label: String, content: @Composable RowScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

@Composable
fun Swatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    val p = pal
    Box(
        Modifier
            .size(36.dp)
            .then(if (selected) Modifier.border(2.dp, p.ink, CircleShape) else Modifier)
            .padding(5.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick)
    )
}

@Composable
fun SettingsScreen() {
    val d = Store.data
    val pr = d.prefs
    val p = pal
    val ctx = LocalContext.current
    val clip = LocalClipboardManager.current
    var msg by remember { mutableStateOf("") }
    var dmsg by remember { mutableStateOf("") }
    var paste by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }

    fun upd(f: (Prefs) -> Prefs) {
        Store.update { s -> s.copy(prefs = f(s.prefs)) }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        msg = if (ok) "Notifications are allowed." else "Notifications are blocked. Allow them in your phone's app settings."
    }

    fun setReminders(on: Boolean) {
        val np = pr.copy(remOn = on)
        upd { np }
        if (on && Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        Reminders.apply(ctx, np)
    }

    fun setEvery(n: Int) {
        val np = pr.copy(remEvery = n)
        upd { np }
        Reminders.apply(ctx, np)
    }

    fun pickTime() {
        TimePickerDialog(
            ctx,
            { _, h, m ->
                val np = pr.copy(remH = h, remM = m)
                upd { np }
                Reminders.apply(ctx, np)
            },
            pr.remH, pr.remM, pr.h24
        ).show()
    }

    val sw = SwitchDefaults.colors(
        checkedThumbColor = p.onAccent, checkedTrackColor = p.accent,
        uncheckedThumbColor = p.bg, uncheckedTrackColor = p.half, uncheckedBorderColor = p.half
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Head("Settings", "Make the app yours")

        Group("Appearance") {
            SBlock("Theme") {
                Pill("System", pr.theme == 0) { upd { it.copy(theme = 0) } }
                Pill("Light", pr.theme == 1) { upd { it.copy(theme = 1) } }
                Pill("Dark", pr.theme == 2) { upd { it.copy(theme = 2) } }
            }
            SBlock("Accent color") {
                ACCENTS.forEachIndexed { i, c ->
                    Swatch(c ?: p.ink, pr.accent == i) { upd { it.copy(accent = i) } }
                }
            }
            SBlock("Font") {
                Pill("Default", pr.font == 0) { upd { it.copy(font = 0) } }
                Pill("Serif", pr.font == 1) { upd { it.copy(font = 1) } }
                Pill("Mono", pr.font == 2) { upd { it.copy(font = 2) } }
                Pill("Casual", pr.font == 3) { upd { it.copy(font = 3) } }
            }
            SBlock("Text size") {
                Pill("Small", pr.size == 0) { upd { it.copy(size = 0) } }
                Pill("Medium", pr.size == 1) { upd { it.copy(size = 1) } }
                Pill("Large", pr.size == 2) { upd { it.copy(size = 2) } }
            }
        }

        Group("General") {
            Field(pr.name, { v -> upd { it.copy(name = v) } }, "Your name (optional)", Modifier.fillMaxWidth())
            SRow("Time format") {
                Pill("12-hour", !pr.h24) { upd { it.copy(h24 = false) } }
                Pill("24-hour", pr.h24) { upd { it.copy(h24 = true) } }
            }
            SRow("Week starts on") {
                Pill("Sun", !pr.mon) { upd { it.copy(mon = false) } }
                Pill("Mon", pr.mon) { upd { it.copy(mon = true) } }
            }
            SRow("Daily quote") {
                Switch(checked = pr.quote, onCheckedChange = { v -> upd { it.copy(quote = v) } }, colors = sw)
            }
            SRow("Daily pet") {
                Switch(checked = pr.pet, onCheckedChange = { v -> upd { it.copy(pet = v) } }, colors = sw)
            }
            SRow("Hide completed tasks") {
                Switch(checked = pr.hideDone, onCheckedChange = { v -> upd { it.copy(hideDone = v) } }, colors = sw)
            }
        }

        Group("Home screen widgets") {
            Text(
                "Long-press your home screen, tap Widgets, and add \u201CDayflow\u201D. There is a To-do widget and a Day counter widget. Drag their corners to resize them.",
                color = p.muted, fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            SBlock("Widget shape") {
                Pill("Rounded", pr.widgetShape == 0) { upd { it.copy(widgetShape = 0) } }
                Pill("Square", pr.widgetShape == 1) { upd { it.copy(widgetShape = 1) } }
                Pill("Oval", pr.widgetShape == 2) { upd { it.copy(widgetShape = 2) } }
            }
        }

        Group("Reminders") {
            SRow("Daily task reminder") {
                Switch(checked = pr.remOn, onCheckedChange = { v -> setReminders(v) }, colors = sw)
            }
            SRow("Remind me at") {
                Btn("%02d:%02d".format(pr.remH, pr.remM), filled = false) { pickTime() }
            }
            SBlock("Also remind every") {
                Pill("Off", pr.remEvery == 0) { setEvery(0) }
                Pill("1 hr", pr.remEvery == 1) { setEvery(1) }
                Pill("2 hrs", pr.remEvery == 2) { setEvery(2) }
                Pill("4 hrs", pr.remEvery == 4) { setEvery(4) }
            }
            SRow("Test notification") {
                Btn("Send test", filled = false) {
                    if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    Reminders.show(ctx, Reminders.message() ?: "No tasks left. Nice work!")
                }
            }
            if (msg.isNotEmpty()) Text(msg, color = p.muted, fontSize = 13.sp)
        }

        Group("Timer alerts") {
            SRow("Sound") { Switch(checked = pr.sound, onCheckedChange = { v -> upd { it.copy(sound = v) } }, colors = sw) }
            SRow("Vibration") { Switch(checked = pr.vib, onCheckedChange = { v -> upd { it.copy(vib = v) } }, colors = sw) }
        }

        Group("Your data") {
            Text("Everything is stored on this phone only.", color = p.muted, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Btn("Copy my data", filled = false) {
                clip.setText(AnnotatedString(Store.json()))
                dmsg = "Copied. Paste it somewhere safe."
            }
            Spacer(Modifier.height(10.dp))
            Field(paste, { paste = it }, "Paste a backup here to restore", Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Btn("Restore", filled = false) {
                if (Store.restore(paste.trim())) {
                    Reminders.apply(ctx, Store.data.prefs)
                    paste = ""
                    dmsg = "Restored."
                } else {
                    dmsg = "That doesn\u2019t look like a backup."
                }
            }
            if (dmsg.isNotEmpty()) Text(dmsg, color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            Spacer(Modifier.height(10.dp))
            Btn("Reset everything", filled = false) { confirm = true }
        }

        Text("Dayflow 2.0 (native)", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp, start = 6.dp))
        Spacer(Modifier.height(12.dp))
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = p.bg, titleContentColor = p.ink, textContentColor = p.ink,
            title = { Text("Reset everything?") },
            text = { Text("This deletes all tasks, habits, plans and counters on this phone.") },
            confirmButton = {
                TextButton(onClick = {
                    Reminders.cancel(ctx)
                    Store.reset()
                    confirm = false
                }) { Text("Reset", color = Red) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel", color = p.muted) } }
        )
    }
}
