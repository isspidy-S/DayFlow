package com.dayflow.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.random.Random

val PET_LINES = listOf(
    "You\u2019ve got this!", "One task at a time.", "Proud of you!", "Time for a stretch?",
    "Drink some water!", "Small steps count.", "Let\u2019s finish one more!"
)

@Composable
fun PetSprite(pet: Pet, dp: Dp) {
    Canvas(Modifier.size(dp)) {
        val px = this.size.width / 16f
        pet.rows.forEachIndexed { y, l ->
            val full = l + l.reversed()
            full.forEachIndexed { x, c ->
                val col = pet.pal[c]
                if (col != null) {
                    drawRect(Color(col), topLeft = Offset(x * px, y * px), size = Size(px + 0.6f, px + 0.6f))
                }
            }
        }
    }
}

@Composable
fun PetBar() {
    val p = pal
    val pet = PETS[(LocalDate.now().toEpochDay() % PETS.size).toInt()]
    BoxWithConstraints(Modifier.fillMaxWidth().height(90.dp)) {
        val maxX = maxOf(0f, (maxWidth - 60.dp).value)
        val x = remember { Animatable(0f) }
        val hop = remember { Animatable(0f) }
        var bubble by remember { mutableStateOf("") }

        LaunchedEffect(Unit) {
            x.snapTo(Random.nextFloat() * maxX)
            bubble = "Hi! I\u2019m today\u2019s buddy."
            delay(1500)
            while (true) {
                val t = Random.nextFloat() * maxX
                val dur = maxOf(800, (abs(t - x.value) * 25f).toInt())
                val walk = launch { x.animateTo(t, tween(dur, easing = LinearEasing)) }
                val hopper = launch {
                    while (true) {
                        hop.animateTo(-8f, tween(250))
                        hop.animateTo(0f, tween(250))
                    }
                }
                walk.join()
                hopper.cancelAndJoin()
                hop.snapTo(0f)
                delay(1200L + Random.nextLong(2600L))
            }
        }
        LaunchedEffect(bubble) {
            if (bubble.isNotEmpty()) {
                delay(2400)
                bubble = ""
            }
        }

        Box(Modifier.align(Alignment.BottomStart).padding(bottom = 6.dp).fillMaxWidth().height(2.dp).background(p.line))
        Column(
            Modifier
                .offset(x = x.value.dp)
                .align(Alignment.BottomStart)
                .padding(bottom = 8.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        bubble = if (Random.nextBoolean()) pet.sound else PET_LINES[Random.nextInt(PET_LINES.size)]
                    })
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (bubble.isNotEmpty()) {
                Surface(shape = RoundedCornerShape(12.dp), color = p.field) {
                    Text(bubble, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
            Box(Modifier.offset(y = hop.value.dp)) { PetSprite(pet, 48.dp) }
        }
    }
}
