package com.luminasudoku.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlinx.coroutines.delay
import kotlin.random.Random

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var life: Float,
    val size: Float,
    val shape: Int // 0=circle, 1=square, 2=rect
)

@Composable
fun ConfettiExplosion(
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    particleCount: Int = 120
) {
    val particles = remember { mutableStateListOf<Particle>() }
    var frame by remember { mutableStateOf(0) }

    LaunchedEffect(isActive) {
        if (isActive) {
            particles.clear()
            val colors = listOf(
                Color(0xFF6366F1), Color(0xFF22D3EE), Color(0xFF34D399),
                Color(0xFFF472B6), Color(0xFFFBBF24), Color(0xFFA78BFA)
            )
            repeat(particleCount) {
                val angle = Random.nextFloat() * 360f
                val speed = Random.nextFloat() * 7f + 4f
                particles += Particle(
                    x = 0.5f + (Random.nextFloat() - 0.5f) * 0.3f,
                    y = 0.4f + (Random.nextFloat() - 0.5f) * 0.2f,
                    vx = (kotlin.math.cos(Math.toRadians(angle.toDouble())) * speed).toFloat(),
                    vy = (kotlin.math.sin(Math.toRadians(angle.toDouble())) * speed - Random.nextFloat() * 3f).toFloat(),
                    color = colors.random(),
                    life = Random.nextFloat() * 0.6f + 0.9f,
                    size = Random.nextFloat() * 9f + 5f,
                    shape = Random.nextInt(0, 3)
                )
            }

            // Animate
            while (particles.isNotEmpty()) {
                delay(16)
                frame++

                particles.forEach { p ->
                    p.x += p.vx / 180f
                    p.y += p.vy / 180f
                    p.vy += 0.18f // gravity
                    p.vx *= 0.992f
                    p.life -= 0.012f
                }
                particles.removeAll { it.life <= 0f || it.y > 1.15f }
            }
        } else {
            particles.clear()
        }
    }

    if (particles.isNotEmpty()) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            particles.forEach { p ->
                val alpha = (p.life.coerceIn(0f, 1f) * 0.95f)
                val px = p.x * w
                val py = p.y * h

                when (p.shape) {
                    0 -> drawCircle(
                        color = p.color.copy(alpha = alpha),
                        radius = p.size,
                        center = Offset(px, py)
                    )
                    1 -> drawRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(px - p.size / 2, py - p.size / 2),
                        size = androidx.compose.ui.geometry.Size(p.size, p.size)
                    )
                    else -> drawRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(px - p.size * 0.6f, py - p.size * 0.35f),
                        size = androidx.compose.ui.geometry.Size(p.size * 1.2f, p.size * 0.7f)
                    )
                }
            }
        }
    }
}
