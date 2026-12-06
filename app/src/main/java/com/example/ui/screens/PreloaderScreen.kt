package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.AutoResizeText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MontserratAlternatesFontFamily
import com.example.ui.theme.NeuroCyan
import com.example.ui.theme.NeuroEmerald
import com.example.ui.theme.NeuroIndigo
import com.example.ui.theme.NeuroPurple
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PreloaderScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val loadProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Multi-phase smooth startup progress animation
        loadProgress.animateTo(0.38f, tween(520, easing = FastOutSlowInEasing))
        delay(110L)
        loadProgress.animateTo(0.76f, tween(640, easing = FastOutSlowInEasing))
        delay(90L)
        loadProgress.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        delay(180L)
        onFinished()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "preloader_orbit")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val brainPulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "brain_pulse"
    )
    val floatWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "float_wave"
    )

    val percent = (loadProgress.value * 100f).roundToInt().coerceIn(0, 100)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF070B18),
                        Color(0xFF0D142B),
                        Color(0xFF090E1E)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("preloader_screen")
    ) {
        val screenW = maxWidth
        val screenH = maxHeight
        val isCompactH = screenH < 640.dp
        val heroBoxSize: Dp = minOf(screenW * 0.80f, screenH * 0.44f, 330.dp)
        val dynamicSidePad = (screenW * 0.05f).coerceIn(16.dp, 42.dp)
        val dynamicBottomPad = (screenH * 0.024f).coerceIn(10.dp, 32.dp)
        val dynamicRightVersionPad = (screenW * 0.045f).coerceIn(14.dp, 44.dp)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.55f))

            // Game Title in decorative Montserrat Alternates font
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dynamicSidePad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AutoResizeText(
                    text = "НейроВызов",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = MontserratAlternatesFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompactH) 34.sp else 42.sp,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    minFontSize = 22.sp
                )
                AutoResizeText(
                    text = "Внимание • Память • Логика • Скорость",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = MontserratAlternatesFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = NeuroCyan.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.weight(0.35f))

            // Centerpiece: Human Brain + Orbiting Arrows, Loops, Sudoku tiles
            BrainOrbitScene(
                sceneSize = heroBoxSize,
                orbitAngleDeg = orbitAngle,
                brainPulse = brainPulse,
                floatWaveRad = floatWave
            )

            Spacer(modifier = Modifier.weight(0.5f))

            // Bottom loading bar + percentages + MAD Russian Development Studio
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = dynamicSidePad),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoResizeText(
                        text = when {
                            percent < 35 -> "Подготовка тренажёров..."
                            percent < 75 -> "Настройка уровней..."
                            else -> "Запуск..."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NeuroCyan,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("preloader_percent")
                    )
                }

                LinearProgressIndicator(
                    progress = { loadProgress.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .testTag("preloader_progress"),
                    color = NeuroCyan,
                    trackColor = Color(0xFF1E293B)
                )

                Spacer(modifier = Modifier.height(6.dp))

                AutoResizeText(
                    text = "MAD Russian Development Studio",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MontserratAlternatesFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = Color(0xFFE2E8F0),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("preloader_studio")
                )
            }

            // Even lower on the right side with dynamic bottom & right margins based on screen size
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        end = dynamicRightVersionPad,
                        bottom = dynamicBottomPad,
                        top = (screenH * 0.012f).coerceIn(6.dp, 18.dp)
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.testTag("preloader_version")
                )
            }
        }
    }
}

@Composable
private fun BrainOrbitScene(
    sceneSize: Dp,
    orbitAngleDeg: Float,
    brainPulse: Float,
    floatWaveRad: Float
) {
    val tileSize = (sceneSize * 0.175f).coerceIn(40.dp, 58.dp)

    BoxWithConstraints(
        modifier = Modifier.size(sceneSize),
        contentAlignment = Alignment.Center
    ) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val boxPx = with(density) { sceneSize.toPx() }
        val tilePx = with(density) { tileSize.toPx() }
        val orbitRx = (boxPx - tilePx) * 0.44f
        val orbitRy = (boxPx - tilePx) * 0.37f

        // Orbit rings + Glowing Human Brain Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f

            // Ambient radial glow behind brain
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeuroIndigo.copy(alpha = 0.36f),
                        NeuroCyan.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.48f
                ),
                radius = size.minDimension * 0.48f,
                center = Offset(cx, cy)
            )

            // Dual subtle elliptical orbit tracks
            drawOval(
                color = NeuroCyan.copy(alpha = 0.16f),
                topLeft = Offset(cx - orbitRx, cy - orbitRy),
                size = Size(orbitRx * 2f, orbitRy * 2f),
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawOval(
                color = NeuroPurple.copy(alpha = 0.14f),
                topLeft = Offset(cx - orbitRx * 0.84f, cy - orbitRy * 0.84f),
                size = Size(orbitRx * 1.68f, orbitRy * 1.68f),
                style = Stroke(width = 1.dp.toPx())
            )

            // Stylized glowing Human Brain in the center
            drawHumanBrain(
                center = Offset(cx, cy),
                radius = size.minDimension * 0.23f * brainPulse,
                pulse = brainPulse
            )
        }

        // Orbiting element 1: Arrows tile
        OrbitBadge(
            angleDeg = orbitAngleDeg + 20f,
            rx = orbitRx,
            ry = orbitRy,
            bobPx = sin(floatWaveRad) * 6f,
            accent = NeuroCyan,
            tileSize = tileSize
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                drawMiniArrow(0f, NeuroCyan)
                drawMiniArrow(90f, NeuroEmerald, offsetFraction = Offset(0.18f, 0.18f), scale = 0.56f)
            }
        }

        // Orbiting element 2: Loops / Pipes tile
        OrbitBadge(
            angleDeg = orbitAngleDeg + 110f,
            rx = orbitRx,
            ry = orbitRy,
            bobPx = sin(floatWaveRad + 1.4f) * 6f,
            accent = NeuroPurple,
            tileSize = tileSize
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                val w = size.width
                val h = size.height
                val stroke = minOf(w, h) * 0.19f
                // Infinity-loop curved arcs + center node
                drawArc(
                    color = NeuroPurple,
                    startAngle = 90f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.5f, -h * 0.5f),
                    size = Size(w, h),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = NeuroCyan,
                    startAngle = 270f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(-w * 0.5f, h * 0.5f),
                    size = Size(w, h),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = stroke * 0.45f)
            }
        }

        // Orbiting element 3: Sudoku mini-grid tile
        OrbitBadge(
            angleDeg = orbitAngleDeg + 200f,
            rx = orbitRx,
            ry = orbitRy,
            bobPx = sin(floatWaveRad + 2.8f) * 6f,
            accent = NeuroIndigo,
            tileSize = tileSize
        ) {
            SudokuMiniBadge()
        }

        // Orbiting element 4: Glowing Arrow-Left / Speed element on opposite arc
        OrbitBadge(
            angleDeg = orbitAngleDeg + 290f,
            rx = orbitRx,
            ry = orbitRy,
            bobPx = sin(floatWaveRad + 4.2f) * 6f,
            accent = NeuroEmerald,
            tileSize = tileSize * 0.88f
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                drawMiniArrow(315f, NeuroEmerald)
            }
        }
    }
}

@Composable
private fun OrbitBadge(
    angleDeg: Float,
    rx: Float,
    ry: Float,
    bobPx: Float,
    accent: Color,
    tileSize: Dp,
    content: @Composable () -> Unit
) {
    val rad = angleDeg * (PI / 180.0)
    val dx = (rx * cos(rad)).toFloat()
    val dy = (ry * sin(rad)).toFloat() + bobPx
    val depthScale = (0.90f + 0.14f * ((sin(rad).toFloat() + 1f) * 0.5f))

    Box(
        modifier = Modifier
            .offset { IntOffset(dx.roundToInt(), dy.roundToInt()) }
            .size(tileSize)
            .graphicsLayer {
                scaleX = depthScale
                scaleY = depthScale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xE6131C35))
            .border(1.5.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SudokuMiniBadge() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val cells = listOf(listOf("4", "1"), listOf("2", "3"))
        cells.forEach { row ->
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                row.forEach { digit ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(4.dp))
                            .background(NeuroIndigo.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = digit,
                            fontSize = 10.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawMiniArrow(
    rotationDeg: Float,
    color: Color,
    offsetFraction: Offset = Offset.Zero,
    scale: Float = 1f
) {
    val cx = size.width * (0.5f + offsetFraction.x)
    val cy = size.height * (0.5f + offsetFraction.y)
    val u = size.minDimension * scale
    val path = Path().apply {
        moveTo(cx, cy - u * 0.42f)
        lineTo(cx + u * 0.34f, cy - u * 0.04f)
        lineTo(cx + u * 0.12f, cy - u * 0.04f)
        lineTo(cx + u * 0.12f, cy + u * 0.42f)
        lineTo(cx - u * 0.12f, cy + u * 0.42f)
        lineTo(cx - u * 0.12f, cy - u * 0.04f)
        lineTo(cx - u * 0.34f, cy - u * 0.04f)
        close()
    }
    rotate(rotationDeg, pivot = Offset(cx, cy)) {
        drawPath(path, color = color)
    }
}

private fun DrawScope.drawHumanBrain(
    center: Offset,
    radius: Float,
    pulse: Float
) {
    val cx = center.x
    val cy = center.y

    // Left hemisphere silhouette
    val leftHemi = Path().apply {
        moveTo(cx - radius * 0.05f, cy - radius * 0.78f)
        cubicTo(
            cx - radius * 0.72f, cy - radius * 0.85f,
            cx - radius * 1.12f, cy - radius * 0.25f,
            cx - radius * 0.94f, cy + radius * 0.24f
        )
        cubicTo(
            cx - radius * 0.84f, cy + radius * 0.68f,
            cx - radius * 0.36f, cy + radius * 0.78f,
            cx - radius * 0.06f, cy + radius * 0.64f
        )
        close()
    }

    // Right hemisphere silhouette
    val rightHemi = Path().apply {
        moveTo(cx + radius * 0.05f, cy - radius * 0.78f)
        cubicTo(
            cx + radius * 0.72f, cy - radius * 0.85f,
            cx + radius * 1.12f, cy - radius * 0.25f,
            cx + radius * 0.94f, cy + radius * 0.24f
        )
        cubicTo(
            cx + radius * 0.84f, cy + radius * 0.68f,
            cx + radius * 0.36f, cy + radius * 0.78f,
            cx + radius * 0.06f, cy + radius * 0.64f
        )
        close()
    }

    val brainFill = Brush.linearGradient(
        colors = listOf(
            Color(0xFF6366F1).copy(alpha = 0.88f),
            Color(0xFF8B5CF6).copy(alpha = 0.85f),
            Color(0xFF06B6D4).copy(alpha = 0.80f)
        ),
        start = Offset(cx - radius, cy - radius),
        end = Offset(cx + radius, cy + radius)
    )

    // Brain stem base
    drawRoundRect(
        color = NeuroIndigo.copy(alpha = 0.68f),
        topLeft = Offset(cx - radius * 0.14f, cy + radius * 0.56f),
        size = Size(radius * 0.28f, radius * 0.34f),
        cornerRadius = CornerRadius(radius * 0.12f, radius * 0.12f)
    )

    drawPath(leftHemi, brush = brainFill)
    drawPath(rightHemi, brush = brainFill)

    val outlineStroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawPath(leftHemi, color = Color(0xFFCBD5FF), style = outlineStroke)
    drawPath(rightHemi, color = Color(0xFFCBD5FF), style = outlineStroke)

    // Cortical folds (gyri curves) symmetrically on both hemispheres
    val foldStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    val foldColor = Color.White.copy(alpha = 0.65f)
    for (side in listOf(-1f, 1f)) {
        val fold1 = Path().apply {
            moveTo(cx + side * radius * 0.18f, cy - radius * 0.44f)
            cubicTo(
                cx + side * radius * 0.55f, cy - radius * 0.58f,
                cx + side * radius * 0.74f, cy - radius * 0.26f,
                cx + side * radius * 0.45f, cy - radius * 0.14f
            )
        }
        val fold2 = Path().apply {
            moveTo(cx + side * radius * 0.22f, cy + radius * 0.04f)
            cubicTo(
                cx + side * radius * 0.76f, cy - radius * 0.06f,
                cx + side * radius * 0.80f, cy + radius * 0.36f,
                cx + side * radius * 0.42f, cy + radius * 0.38f
            )
        }
        val fold3 = Path().apply {
            moveTo(cx + side * radius * 0.18f, cy + radius * 0.42f)
            cubicTo(
                cx + side * radius * 0.38f, cy + radius * 0.58f,
                cx + side * radius * 0.58f, cy + radius * 0.54f,
                cx + side * radius * 0.64f, cy + radius * 0.38f
            )
        }
        drawPath(fold1, color = foldColor, style = foldStroke)
        drawPath(fold2, color = foldColor, style = foldStroke)
        drawPath(fold3, color = foldColor, style = foldStroke)
    }

    // Glowing neural nodes & synaptic connections
    val nodes = listOf(
        Offset(cx - radius * 0.46f, cy - radius * 0.34f),
        Offset(cx - radius * 0.54f, cy + radius * 0.16f),
        Offset(cx + radius * 0.46f, cy - radius * 0.34f),
        Offset(cx + radius * 0.54f, cy + radius * 0.16f),
        Offset(cx, cy - radius * 0.14f)
    )
    val glowAlpha = ((pulse - 0.94f) * 8f).coerceIn(0.45f, 1f)
    nodes.forEach { n ->
        drawCircle(color = NeuroCyan.copy(alpha = 0.28f * glowAlpha), radius = 6.dp.toPx(), center = n)
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 2.6.dp.toPx(), center = n)
    }
}
