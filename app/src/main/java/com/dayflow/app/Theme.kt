package com.dayflow.app

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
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

data class Pal(
    val bg: Color, val ink: Color, val muted: Color, val line: Color, val field: Color, val half: Color,
    val accent: Color, val onAccent: Color
)

val ACCENTS: List<Color?> = listOf(null, Color(0xFF2F7BFF), Color(0xFF0E9AA7), Color(0xFF1E9E68), Color(0xFFE8801C), Color(0xFFE5487F))

val LightPal = Pal(Color.White, Color(0xFF0A0A0A), Color(0xFF8A8A8A), Color(0xFFE6E6E6), Color(0xFFF4F4F4), Color(0xFFCFCFCF), Color(0xFF0A0A0A), Color.White)
val DarkPal = Pal(Color.Black, Color(0xFFF5F5F5), Color(0xFF8C8C8C), Color(0xFF262626), Color(0xFF161616), Color(0xFF4A4A4A), Color(0xFFF5F5F5), Color(0xFF0A0A0A))
val LocalPal = staticCompositionLocalOf { LightPal }
val pal: Pal
    @Composable get() = LocalPal.current

@Composable
fun DayflowTheme(dark: Boolean, accentIdx: Int, fontIdx: Int, sizeIdx: Int, content: @Composable () -> Unit) {
    val base = if (dark) DarkPal else LightPal
    val ac = ACCENTS.getOrNull(accentIdx)
    val p = if (ac != null) base.copy(accent = ac, onAccent = Color.White) else base
    val dens = LocalDensity.current
    val k = when (sizeIdx) {
        0 -> 0.9f
        2 -> 1.15f
        else -> 1f
    }
    val ff = when (fontIdx) {
        1 -> FontFamily.Serif
        2 -> FontFamily.Monospace
        3 -> FontFamily.Cursive
        else -> FontFamily.Default
    }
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
    CompositionLocalProvider(LocalPal provides p, LocalDensity provides Density(dens.density, dens.fontScale * k)) {
        MaterialTheme(colorScheme = scheme) {
            ProvideTextStyle(TextStyle(fontFamily = ff)) { content() }
        }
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
    val c = color ?: p.accent
    val bgc = if (selected) c else p.field
    val fg = if (selected) (if (color == null) p.onAccent else Color.White) else (color ?: p.muted)
    Box(
        Modifier
            .pressClick(onClick)
            .clip(RoundedCornerShape(50))
            .background(bgc)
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
            .pressClick(onClick)
            .clip(RoundedCornerShape(50))
            .background(if (filled) p.accent else p.field)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (filled) p.onAccent else p.ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun Dot(done: Boolean, color: Color, size: Dp = 26.dp, onClick: () -> Unit) {
    val fill by animateColorAsState(if (done) color else Color.Transparent, tween(180), label = "dot")
    Box(
        Modifier
            .pressClick(onClick)
            .size(size)
            .clip(CircleShape)
            .border(2.dp, color, CircleShape)
            .background(fill),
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

@Composable
fun Modifier.pressClick(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.93f else 1f, tween(120), label = "press")
    return this.scale(s).clickable(interactionSource = src, indication = null, onClick = onClick)
}
