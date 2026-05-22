package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun AudioVisualizer(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    waveCount: Int = 8,
    color: Color = MaterialTheme.colorScheme.primary,
    maxHeight: Float = 60f,
    minHeight: Float = 8f
) {
    Row(
        modifier = modifier.height(maxHeight.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "audio_wave")

        for (i in 0 until waveCount) {
            val duration = 350 + (i * 75)
            val animatedFraction = infiniteTransition.animateFloat(
                initialValue = 0.1f,
                targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = duration, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_height_$i"
            )

            val heightFraction = if (isActive) animatedFraction.value else 0.15f
            val barHeight = (heightFraction * maxHeight).coerceIn(minHeight, maxHeight)

            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(barHeight.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}
