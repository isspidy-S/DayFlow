package com.dayflow.app

import android.app.Activity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.*
import androidx.core.view.WindowCompat

val Red = Color(0xFFD93B3B)
val Blue = Color(0xFF2F6FE0)
val Green = Color(0xFF2E9A5B)

fun priColor(p: Int): Color = when (p) {
    0 -> Red
    1 -> Blue
    else -> Green
}

fun priName(p: Int): String = when (p) {
    0 -> "Must do"
    1 -> "Less important"
    else -> "Not so important"
}

class Pal(val bg: Color, val ink: Color, val muted: Color, val line: Color, val field: Color, val half: Color)

val LightPal = Pal(Color.White, Color(0xFF0A0A0A), Color(0xFF8A8A8A), Color(0xFFE6E6E6), Color(0xFFF4F4F4), Color(0xFFCFCFCF))
val DarkPal = Pal(Color.Black, Color(0xFFF5F5F5), Color(0xFF8C8C8C), Color(0xFF262626), Color(0xFF161616), Color(0xFF4A4A4A))
val LocalPal = staticCompositionLocalOf { LightPal }
val pal: Pal
    @Composable get() = LocalPal.current

@Composable
fun DayflowTheme(dark: Boolean, content: @Composable () -> Unit) {
    val p = if (dark) DarkPal else LightPal
    val scheme = if (dark) {
        darkColorScheme(primary = p.ink, onPrimary = p.bg, background = p.bg, onBackground = p.ink, surface = p.bg, onSurface = p.ink)
    } else {
        lightColorScheme(primary = p.ink, onPrimary = p.bg, background = p.bg, onBackground = p.ink, surface = p.bg, onSurface = p.ink)
    }
    val view = LocalView.current
    SideEffect {
        val w = (view.context as? Activity)?.window
        if (w != null) {
            w.statusBarColor = p.bg.toArgb()
            WindowCompat.getInsetsController(w, view).isAppearanceLightStatusBars = !dark
        }
    }
    CompositionLocalProvider(LocalPal provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = pal.bg,
        border = BorderStroke(1.dp, pal.line)
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun Pill(text: String, selected: Boolean, color: Color? = null, onClick: () -> Unit) {
    val p = pal
    val c = color ?: p.ink
    val bgc = if (selected) c else p.field
    val fg = if (selected) (if (color == null) p.bg else Color.White) else (color ?: p.muted)
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bgc)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Btn(text: String, modifier: Modifier = Modifier, filled: Boolean = true, onClick: () -> Unit) {
    val p = pal
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) p.ink else p.field)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (filled) p.bg else p.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun Dot(done: Boolean, color: Color, size: Dp = 26.dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, color, CircleShape)
            .background(if (done) color else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (done) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(size - 10.dp))
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = pal.ink,
    unfocusedBorderColor = pal.line,
    focusedTextColor = pal.ink,
    unfocusedTextColor = pal.ink,
    cursorColor = pal.ink
)

@Composable
fun Field(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, onDone: (() -> Unit)? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text(hint, color = pal.muted, fontSize = 14.sp) },
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors(),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        modifier = modifier
    )
}

@Composable
fun Head(title: String, sub: String) {
    Column(Modifier.padding(bottom = 16.dp)) {
        Text(title, fontSize = 40.sp, fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold)
        Text(sub, color = pal.muted, fontSize = 14.sp)
    }
}
