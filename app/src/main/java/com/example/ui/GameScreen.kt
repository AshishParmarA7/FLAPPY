package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val score by viewModel.score.collectAsStateWithLifecycle()
    val level by viewModel.level.collectAsStateWithLifecycle()
    val highScore by viewModel.highScore.collectAsStateWithLifecycle()
    val pipes by viewModel.pipes.collectAsStateWithLifecycle()
    val birdY by viewModel.birdY.collectAsStateWithLifecycle()
    val particles by viewModel.particles.collectAsStateWithLifecycle()
    val drones by viewModel.drones.collectAsStateWithLifecycle()
    val rain by viewModel.rain.collectAsStateWithLifecycle()
    val sparkles by viewModel.sparkles.collectAsStateWithLifecycle()

    // Screen frame ticker running at ~60fps
    LaunchedEffect(gameState) {
        while (true) {
            viewModel.onGameTick()
            delay(16) // roughly 60fps
        }
    }

    // Animation values for UI pulsing effects
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val neonPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "neon_pulse"
    )

    val fingerPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "finger_pulse"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF060112))
            .clickable(
                onClick = { viewModel.flap() },
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            )
            .testTag("game_main_container")
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        // Core Game Canvas rendering background city, conduits (pipes), cyber-bird, particles, and rain
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_canvas")
        ) {
            val scaleX = widthPx / 1000f
            val scaleY = heightPx / 1600f

            fun Float.toActualX() = this * scaleX
            fun Float.toActualY() = this * scaleY
            fun Float.toActualSize() = this * scaleX // relative sizing

            // 1. Draw Space & Glowing Dusk Sky
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF03010D),
                        Color(0xFF0D0321),
                        Color(0xFF1B053A)
                    )
                )
            )

            // Drawing background grid lines (cyberpunk scan grid)
            val gridStep = 80f.toActualY()
            val gridStart = 900f.toActualY()
            val gridPerspectiveMax = size.height
            for (y in 0..10) {
                val lineY = gridStart + y * (size.height - gridStart) / 10f
                drawLine(
                    color = Color(0x15FF007F),
                    start = Offset(0f, lineY),
                    end = Offset(size.width, lineY),
                    strokeWidth = 2f
                )
            }
            val gridLines = 14
            for (i in 0..gridLines) {
                val x1 = (i * (size.width / gridLines))
                val x2 = size.width / 2f + (x1 - size.width / 2f) * 1.5f
                drawLine(
                    color = Color(0x15FF007F),
                    start = Offset(x1, gridStart),
                    end = Offset(x2, gridPerspectiveMax),
                    strokeWidth = 2f
                )
            }

            // 2. Draw Holographic background building skyscrapers
            val skyscraperWidth = 140f.toActualSize()
            val skyscraperSpacings = listOf(30f, 220f, 410f, 600f, 790f, 950f)
            val skyscraperHeights = listOf(750f, 900f, 650f, 1050f, 820f, 950f)
            val skyscraperColors = listOf(
                Color(0xFF0E0424), Color(0xFF080119), Color(0xFF14082D),
                Color(0xFF0A021F), Color(0xFF180A3A), Color(0xFF0C001C)
            )

            for (i in skyscraperHeights.indices) {
                val startX = skyscraperSpacings[i].toActualX()
                val heightV = skyscraperHeights[i]
                val bottomV = 1600f
                val topY = (1600f - heightV).toActualY()
                val rectHeight = heightV.toActualY()

                // Draw solid silhouette
                drawRect(
                    color = skyscraperColors[i],
                    topLeft = Offset(startX, topY),
                    size = Size(skyscraperWidth, rectHeight)
                )

                // Add grid windows
                val windowCols = 4
                val windowRows = 12
                val winWidth = (skyscraperWidth / (windowCols * 2))
                val winHeight = 12f.toActualY()

                for (col in 0 until windowCols) {
                    for (row in 0 until windowRows) {
                        val winX = startX + (col * 2.1f + 0.5f) * winWidth
                        val winY = topY + (row * 3f + 1f) * winHeight

                        // Randomize window luminosity for realism
                        if ((col + row + (i * 3)) % 7 != 0) {
                            val windowColor = when ((col * row + i) % 4) {
                                0 -> Color(0x7500FFFF) // cyan
                                1 -> Color(0x75FF007F) // pink
                                2 -> Color(0x60FFFF00) // yellow
                                else -> Color(0x35FFFFFF) // dim white
                            }
                            drawRect(
                                color = windowColor,
                                topLeft = Offset(winX, winY),
                                size = Size(winWidth, winHeight)
                            )
                        }
                    }
                }

                // Advertisement Hologram signs on buildings
                if (i % 2 == 0) {
                    val label = when (i) {
                        0 -> "NEO"
                        2 -> "CORP"
                        4 -> "SYS"
                        else -> "AI"
                    }
                    val labelColor = if (i == 2) Color(0xFF00FFFF) else Color(0xFFFF007F)

                    // Draw glowing billboard border
                    val billY = topY + 80f.toActualY()
                    val billW = skyscraperWidth * 0.7f
                    val billH = 65f.toActualY()
                    val billX = startX + (skyscraperWidth - billW) / 2f

                    drawRoundRect(
                        color = labelColor.copy(alpha = 0.08f * neonPulse),
                        topLeft = Offset(billX, billY),
                        size = Size(billW, billH),
                        cornerRadius = CornerRadius(8f.toActualSize(), 8f.toActualSize())
                    )
                    drawRoundRect(
                        color = labelColor.copy(alpha = 0.35f),
                        topLeft = Offset(billX, billY),
                        size = Size(billW, billH),
                        cornerRadius = CornerRadius(8f.toActualSize(), 8f.toActualSize()),
                        style = Stroke(width = 2f)
                    )

                    // Overlay glowing details
                    drawLine(
                        color = labelColor,
                        start = Offset(billX + 10f, billY + billH / 2f),
                        end = Offset(billX + billW - 10f, billY + billH / 2f),
                        strokeWidth = 3f * neonPulse
                    )
                }
            }

            // 3. Draw Background Flying Vehicles (Spinners/Drones)
            for (drone in drones) {
                val dx = drone.x.toActualX()
                val dy = drone.y.toActualY()
                val dSize = drone.size.toActualSize()

                val droneColor = when (drone.colorType) {
                    0 -> Color(0xFF00FFFF) // Cyan drone
                    1 -> Color(0xFFFF007F) // Pink drone
                    else -> Color(0xFFFFCC00) // Amber drone
                }

                // Outer trail streak
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, droneColor.copy(alpha = 0.6f))
                    ),
                    start = Offset(dx + dSize * 3f, dy),
                    end = Offset(dx, dy),
                    strokeWidth = 4f
                )

                // Drone visual diamond shape
                val path = Path().apply {
                    moveTo(dx, dy - dSize / 2f)
                    lineTo(dx + dSize, dy)
                    lineTo(dx, dy + dSize / 2f)
                    lineTo(dx - dSize, dy)
                    close()
                }
                drawPath(path = path, color = droneColor)

                // Core headlight glow
                drawCircle(
                    color = Color.White,
                    center = Offset(dx - dSize / 4f, dy),
                    radius = dSize / 4f
                )
            }

            // 4. Draw Conduits (Pipes) - Cyber-industrial glowing energy tubes
            for (pipe in pipes) {
                val px = pipe.x.toActualX()
                val topY = pipe.topHeight.toActualY()
                val bottomY = pipe.bottomHeight.toActualY()
                val pipeWidth = 150f.toActualSize()

                // TOP PIPELINE
                // Main metal container sleeve gradient
                val metallicSleeve = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF0F1520),
                        Color(0xFF2C394B),
                        Color(0xFF141F30),
                        Color(0xFF070B12)
                    )
                )

                // Draw top pipe body
                drawRect(
                    brush = metallicSleeve,
                    topLeft = Offset(px, 0f),
                    size = Size(pipeWidth, topY)
                )

                // Outer industrial segment joint collar
                val collarH = 50f.toActualY()
                val collarTopY = topY - collarH
                drawRoundRect(
                    brush = metallicSleeve,
                    topLeft = Offset(px - 10f.toActualSize(), collarTopY),
                    size = Size(pipeWidth + 20f.toActualSize(), collarH),
                    cornerRadius = CornerRadius(6f.toActualSize(), 6f.toActualSize())
                )

                // BOTTOM PIPELINE
                val bPipeHeight = size.height - bottomY
                drawRect(
                    brush = metallicSleeve,
                    topLeft = Offset(px, bottomY),
                    size = Size(pipeWidth, bPipeHeight)
                )

                // Bottom collar
                drawRoundRect(
                    brush = metallicSleeve,
                    topLeft = Offset(px - 10f.toActualSize(), bottomY),
                    size = Size(pipeWidth + 20f.toActualSize(), collarH),
                    cornerRadius = CornerRadius(6f.toActualSize(), 6f.toActualSize())
                )

                // ELECTRIC NEON PLASMA CHANNEL (The centerpiece glowing green conduit filaments)
                val coreWidth = 20f.toActualSize()
                val coreOffset = (pipeWidth - coreWidth) / 2f
                val coreX = px + coreOffset

                val neonGreenInner = Color(0xFF39FF14) // Electric green
                val neonGreenOuter = Color(0x3500FF66)

                // Draw central glass tube
                drawRect(
                    color = Color(0x4000FFCC),
                    topLeft = Offset(coreX - 5f.toActualSize(), 0f),
                    size = Size(coreWidth + 10f.toActualSize(), topY - collarH)
                )
                drawRect(
                    color = Color(0x4000FFCC),
                    topLeft = Offset(coreX - 5f.toActualSize(), bottomY + collarH),
                    size = Size(coreWidth + 10f.toActualSize(), bPipeHeight - collarH)
                )

                // Draw neon laser filament: multiple passes for intense bloom glow
                // 1. Wide diffuse glow
                drawRect(
                    color = neonGreenOuter.copy(alpha = 0.3f + 0.1f * neonPulse),
                    topLeft = Offset(coreX - 8f.toActualSize(), 0f),
                    size = Size(coreWidth + 16f.toActualSize(), topY)
                )
                drawRect(
                    color = neonGreenOuter.copy(alpha = 0.3f + 0.1f * neonPulse),
                    topLeft = Offset(coreX - 8f.toActualSize(), bottomY),
                    size = Size(coreWidth + 16f.toActualSize(), bPipeHeight)
                )

                // 2. High brightness core
                drawRect(
                    color = neonGreenInner,
                    topLeft = Offset(coreX, 0f),
                    size = Size(coreWidth, topY)
                )
                drawRect(
                    color = neonGreenInner,
                    topLeft = Offset(coreX, bottomY),
                    size = Size(coreWidth, bPipeHeight)
                )

                // 3. Ultra incandescent white center line to give authentic electric intensity
                val whiteFilamentW = 4f.toActualSize()
                drawRect(
                    color = Color.White,
                    topLeft = Offset(coreX + (coreWidth - whiteFilamentW) / 2f, 0f),
                    size = Size(whiteFilamentW, topY)
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(coreX + (coreWidth - whiteFilamentW) / 2f, bottomY),
                    size = Size(whiteFilamentW, bPipeHeight)
                )

                // Horizontal energy status rings crossing the conduits
                for (step in 0..3) {
                    val ringY1 = (topY / 4f) * step + 20f.toActualY()
                    if (ringY1 < topY) {
                        drawRect(
                            color = Color(0xFF00FFCC),
                            topLeft = Offset(px - 2f.toActualSize(), ringY1),
                            size = Size(pipeWidth + 4f.toActualSize(), 8f.toActualY())
                        )
                    }

                    val ringY2 = bottomY + collarH + (bPipeHeight / 4f) * step
                    if (ringY2 < size.height) {
                        drawRect(
                            color = Color(0xFF00FFCC),
                            topLeft = Offset(px - 2f.toActualSize(), ringY2),
                            size = Size(pipeWidth + 4f.toActualSize(), 8f.toActualY())
                        )
                    }
                }
            }

            // 5. Draw jet thrust trail emissions
            for (particle in particles) {
                val px = particle.x.toActualX()
                val py = particle.y.toActualY()
                val pSize = particle.size.toActualSize() * particle.alpha

                val pColor = when (particle.colorType) {
                    0 -> Color(0xFFFF007F) // neon pink
                    1 -> Color(0xFF00FFFF) // cyan
                    else -> Color(0xFFFFEA00) // glow yellow
                }

                drawCircle(
                    color = pColor.copy(alpha = particle.alpha),
                    center = Offset(px, py),
                    radius = pSize
                )

                // Draw a minute white center core to represent extreme thermal exhaust
                drawCircle(
                    color = Color.White.copy(alpha = particle.alpha),
                    center = Offset(px, py),
                    radius = pSize * 0.4f
                )
            }

            // 6. Draw scoring spark animations
            for (p in sparkles) {
                val px = p.x.toActualX()
                val py = p.y.toActualY()
                val pSize = p.size.toActualSize() * p.alpha

                drawCircle(
                    color = Color(0xFF00FFFF).copy(alpha = p.alpha),
                    center = Offset(px, py),
                    radius = pSize
                )
            }

            // 7. Draw The Cyber-Bird (Biomechanical metallic armor with neon-pink wings)
            val bx = viewModel.birdX.toActualX()
            val by = birdY.toActualY()
            val br = viewModel.birdRadius.toActualSize()

            // Wings flapping offset factor using bird velocity (dynamic sweep angle)
            // When falling fast (velocity positive) down, wings angle high. When jumping up, sweeps low.
            val wingAngle = 20f + (viewModel.birdVelocity * 4.5f) // dynamic sweeping effect
            val wingSine = sin(Math.toRadians(wingAngle.toDouble())).toFloat()
            val wingCosine = cos(Math.toRadians(wingAngle.toDouble())).toFloat()

            // Draw Neon-Pink Propulsion Jet Engine (Placed on the tail/back of cyber-bird)
            val nozzleW = 30f.toActualSize()
            val nozzleH = 20f.toActualSize()
            val nozzleX = bx - br * 1.05f
            val nozzleY = by - nozzleH / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF263238), Color(0xFF455A64))
                ),
                topLeft = Offset(nozzleX, nozzleY),
                size = Size(nozzleW, nozzleH),
                cornerRadius = CornerRadius(3f.toActualSize(), 3f.toActualSize())
            )

            // Dynamic flame flare
            val flameH = nozzleH * (1.1f + 0.3f * sin(System.currentTimeMillis() / 40.0).toFloat())
            val flamePath = Path().apply {
                moveTo(nozzleX, by)
                lineTo(nozzleX - 55f.toActualSize(), by - flameH / 4f)
                lineTo(nozzleX - 85f.toActualSize(), by)
                lineTo(nozzleX - 55f.toActualSize(), by + flameH / 4f)
                close()
            }
            drawPath(
                path = flamePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, Color(0xFFFF007F), Color.Transparent)
                )
            )

            // DRAW WINGS: Layered vibrant neon-pink wings extending back/sides
            val wingLength = br * 1.7f
            val wingCount = 4

            for (w in 0 until wingCount) {
                // Staggered layers backward
                val offsetFact = w * 12f.toActualSize()
                val wingPath = Path().apply {
                    moveTo(bx - offsetFact - 10f.toActualSize(), by)
                    // Control point 1 above
                    val controlX1 = bx - offsetFact - wingLength * 0.8f
                    val controlY1 = by - wingLength * 1.5f * wingSine
                    // Tip
                    val endX = bx - offsetFact - wingLength * 1.3f
                    val endY = by - wingLength * 1.8f * wingSine

                    lineTo(controlX1, controlY1)
                    lineTo(endX, endY)
                    // bottom controller joining back
                    lineTo(bx - offsetFact - 25f.toActualSize(), by + 10f.toActualSize())
                    close()
                }

                // Cyber Wing Outline Glow (Layered stroke for intensity)
                drawPath(
                    path = wingPath,
                    color = Color(0x30FF007F),
                    style = Stroke(width = 18f.toActualSize())
                )
                drawPath(
                    path = wingPath,
                    color = Color(0xFFFF007F),
                    style = Stroke(width = 6f.toActualSize())
                )
                drawPath(
                    path = wingPath,
                    color = Color.White,
                    style = Stroke(width = 1.5f.toActualSize())
                )
                drawPath(
                    path = wingPath,
                    color = Color(0xFFFF007F).copy(alpha = 0.25f)
                )
            }

            // DRAW BIRD BODY (Chrome / Polished Steel plates)
            val shadowColor = Color(0xFF0F0F1A)
            val armoredPlates = 3
            for (p in 0 until armoredPlates) {
                val scaleFactor = 1.0f - (p * 0.25f)
                val currentRadius = br * scaleFactor
                val slideX = (p * 6f).toActualSize()

                val metalGradient = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFECEFF1), // bright highlights
                        Color(0xFFB0BEC5), // titanium gray
                        Color(0xFF37474F)  // dark rim outline
                    ),
                    center = Offset(bx + slideX - currentRadius / 3f, by - currentRadius / 3f),
                    radius = currentRadius
                )

                // Lower shadow rim
                drawCircle(
                    color = shadowColor.copy(alpha = 0.6f),
                    center = Offset(bx + slideX + 2f.toActualSize(), by + 2f.toActualSize()),
                    radius = currentRadius
                )

                // Armored plate core
                drawCircle(
                    brush = metalGradient,
                    center = Offset(bx + slideX, by),
                    radius = currentRadius
                )
            }

            // DRAW NEON EYE-VISOR (Glinting cybernetic camera eye)
            val visorW = br * 0.9f
            val visorH = br * 0.28f
            val visorX = bx + br * 0.35f
            val visorY = by - visorH / 1.5f

            // 1. Cyan neon backdrop glow
            drawRoundRect(
                color = Color(0x8000FFFF),
                topLeft = Offset(visorX - 2f.toActualSize(), visorY - 2f.toActualSize()),
                size = Size(visorW + 4f.toActualSize(), visorH + 4f.toActualSize()),
                cornerRadius = CornerRadius(4f.toActualSize(), 4f.toActualSize())
            )
            // 2. Clear bright neon cyan core
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF00FFCC), Color(0xFF00FFFF))
                ),
                topLeft = Offset(visorX, visorY),
                size = Size(visorW, visorH),
                cornerRadius = CornerRadius(4f.toActualSize(), 4f.toActualSize())
            )
            // 3. Central white laser glint
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(visorX + 12f.toActualSize(), visorY + visorH * 0.3f),
                size = Size(visorW * 0.4f, visorH * 0.4f),
                cornerRadius = CornerRadius(2f.toActualSize(), 2f.toActualSize())
            )

            // Draw Beak element (Mechanical sharp nose guard)
            val beakPath = Path().apply {
                moveTo(bx + br * 0.9f, by - br * 0.15f)
                lineTo(bx + br * 1.35f, by + br * 0.15f)
                lineTo(bx + br * 0.78f, by + br * 0.35f)
                close()
            }
            drawPath(
                brush = Brush.verticalGradient(colors = listOf(Color(0xFF455A64), Color(0xFF263238))),
                path = beakPath
            )

            // Small cyber antenna sticking out of head
            drawLine(
                color = Color(0xFF90A4AE),
                start = Offset(bx - 5f.toActualSize(), by - br * 0.85f),
                end = Offset(bx - 12f.toActualSize(), by - br * 1.4f),
                strokeWidth = 3f.toActualSize()
            )
            drawCircle(
                color = Color(0xFFFF007F),
                center = Offset(bx - 12f.toActualSize(), by - br * 1.4f),
                radius = 5f.toActualSize()
            )

            // 8. Draw Rain streaks
            val rainColor = Color(0x756BDEFF)
            for (drop in rain) {
                val rx = drop.x.toActualX()
                val ry = drop.y.toActualY()
                val rLen = drop.length.toActualY()

                // Angle rain slightly to the left representing metropolitan wind drift
                drawLine(
                    color = rainColor,
                    start = Offset(rx, ry),
                    end = Offset(rx - 3f.toActualX(), ry + rLen),
                    strokeWidth = 1.3f
                )
            }
        }

        // 9. overlay HUD panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // PAUSE BUTTON (TOUCH TARGET 48DP+)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0x7A000000))
                    .clickable(onClick = { viewModel.togglePause() })
                    .testTag("pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    if (gameState == GameState.PAUSED) {
                        val path = Path().apply {
                            moveTo(6.dp.toPx(), 4.dp.toPx())
                            lineTo(18.dp.toPx(), 12.dp.toPx())
                            lineTo(6.dp.toPx(), 20.dp.toPx())
                            close()
                        }
                        drawPath(path = path, color = Color(0xFF00FFFF))
                    } else {
                        drawRect(
                            color = Color(0xFF00FFFF),
                            topLeft = Offset(7.dp.toPx(), 5.dp.toPx()),
                            size = Size(3.dp.toPx(), 14.dp.toPx())
                        )
                        drawRect(
                            color = Color(0xFF00FFFF),
                            topLeft = Offset(14.dp.toPx(), 5.dp.toPx()),
                            size = Size(3.dp.toPx(), 14.dp.toPx())
                        )
                    }
                }
            }

            // GLOWING NEON CORE ACTIVE SCORE (Pulse animate sizes)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = score.toString(),
                    color = Color(0xFF00FFFF),
                    fontSize = 58.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .shadow(
                            elevation = (8 * neonPulse).dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color(0xFF00FFFF),
                            spotColor = Color(0xFF00FFFF)
                        )
                        .testTag("hud_current_score")
                )
            }

            // NEON HIGH SCORE
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.testTag("hud_high_score_panel")
            ) {
                Text(
                    text = "HIGH SCORE",
                    color = Color(0xFFB0BEC5),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = highScore.toString(),
                    color = Color(0xFFFF007F),
                    fontSize = 19.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Sub HUD element (Level tracker & Finger tap layout in bottom-right)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomEnd
        ) {
            Column(
                modifier = Modifier
                    .padding(end = 24.dp, bottom = 28.dp)
                    .testTag("level_tracker_hud"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "LEVEL $level",
                    color = Color(0xFFFFCC00),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .shadow(
                            elevation = 4.dp,
                            clip = false,
                            ambientColor = Color(0xFFFFCC00),
                            spotColor = Color(0xFFFFCC00)
                        )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Pulsing TAP indicator
                if (gameState == GameState.START || gameState == GameState.PLAYING) {
                    Box(
                        modifier = Modifier
                            .size((36 * fingerPulse).dp)
                            .clip(CircleShape)
                            .background(Color(0x280FFFFF))
                            .shadow(2.dp, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color(0xFF00FFFF),
                                radius = 8f * density,
                                style = Stroke(width = 2.5f * density)
                            )
                        }
                    }
                }
            }
        }

        // 10. Screen state panels: START (Home) Menu
        AnimatedVisibility(
            visible = gameState == GameState.START,
            enter = fadeIn(animationSpec = tween(400)),
            exit = fadeOut(animationSpec = tween(300))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xDD03010D)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(26.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xE614052C))
                        .shadow(12.dp, spotColor = Color(0xFFFF007F))
                        .padding(32.dp)
                        .widthIn(max = 450.dp)
                        .testTag("start_menu_panel"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CYBER FLAP",
                        color = Color(0xFFFF007F),
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .shadow(
                                elevation = 6.dp,
                                clip = false,
                                ambientColor = Color(0xFFFF007F)
                            )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "NEURAL INTERFACE LINK v1.4",
                        color = Color(0xFF00FFCC),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Guide the cybernetic bio-drone through glowing industrial conduits. Tap to activate jet propulsion triggers.",
                        color = Color(0xFFECEFF1),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(30.dp))

                    Button(
                        onClick = { viewModel.startGame() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF007F)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("start_game_button")
                    ) {
                        Text(
                            text = "INITIALIZE CORE",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "TARGET DENSITY HIGH LEVEL RECORD: $highScore",
                        color = Color(0xFFFFCC00),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 11. Screen state panels: PAUSE overlay panel
        AnimatedVisibility(
            visible = gameState == GameState.PAUSED,
            enter = fadeIn(animationSpec = tween(280)),
            exit = fadeOut(animationSpec = tween(240))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA020108)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xF0070F1A))
                        .shadow(16.dp, spotColor = Color(0xFF00FFFF))
                        .padding(28.dp)
                        .widthIn(max = 420.dp)
                        .testTag("pause_menu_panel"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "INTERFACE PAUSED",
                        color = Color(0xFF00FFFF),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "GRID COORDINATE INTEGRITY PERSISTS",
                        color = Color(0xFF90A4AE),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    Button(
                        onClick = { viewModel.togglePause() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FFFF)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("resume_button")
                    ) {
                        Text(
                            text = "RESUME DRONE LINK",
                            color = Color(0xFF070F1A),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { viewModel.startGame() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("restart_from_pause")
                    ) {
                        Text(
                            text = "REBOOT SECTOR",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 12. Screen state panels: GAME OVER panel
        AnimatedVisibility(
            visible = gameState == GameState.OVER,
            enter = fadeIn(animationSpec = tween(400)),
            exit = fadeOut(animationSpec = tween(300))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF3090214)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFA140224))
                        .shadow(20.dp, spotColor = Color(0xFFFF007F))
                        .padding(32.dp)
                        .widthIn(max = 440.dp)
                        .testTag("game_over_panel"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "LINK DISCONNECTED",
                        color = Color(0xFFFF007F),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.shadow(8.dp, ambientColor = Color(0xFFFF007F), clip = false)
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "CRITICAL DIAGNOSTIC: BIO-DRONE CRASHED",
                        color = Color(0xFFFFCC00),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // SCORE CARD WITH BARS
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0F001D))
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "SECTOR SCORE",
                                color = Color(0xFFECEFF1),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                score.toString(),
                                color = Color(0xFF00FFFF),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "DIFFICULTY HEIGHT",
                                color = Color(0xFFECEFF1),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                "LEVEL $level",
                                color = Color(0xFFFFCC00),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        HorizontalDivider(color = Color(0x3DFF007F), thickness = 1.dp)

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "BEST SECTOR RECORD",
                                color = Color(0xFF90A4AE),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                highScore.toString(),
                                color = Color(0xFFFF007F),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    Button(
                        onClick = { viewModel.startGame() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF007F)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("restart_game_button")
                    ) {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            drawArc(
                                color = Color.White,
                                startAngle = 0f,
                                sweepAngle = 280f,
                                useCenter = false,
                                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                                size = Size(16.dp.toPx(), 16.dp.toPx()),
                                style = Stroke(width = 2.5f.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val arrowPath = Path().apply {
                                moveTo(13.dp.toPx(), 0.dp.toPx())
                                lineTo(17.dp.toPx(), 4.dp.toPx())
                                lineTo(13.dp.toPx(), 8.dp.toPx())
                                close()
                            }
                            drawPath(path = arrowPath, color = Color.White)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "REBOOT LINK",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { viewModel.resetToMenu() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("home_menu_button")
                    ) {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val housePath = Path().apply {
                                moveTo(9.dp.toPx(), 1.dp.toPx())
                                lineTo(1.dp.toPx(), 8.dp.toPx())
                                lineTo(3.dp.toPx(), 8.dp.toPx())
                                lineTo(3.dp.toPx(), 16.dp.toPx())
                                lineTo(7.dp.toPx(), 16.dp.toPx())
                                lineTo(7.dp.toPx(), 11.dp.toPx())
                                lineTo(11.dp.toPx(), 11.dp.toPx())
                                lineTo(11.dp.toPx(), 16.dp.toPx())
                                lineTo(15.dp.toPx(), 16.dp.toPx())
                                lineTo(15.dp.toPx(), 8.dp.toPx())
                                lineTo(17.dp.toPx(), 8.dp.toPx())
                                close()
                            }
                            drawPath(path = housePath, color = Color.White)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "SYSTEM ARCHIVE",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
