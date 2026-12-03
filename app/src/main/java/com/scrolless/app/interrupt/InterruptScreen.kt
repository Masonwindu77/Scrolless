/*
 * Copyright (C) 2026 Scrolless
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.scrolless.app.interrupt

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrolless.app.R
import kotlinx.coroutines.launch

private const val FULL_TURNS = 4
private const val SPIN_MILLIS = 2_500

@Composable
internal fun InterruptScreen(reason: String, wheel: InterrupterWheel, onLeave: () -> Unit) {
    var landed by remember { mutableStateOf(wheel.landed) }
    var spinning by remember { mutableStateOf(false) }
    val rotation = remember { Animatable(wheel.landed?.let(wheel::restingAngle) ?: 0f) }
    val scope = rememberCoroutineScope()

    fun spinTo(next: WheelItem) {
        spinning = true
        scope.launch {
            val turn = (wheel.restingAngle(next) - rotation.value).mod(360f)
            rotation.animateTo(rotation.value + FULL_TURNS * 360f + turn, tween(SPIN_MILLIS, easing = FastOutSlowInEasing))
            landed = next
            spinning = false
        }
    }

    val buttonModifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
    val result = landed.takeUnless { spinning }
    val affirmations = stringArrayResource(R.array.interrupt_affirmations)
    val affirmation = remember(landed) { affirmations.random() }

    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text(reason, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Wheel(
                items = wheel.items,
                sweeps = wheel.sweeps,
                angle = rotation.value,
                modifier = Modifier
                    .size(280.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !spinning && wheel.landed == null) { spinTo(wheel.spin()) },
            )
            Box(Modifier.heightIn(min = 80.dp), contentAlignment = Alignment.Center) {
                if (landed == null) {
                    Text(
                        stringResource(R.string.interrupt_explanation),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                } else if (result != null) {
                    Text(
                        "${result.emoji} ${result.text()}",
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (!spinning) {
                if (result == null) {
                    Button(onClick = { spinTo(wheel.spin()) }, modifier = buttonModifier) {
                        Text(stringResource(R.string.interrupt_spin))
                    }
                } else {
                    Button(onClick = onLeave, modifier = buttonModifier) {
                        Text(affirmation)
                    }
                    if (wheel.canSwapToilet) {
                        OutlinedButton(onClick = { wheel.notShitting()?.let(::spinTo) }, modifier = buttonModifier) {
                            Text(stringResource(R.string.interrupt_not_shitting))
                        }
                    }
                    if (wheel.canSpin) {
                        OutlinedButton(onClick = { spinTo(wheel.spin()) }, modifier = buttonModifier) {
                            Text(stringResource(R.string.interrupt_spin_again, wheel.respinsLeft))
                        }
                    }
                }
            }
            TextButton(onClick = onLeave, modifier = buttonModifier) {
                Text(stringResource(R.string.interrupt_leave))
            }
        }
    }
}

/** The rotation that puts [item]'s slice under the pointer at the top. */
private fun InterrupterWheel.restingAngle(item: WheelItem): Float = -centerOf(item)

@Composable
private fun WheelItem.text(): String = when (this) {
    is WheelItem.BuiltIn -> stringResource(interrupter.textId)
    is WheelItem.Custom -> label
}

@Composable
private fun Wheel(items: List<WheelItem>, sweeps: List<Float>, angle: Float, modifier: Modifier = Modifier) {
    val slices = listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.secondaryContainer)
    val oddOneOut = MaterialTheme.colorScheme.tertiaryContainer
    val edge = MaterialTheme.colorScheme.outline
    val pointer = MaterialTheme.colorScheme.primary
    val emojiPaint = remember { Paint().apply { textAlign = Paint.Align.CENTER } }

    Box(modifier) {
        Canvas(
            Modifier
                .fillMaxSize()
                .rotate(angle),
        ) {
            emojiPaint.textSize = 28.sp.toPx()
            items.forEachIndexed { index, item ->
                val sweep = sweeps[index]
                val start = -90f + sweeps.take(index).sum()
                val clashes = index == items.lastIndex && index % slices.size == 0
                drawArc(if (clashes) oddOneOut else slices[index % slices.size], start, sweep, useCenter = true)
                drawArc(edge, start, sweep, useCenter = true, style = Stroke(1.dp.toPx()))
                rotate(start + 90f + sweep / 2) {
                    drawContext.canvas.nativeCanvas.drawText(item.emoji, center.x, size.height * 0.2f, emojiPaint)
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val half = 12.dp.toPx()
            val tip = Path().apply {
                moveTo(center.x - half, 0f)
                lineTo(center.x + half, 0f)
                lineTo(center.x, half * 2)
                close()
            }
            drawPath(tip, pointer)
        }
    }
}
