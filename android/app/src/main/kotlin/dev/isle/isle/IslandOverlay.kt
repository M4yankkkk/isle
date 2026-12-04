package dev.isle.isle

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.media.AudioManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val Accent = Color(0xFFBDF5CE)
private val Muted = Color(0xFF9B9B9B)
private val LuminousCobalt = Color(0xFF5476FF)
private val LuminousViolet = Color(0xFF9382FF)
private val LuminousMist = Color(0xFFC5D0FF)
private val LuminousMuted = Color(0xFF98A0B8)
private val LuminousText = Color(0xFFF5F7FF)

private fun Modifier.luminousIconButton(
    isLuminous: Boolean,
    isGlass: Boolean,
    active: Boolean = false,
    accent: Color = LuminousViolet,
    shape: androidx.compose.ui.graphics.Shape = CircleShape
): Modifier = when {
    isLuminous && active -> this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.34f))
            )
        )
        .border(
            0.9.dp,
            Brush.verticalGradient(
                colors = listOf(Color(0x38FFFFFF), accent.copy(alpha = 0.72f))
            ),
            shape
        )
    isLuminous -> this
        .clip(shape)
        .background(Color(0xB3141624))
        .border(
            0.8.dp,
            Brush.verticalGradient(
                colors = listOf(Color(0x28FFFFFF), accent.copy(alpha = 0.26f))
            ),
            shape
        )
    else -> this
        .clip(shape)
        .background(if (isGlass) Color(0x33FFFFFF) else Color(0xFF1E1E22))
}

@Composable
fun PillOverlay(host: IslandService) {
    val settings = host.settings
    val density = LocalDensity.current.density
    val suppressed = host.state.suppressed
    val hasActivePill = (host.media?.playing == true && settings.media) ||
        (host.clockActivity?.running == true) ||
        (host.charging && settings.charging)
    val showPill = when (settings.pillMode) {
        "always" -> true
        "active" -> hasActivePill
        else -> false
    }
    val visible = !suppressed && showPill
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val pillW = settings.width * density
            val pillH = settings.height * density
            if (visible) {
                drawRoundRect(Color.Black, Offset(0f, 0f), Size(pillW, pillH), CornerRadius(pillH / 2))
                // A small static activity dot avoids covering the physical camera.
                if (host.state.presentation == Presentation.COMPACT && settings.width >= 60) {
                    val hasClock = host.clockActivity?.running == true
                    val hasMedia = host.media?.playing == true
                    if (hasClock && hasMedia) {
                        drawCircle(
                            Color(0xFFB088FF),
                            2.5f * density,
                            Offset(pillW - 18 * density, pillH / 2)
                        )
                        drawCircle(
                            if (host.charging && settings.charging) Accent else Color.White,
                            2.5f * density,
                            Offset(pillW - 8 * density, pillH / 2)
                        )
                    } else {
                        drawCircle(
                            if (hasClock) Color(0xFFB088FF) else if (host.charging && settings.charging) Accent else Color.White,
                            2.5f * density,
                            Offset(pillW - 12 * density, pillH / 2)
                        )
                    }
                }
            }
            if (!suppressed && settings.outline && host.state.presentation != Presentation.EXPANDED) {
                drawRect(Color(0xFF57D6AC), style = androidx.compose.ui.graphics.drawscope.Stroke(density))
                drawRoundRect(Color(0xFFFF594F), Offset(0f, 0f), Size(pillW, pillH), CornerRadius(pillH / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(density))
            }
        }
    }
}

@Composable
fun PanelOverlay(host: IslandService) {
    val settings = host.settings
    val expanded = host.state.presentation == Presentation.EXPANDED
    val suppressed = host.state.suppressed
    val morph = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(0f) }
    val density = LocalDensity.current.density

    LaunchedEffect(expanded, suppressed) {
        if (suppressed) {
            contentAlpha.snapTo(0f)
            morph.snapTo(0f)
            host.animationFinished()
        } else if (expanded) {
            launch {
                delay(85)
                contentAlpha.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
            }
            morph.animateTo(
                1f,
                spring(dampingRatio = 0.72f, stiffness = 220f)
            )
        } else {
            launch {
                contentAlpha.animateTo(0f, tween(70))
            }
            morph.animateTo(
                0f,
                spring(dampingRatio = 0.85f, stiffness = 340f)
            )
            host.animationFinished()
        }
    }

    val hasActivePill = (host.media?.playing == true && settings.media) ||
        (host.clockActivity?.running == true) ||
        (host.charging && settings.charging)
    val isPillMode = when (settings.pillMode) {
        "always" -> true
        "active" -> hasActivePill
        else -> false
    }
    val startW = if (isPillMode) settings.width.toFloat() else settings.height.toFloat()
    val startH = settings.height.toFloat()
    val panelW = host.panelWidthDp
    val panelTop = host.panelTopDp

    var showDashboardOverride by remember { mutableStateOf(false) }
    var userRequestedClock by remember { mutableStateOf(false) }
    var userRequestedCharging by remember { mutableStateOf(false) }
    var multiTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(expanded) {
        if (!expanded) {
            showDashboardOverride = false
            userRequestedClock = false
            userRequestedCharging = false
            multiTab = 0
        }
    }

    val interactive = expanded && !suppressed
    val isNotificationMode = host.peek != null
    val isChargingMode = (host.chargePeek || (userRequestedCharging && host.charging)) && !isNotificationMode && !showDashboardOverride
    val hasMedia = host.media != null && !host.chargePeek
    val hasClock = host.clockActivity != null || userRequestedClock
    val showLyrics = host.lyricsOpen && hasMedia

    val isMultiMode = hasMedia && hasClock && !isNotificationMode && !isChargingMode && !showDashboardOverride
    val isMediaMode = hasMedia && !hasClock && !isNotificationMode && !isChargingMode && !showDashboardOverride
    val isClockMode = hasClock && !hasMedia && !isNotificationMode && !isChargingMode && !showDashboardOverride

    // Screen-specific target heights:
    // - Media Player / Clock / Charging: 184dp (or 248dp when lyrics open)
    // - Multi-Activity: 196dp (or 256dp when lyrics open)
    // - Notification: 224dp
    // - Dashboard / Homescreen: 220dp (generous, uncongested breathing room)
    val targetCardHeight = when {
        isNotificationMode -> 224.dp
        isMultiMode -> if (showLyrics) 256.dp else 196.dp
        isMediaMode -> if (showLyrics) 248.dp else 184.dp
        isChargingMode || isClockMode -> 184.dp
        else -> 220.dp
    }

    // Dynamic height morph animation when switching screens with Apple-like spring curve
    val animatedCardHeight by animateDpAsState(
        targetValue = targetCardHeight,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = 280f
        ),
        label = "islandCardHeight"
    )

    val selectedFont = remember(settings.fontStyle) {
        resolveFontFamily(settings.fontStyle)
    }

    val albumPalette = remember(host.media?.artwork) {
        extractAlbumPalette(host.media?.artwork)
    }
    val peekPalette = remember(host.peek?.key, host.peek?.appIcon) {
        extractAlbumPalette(host.peek?.appIcon)
    }

    val isClockTabActive = isClockMode || (isMultiMode && multiTab == 1)
    val isMediaTabActive = isMediaMode || (isMultiMode && multiTab == 0)

    val useAlbumLum = settings.dynamicAlbumColor && albumPalette.hasColor && hasMedia
    val targetLumEdgeGlow = when {
        isNotificationMode -> if (peekPalette.hasColor) peekPalette.luminousEdge else Color(0xFF4C6EFF)
        isChargingMode -> Color(0xFF10B981)
        isMediaTabActive -> if (useAlbumLum) albumPalette.luminousEdge else Color(0xFF4C6EFF)
        isClockTabActive -> if (useAlbumLum) albumPalette.luminousEdge else Color(0xFF6C5CE7)
        else -> Color(0xFF4C6EFF)
    }
    val targetLumCornerGlow = when {
        isNotificationMode -> if (peekPalette.hasColor) peekPalette.luminousCorner else Color(0xFF9B90FF)
        isChargingMode -> Color(0xFF6EE7B7)
        isMediaTabActive -> if (useAlbumLum) albumPalette.luminousCorner else Color(0xFF9B90FF)
        isClockTabActive -> if (useAlbumLum) albumPalette.luminousCorner else Color(0xFFB39DFF)
        else -> Color(0xFF9B90FF)
    }
    val targetLumRim = when {
        isNotificationMode -> if (peekPalette.hasColor) peekPalette.accentColor else LuminousMist
        isChargingMode -> Color(0xFF6EE7B7)
        isMediaTabActive -> if (useAlbumLum) albumPalette.accentColor else LuminousMist
        isClockTabActive -> if (useAlbumLum) albumPalette.accentColor else Color(0xFFB8A6FF)
        else -> LuminousMist
    }

    val animLumEdgeGlow by animateColorAsState(targetValue = targetLumEdgeGlow, animationSpec = tween(420), label = "lumEdgeGlow")
    val animLumCornerGlow by animateColorAsState(targetValue = targetLumCornerGlow, animationSpec = tween(420), label = "lumCornerGlow")
    val animLumRim by animateColorAsState(targetValue = targetLumRim, animationSpec = tween(420), label = "lumRim")

    val shouldAnimateBg = expanded && !suppressed

    var bgTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shouldAnimateBg) {
        if (shouldAnimateBg) {
            var lastNanos = 0L
            while (isActive) {
                withFrameNanos { nanos ->
                    if (lastNanos != 0L) {
                        val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        bgTime = (bgTime + dt) % 628.3185f
                    }
                    lastNanos = nanos
                }
            }
        }
    }

    val luminousShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try { RuntimeShader(LUMINOUS_EDGE_AGSL) } catch (_: Throwable) { null }
        } else null
    }
    val shaderPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, surface = Color.Black)) {
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = selectedFont)) {
            Box(Modifier.fillMaxSize()) {
                val clipPath = remember { Path() }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = panelTop.dp)
                        .width(panelW.dp)
                        .height(animatedCardHeight)
                        .drawWithContent {
                            val raw = morph.value
                            val s = raw.coerceAtLeast(0f)
                            if (s < 0.005f) return@drawWithContent

                            // Width is strictly clamped so it never exceeds panelW or cuts off on sides
                            val px = if (isPillMode) {
                                if (s <= 1f) s.pow(1.15f) else 1f
                            } else {
                                if (s <= 1f) s.pow(0.96f) else 1f
                            }.coerceIn(0f, 1f)

                            val py = if (isPillMode) {
                                if (s <= 1f) s.pow(0.85f) else s
                            } else {
                                if (s <= 1f) s.pow(0.88f) else s
                            }

                            val pr = if (isPillMode) {
                                if (s <= 1f) s.pow(1.4f) else 1f
                            } else {
                                if (s <= 1f) s.pow(1.3f) else 1f
                            }

                            val startW_px = startW * density
                            val startH_px = startH * density
                            val panelW_px = size.width
                            val panelH_px = size.height

                            val curW = (startW_px + (panelW_px - startW_px) * px).coerceIn(startW_px, panelW_px)
                            val curH = (startH_px + (panelH_px - startH_px) * py).coerceAtLeast(startH_px)
                            val curTop = (py - 1f) * panelTop * density
                            val curLeft = (size.width - curW) / 2f

                            // Corner radius:
                            // In transparent/no-pill mode: startW == startH == 34dp.
                            // When s = 0: curW == curH == 34dp, circleRadius = 17dp -> A 100% PERFECT CIRCLE!
                            // While closing: shrinks smoothly into a true circle centered on the camera lens!
                            // When s = 1: curRadius = 28dp (squircle card).
                            val minDim = minOf(curW, curH)
                            val circleRadius = minDim / 2f
                            val cardRadius = 28f * density
                            val curRadius = circleRadius + (cardRadius - circleRadius) * pr

                            val alpha = if (s < 0.01f) 0f else if (s < 0.05f) (s - 0.01f) / 0.04f else 1f

                            clipPath.rewind()
                            clipPath.addRoundRect(
                                RoundRect(
                                    left = curLeft,
                                    top = curTop,
                                    right = curLeft + curW,
                                    bottom = curTop + curH,
                                    cornerRadius = CornerRadius(curRadius, curRadius)
                                )
                            )

                            // 1. Draw Luminous container
                            if (luminousShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                luminousShader.setFloatUniform("uOrigin", curLeft, curTop)
                                luminousShader.setFloatUniform("uResolution", curW.coerceAtLeast(1f), curH.coerceAtLeast(1f))
                                luminousShader.setFloatUniform("uCornerRadius", curRadius)
                                luminousShader.setFloatUniform("uSpread", 62f * density)
                                luminousShader.setFloatUniform("uHotSpread", 22f * density)
                                luminousShader.setFloatUniform("uTime", bgTime)
                                luminousShader.setFloatUniform("uSpeed", settings.luminousSpeed * 0.55f)
                                luminousShader.setColorUniform("uDarkTop", Color(0xFF111218).toArgb())
                                luminousShader.setColorUniform("uDarkBot", Color(0xFF0C0D14).toArgb())
                                luminousShader.setColorUniform("uEdgeGlow", animLumEdgeGlow.toArgb())
                                luminousShader.setColorUniform("uCornerGlow", animLumCornerGlow.toArgb())
                                shaderPaint.shader = luminousShader
                                shaderPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
                                drawIntoCanvas { canvas ->
                                    canvas.nativeCanvas.drawRoundRect(
                                        curLeft,
                                        curTop,
                                        curLeft + curW,
                                        curTop + curH,
                                        curRadius,
                                        curRadius,
                                        shaderPaint
                                    )
                                }
                            } else {
                                val fallbackT = bgTime * (settings.luminousSpeed * 0.45f)
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color(0xFF111218), Color(0xFF0C0D14)),
                                        startY = curTop,
                                        endY = curTop + curH
                                    ),
                                    topLeft = Offset(curLeft, curTop),
                                    size = Size(curW, curH),
                                    cornerRadius = CornerRadius(curRadius, curRadius),
                                    alpha = alpha
                                )
                                clipPath(clipPath) {
                                    val rCorner = (curW * 0.68f).coerceAtLeast(1f)
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, animLumEdgeGlow.copy(alpha = 0.32f), animLumEdgeGlow.copy(alpha = 0.54f)),
                                            startY = curTop + curH * 0.45f,
                                            endY = curTop + curH
                                        ),
                                        topLeft = Offset(curLeft, curTop + curH * 0.45f),
                                        size = Size(curW, curH * 0.55f),
                                        alpha = alpha
                                    )
                                    val sweepX = curLeft + curW * (0.50f + 0.28f * sin(fallbackT))
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(animLumCornerGlow.copy(alpha = 0.36f), Color.Transparent),
                                            center = Offset(sweepX, curTop + curH * 1.03f),
                                            radius = rCorner
                                        ),
                                        center = Offset(sweepX, curTop + curH * 1.03f),
                                        radius = rCorner,
                                        alpha = alpha
                                    )
                                    val topSweepX = curLeft + curW * (0.50f + 0.24f * sin(fallbackT))
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(animLumCornerGlow.copy(alpha = 0.09f), Color.Transparent),
                                            center = Offset(topSweepX, curTop - curH * 0.04f),
                                            radius = rCorner * 0.45f
                                        ),
                                        center = Offset(topSweepX, curTop - curH * 0.04f),
                                        radius = rCorner * 0.45f,
                                        alpha = alpha
                                    )
                                }
                            }

                            // 2. Draw Luminous rim highlight
                            if (s > 0.06f) {
                                val rimAlpha = ((s - 0.06f) / 0.25f).coerceIn(0f, 1f)
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            animLumRim.copy(alpha = 0.20f * rimAlpha * alpha),
                                            animLumEdgeGlow.copy(alpha = 0.12f * rimAlpha * alpha),
                                            animLumRim.copy(alpha = 0.56f * rimAlpha * alpha)
                                        ),
                                        startY = curTop,
                                        endY = curTop + curH
                                    ),
                                    topLeft = Offset(curLeft, curTop),
                                    size = Size(curW, curH),
                                    cornerRadius = CornerRadius(curRadius, curRadius),
                                    style = Stroke(width = 1.1f * density)
                                )
                            }

                            // 3. Clip and draw inner composable content
                            clipPath(clipPath) {
                                this@drawWithContent.drawContent()
                            }
                        }
                ) {
                    val activeScreen = when {
                        isNotificationMode -> 0
                        isChargingMode -> 1
                        isMultiMode -> 2
                        isMediaMode -> 3
                        isClockMode -> 4
                        else -> 5
                    }

                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(
                                start = if (isNotificationMode) 20.dp else 22.dp,
                                end = if (isNotificationMode) 20.dp else 22.dp,
                                top = if (isNotificationMode) 14.dp else if (isChargingMode || isMediaMode || isClockMode || isMultiMode) 18.dp else 20.dp,
                                bottom = if (isNotificationMode) 14.dp else if (isMultiMode) 10.dp else if (isChargingMode || isMediaMode || isClockMode) 18.dp else 20.dp
                            )
                            .graphicsLayer {
                                val ca = contentAlpha.value
                                this.alpha = ((ca - 0.10f) / 0.90f).coerceIn(0f, 1f)
                                val scale = 0.92f + 0.08f * ca
                                this.scaleX = scale
                                this.scaleY = scale
                                this.translationY = (1f - ca) * 6 * density
                            }
                    ) {
                        Crossfade(
                            targetState = activeScreen,
                            animationSpec = tween(durationMillis = 200),
                            label = "screenTransition"
                        ) { screen ->
                            when (screen) {
                                0 -> NotificationCardContent(host, interactive)
                                1 -> ChargingCardContent(
                                    host = host,
                                    interactive = interactive,
                                    onShowDashboard = { showDashboardOverride = true }
                                )
                                2 -> MultiActivityCardContent(
                                    host = host,
                                    interactive = interactive,
                                    selectedTab = multiTab,
                                    onSelectTab = { multiTab = it },
                                    showLyrics = showLyrics,
                                    onToggleLyrics = { host.toggleLyrics() },
                                    onShowDashboard = { showDashboardOverride = true }
                                )
                                3 -> MediaCardContent(
                                    host = host,
                                    interactive = interactive,
                                    showLyrics = showLyrics,
                                    onToggleLyrics = { host.toggleLyrics() },
                                    onShowDashboard = { showDashboardOverride = true }
                                )
                                4 -> ClockCardContent(
                                    host = host,
                                    interactive = interactive,
                                    onShowDashboard = { showDashboardOverride = true }
                                )
                                else -> DashboardContent(
                                    host = host,
                                    interactive = interactive,
                                    onShowPlayer = if (host.media != null) { { showDashboardOverride = false; userRequestedClock = false; userRequestedCharging = false; multiTab = 0 } } else null,
                                    onShowClock = { showDashboardOverride = false; userRequestedClock = true; userRequestedCharging = false; multiTab = 1 },
                                    onShowCharging = if (host.charging) { { showDashboardOverride = false; userRequestedCharging = true; userRequestedClock = false } } else null
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IslandOverlay(host: IslandService) {
    PanelOverlay(host)
}

private fun formatChargeEta(ms: Long, full: Boolean): String {
    if (full) return "Fully charged"
    if (ms <= 0L) return "Calculating..."
    val totalMin = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
    val hours = totalMin / 60
    val mins = totalMin % 60
    return when {
        hours > 0 && mins > 0 -> "${hours}h ${mins}m left"
        hours > 0 -> "${hours}h left"
        else -> "${mins}m left"
    }
}

private fun chargingTierLabel(watts: Float, full: Boolean): String = when {
    full -> "Fully Charged"
    watts >= 15f -> "Fast Charging"
    watts >= 5f -> "Charging"
    watts >= 0.2f -> "Slow Charging"
    else -> "Charging"
}

@Composable
private fun ChargingCardContent(
    host: IslandService,
    interactive: Boolean,
    onShowDashboard: () -> Unit = {}
) {
    val density = LocalDensity.current.density
    val isGlass = host.settings.let { true }
    val isLuminous = true /* luminous */
    val chargeMint = if (isLuminous) Color(0xFF6EE7B7) else Accent
    val chargeEmerald = if (isLuminous) Color(0xFF10B981) else Accent
    val progress = (host.battery.coerceAtLeast(0) / 100f).coerceIn(0f, 1f)
    val watts = host.chargingWatts
    val tierTitle = chargingTierLabel(watts, host.batteryFull)
    val etaText = formatChargeEta(host.chargeTimeRemainingMs, host.batteryFull)
    val sourceSuffix = if (host.chargingSource.isNotEmpty()) " · ${host.chargingSource.uppercase()}" else ""

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // --- 1. Top Bar ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(chargeMint)
                )
                Text(
                    text = "${tierTitle.uppercase()}$sourceSuffix",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = chargeMint
                )
            }

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .luminousIconButton(isLuminous = isLuminous, isGlass = isGlass, accent = chargeMint)
                    .clickable(enabled = interactive, onClick = onShowDashboard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_lucide_layout_grid),
                    contentDescription = "Dashboard",
                    tint = (if (isLuminous) LuminousText else Color.White).copy(alpha = 0.80f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // --- 2. Center: Circular Gauge Ring + Speed & Time to Full ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 4.2f * density
                    val r = (size.minDimension - strokeW) / 2f
                    drawCircle(
                        color = if (isLuminous) Color(0x26FFFFFF) else Color(0xFF26262C),
                        radius = r,
                        center = center,
                        style = Stroke(width = strokeW)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(chargeEmerald, chargeMint, chargeEmerald)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = Offset(strokeW / 2f, strokeW / 2f),
                        size = Size(size.width - strokeW, size.height - strokeW),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (host.battery >= 0) "${host.battery}%" else "—",
                        fontSize = 16.sp,
                        fontFamily = NDotFont,
                        color = if (isLuminous) LuminousText else Color.White,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (watts >= 0.2f) String.format(Locale.US, "%.1f W", watts) else "— W",
                        fontSize = 26.sp,
                        fontFamily = NDotFont,
                        color = if (isLuminous) LuminousText else Color.White,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lucide_zap),
                        contentDescription = "Charging",
                        tint = chargeMint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = if (host.batteryFull) "Battery is at 100%" else "$etaText until full",
                    fontSize = 13.sp,
                    color = if (isLuminous) LuminousMuted else Color(0xFFA5A5A5),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // --- 3. Bottom Sleek Linear Battery Bar ---
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
        ) {
            val w = size.width
            val h = size.height
            val r = h / 2f
            drawRoundRect(
                color = if (isLuminous) Color(0x22FFFFFF) else Color(0x28FFFFFF),
                size = Size(w, h),
                cornerRadius = CornerRadius(r, r)
            )
            if (progress > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(chargeEmerald.copy(alpha = 0.80f), chargeMint)
                    ),
                    size = Size(w * progress, h),
                    cornerRadius = CornerRadius(r, r)
                )
            }
        }
    }
}

@Composable
private fun NotificationCardContent(host: IslandService, interactive: Boolean) {
    val peek = host.peek ?: return
    val iconPalette = remember(peek.key, peek.appIcon) {
        extractAlbumPalette(peek.appIcon)
    }
    val appAccent = if (iconPalette.hasColor) iconPalette.accentColor else LuminousMist
    val appEdge = if (iconPalette.hasColor) iconPalette.luminousEdge else LuminousCobalt
    val heroIcon = peek.largeIcon ?: peek.appIcon

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // --- 1. Top Bar: App Badge + Close ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(appAccent)
                )
                Text(
                    text = peek.app.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = appAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "· now",
                    fontSize = 11.sp,
                    color = LuminousMuted
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .luminousIconButton(isLuminous = true, isGlass = true, accent = appAccent)
                    .clickable(enabled = interactive) { host.collapse() },
                contentAlignment = Alignment.Center
            ) {
                Text("×", color = LuminousText.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }

        // --- 2. Center: App/Sender Icon + Title & Message ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = interactive && peek.intent != null,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    host.openNotification()
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(68.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                appEdge.copy(alpha = 0.45f),
                                appEdge.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension / 2f
                        )
                    )
                }
                if (heroIcon != null) {
                    Image(
                        bitmap = heroIcon.asImageBitmap(),
                        contentDescription = peek.app,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(if (peek.largeIcon != null) CircleShape else RoundedCornerShape(14.dp))
                            .border(
                                0.9.dp,
                                Brush.verticalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.28f), appAccent.copy(alpha = 0.48f))
                                ),
                                if (peek.largeIcon != null) CircleShape else RoundedCornerShape(14.dp)
                            )
                    )
                    if (peek.largeIcon != null && peek.appIcon != null) {
                        Image(
                            bitmap = peek.appIcon.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(20.dp)
                                .clip(CircleShape)
                                .border(1.2.dp, Color(0xFF0E1018), CircleShape)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .luminousIconButton(
                                isLuminous = true,
                                isGlass = true,
                                active = true,
                                accent = appEdge,
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = peek.app.take(1).uppercase(),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = LuminousText
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = peek.title.ifBlank { peek.app },
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LuminousText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (peek.text.isNotBlank()) {
                    Text(
                        text = peek.text,
                        fontSize = 13.sp,
                        color = LuminousMuted,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // --- 3. Bottom Action Row ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (peek.intent != null) {
                Box(
                    modifier = Modifier
                        .luminousIconButton(
                            isLuminous = true,
                            isGlass = true,
                            active = true,
                            accent = appEdge,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable(enabled = interactive) { host.openNotification() }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Open ${peek.app} →",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

private val NDotFont: FontFamily by lazy {
    try {
        FontFamily(
            Font(R.font.doto, FontWeight.Normal),
            Font(R.font.doto, FontWeight.Medium),
            Font(R.font.doto, FontWeight.SemiBold),
            Font(R.font.doto, FontWeight.Bold)
        )
    } catch (_: Exception) {
        FontFamily.Monospace
    }
}

private val NTypeFont: FontFamily by lazy {
    try {
        FontFamily(
            Font(R.font.plus_jakarta_sans, FontWeight.Normal),
            Font(R.font.plus_jakarta_sans, FontWeight.Medium),
            Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
            Font(R.font.plus_jakarta_sans, FontWeight.Bold)
        )
    } catch (_: Exception) {
        FontFamily.SansSerif
    }
}

private val InstrumentSansFont: FontFamily by lazy {
    try {
        FontFamily(
            Font(R.font.instrument_sans_regular, FontWeight.Normal),
            Font(R.font.instrument_sans_medium, FontWeight.Medium),
            Font(R.font.instrument_sans_semibold, FontWeight.SemiBold),
            Font(R.font.instrument_sans_semibold, FontWeight.Bold),
            Font(R.font.instrument_sans_bold, FontWeight.ExtraBold),
            Font(R.font.instrument_sans_bold, FontWeight.Black)
        )
    } catch (_: Exception) {
        FontFamily.Default
    }
}

private val InterFont: FontFamily by lazy {
    try {
        FontFamily(
            Font(R.font.inter_regular, FontWeight.Normal),
            Font(R.font.inter_medium, FontWeight.Medium),
            Font(R.font.inter_medium, FontWeight.SemiBold),
            Font(R.font.inter_medium, FontWeight.Bold)
        )
    } catch (_: Exception) {
        FontFamily.Default
    }
}

private fun resolveFontFamily(style: String): FontFamily = when (style.lowercase()) {
    "ntype" -> NTypeFont
    "inter" -> InterFont
    "ndot" -> NDotFont
    "system" -> FontFamily.Default
    else -> InstrumentSansFont
}

@Composable
private fun DashboardContent(
    host: IslandService,
    interactive: Boolean,
    onShowPlayer: (() -> Unit)? = null,
    onShowClock: (() -> Unit)? = null,
    onShowCharging: (() -> Unit)? = null
) {
    val calendar = remember { Calendar.getInstance() }
    val dayName = remember { SimpleDateFormat("EEEE", Locale.getDefault()).format(calendar.time) }
    val dateText = remember { SimpleDateFormat("d MMMM", Locale.getDefault()).format(calendar.time) }
    val density = LocalDensity.current.density
    val isGlass = host.settings.let { true }
    val isLuminous = true /* luminous */
    val themeArcIdle = if (isLuminous) LuminousViolet else Color(0xFFB088FF)
    val themeCharge = if (isLuminous) Color(0xFF6EE7B7) else Accent

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // --- 1. Top Section: Date & Day (Left) + Battery Gauge Pill (Right) ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Date & Day
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = dayName,
                    fontSize = if (isLuminous) 23.sp else 24.sp,
                    fontWeight = if (isLuminous) FontWeight.SemiBold else FontWeight.Bold,
                    letterSpacing = if (isLuminous) (-0.4).sp else 0.sp,
                    color = Color(0xFFF3F5FA)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dateText,
                    fontSize = if (isLuminous) 13.sp else 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (isLuminous) LuminousMuted else Color(0xFFA5A5A5)
                )
            }

            // Battery Status Pill with Circular Progress Ring & NDot Font
            val pillBg = if (isLuminous) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF141620),
                        0.62f to Color(0xFF161926),
                        1.0f to if (host.charging) Color(0xFF19352E) else Color(0xFF202B52)
                    )
                )
            } else {
                val c = if (isGlass) Color(0xFF1E1E26) else Color(0xFF16161A)
                Brush.verticalGradient(colors = listOf(c, c))
            }
            val pillBorder = if (isLuminous) {
                Brush.verticalGradient(
                    colors = listOf(Color(0x20FFFFFF), LuminousMist.copy(alpha = 0.42f))
                )
            } else {
                val c = if (isGlass) Color(0x38FFFFFF) else Color(0xFF26262A)
                Brush.verticalGradient(colors = listOf(c, c))
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(26.dp))
                    .background(pillBg)
                    .border(
                        if (isLuminous) 0.9.dp else if (isGlass) 1.dp else 0.6.dp,
                        pillBorder,
                        RoundedCornerShape(26.dp)
                    )
                    .clickable(enabled = interactive && onShowCharging != null) { onShowCharging?.invoke() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Progress Gauge Ring
                Box(
                    modifier = Modifier.size(34.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val progress = (host.battery.coerceAtLeast(0) / 100f).coerceIn(0f, 1f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 2.8f * density
                        val r = (size.minDimension - strokeW) / 2f
                        // Inactive track
                        drawCircle(
                            color = Color(0xFF26262C),
                            radius = r,
                            center = center,
                            style = Stroke(width = strokeW)
                        )
                        // Active arc
                        drawArc(
                            color = if (host.charging) themeCharge else themeArcIdle,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(strokeW / 2f, strokeW / 2f),
                            size = Size(size.width - strokeW, size.height - strokeW),
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lucide_zap),
                        contentDescription = "Charge",
                        tint = if (host.charging) themeCharge else Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // NDot Percentage + Live Wattage + Charging ETA Label
                Column(verticalArrangement = Arrangement.Center) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (host.battery >= 0) "${host.battery}%" else "—",
                            fontSize = 18.sp,
                            fontFamily = NDotFont,
                            color = Color.White,
                            lineHeight = 20.sp
                        )
                        if (host.charging && host.chargingWatts >= 0.5f) {
                            val wLabel = if (host.chargingWatts < 10f) {
                                String.format(Locale.US, "%.1fW", host.chargingWatts)
                            } else {
                                "${host.chargingWatts.toInt()}W"
                            }
                            Text(
                                text = wLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = themeCharge,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(themeCharge.copy(alpha = 0.14f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                                style = androidx.compose.ui.text.TextStyle(
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                    Text(
                        text = if (host.charging) {
                            formatChargeEta(host.chargeTimeRemainingMs, host.batteryFull)
                        } else {
                            "Battery"
                        },
                        fontSize = 11.sp,
                        color = if (isLuminous) LuminousMuted else Color(0xFFA5A5A5),
                        lineHeight = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // --- 2. Bottom Section: 4 Squircle Action Tiles ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Action 1: Torch / Flashlight
            val isTorchOn = host.torchOn
            DashboardActionTile(
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lucide_flashlight),
                        contentDescription = "Torch",
                        tint = if (isTorchOn) (if (isLuminous) Color.White else Color(0xFFB088FF)) else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = "Torch",
                active = isTorchOn,
                activeColor = Color(0xFF231C38),
                activeBorderColor = Color(0xFF8A6CFF),
                isGlass = isGlass,
                isLuminous = isLuminous,
                interactive = interactive,
                onClick = { host.toggleTorch() }
            )

            // Action 2: Ringer / Audio Profile
            val rMode = host.ringerMode
            val ringLabel = when (rMode) {
                AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                AudioManager.RINGER_MODE_SILENT -> "Silent"
                else -> "Ring"
            }
            val isRingerActive = rMode != AudioManager.RINGER_MODE_NORMAL
            DashboardActionTile(
                icon = {
                    val iconRes = when (rMode) {
                        AudioManager.RINGER_MODE_VIBRATE -> R.drawable.ic_lucide_vibrate
                        AudioManager.RINGER_MODE_SILENT -> R.drawable.ic_lucide_bell_off
                        else -> R.drawable.ic_lucide_bell
                    }
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = ringLabel,
                        tint = if (isRingerActive) (if (isLuminous) Color.White else Color(0xFFB088FF)) else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = ringLabel,
                active = isRingerActive,
                activeColor = Color(0xFF231C38),
                activeBorderColor = Color(0xFF8A6CFF),
                isGlass = isGlass,
                isLuminous = isLuminous,
                interactive = interactive,
                onClick = { host.toggleRinger() }
            )

            // Action 3: Player / Music
            DashboardActionTile(
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lucide_music),
                        contentDescription = "Music",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = "Player",
                active = false,
                isGlass = isGlass,
                isLuminous = isLuminous,
                interactive = interactive,
                onClick = {
                    if (onShowPlayer != null) {
                        onShowPlayer()
                    } else {
                        host.openMusicApp()
                    }
                }
            )

            // Action 4: Clock / Timer
            val hasClock = host.clockActivity != null
            DashboardActionTile(
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lucide_timer),
                        contentDescription = "Timer",
                        tint = if (hasClock) (if (isLuminous) Color.White else Color(0xFFB088FF)) else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = if (hasClock) {
                    if (host.clockActivity?.mode == ClockMode.STOPWATCH) "Stopwatch" else "Timer"
                } else "Timer",
                active = hasClock,
                activeColor = Color(0xFF231C38),
                activeBorderColor = Color(0xFF8A6CFF),
                isGlass = isGlass,
                isLuminous = isLuminous,
                interactive = interactive,
                onClick = {
                    if (onShowClock != null) {
                        onShowClock()
                    } else {
                        host.startStopwatch()
                    }
                }
            )
        }
    }
}

@Composable
private fun DashboardActionTile(
    icon: @Composable () -> Unit,
    label: String,
    active: Boolean = false,
    activeColor: Color = Color(0xFF231C38),
    activeBorderColor: Color = Color(0xFF8A6CFF),
    isGlass: Boolean = false,
    isLuminous: Boolean = false,
    interactive: Boolean,
    onClick: () -> Unit
) {
    val bgBrush = when {
        isLuminous && active -> Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF141623),
                0.55f to Color(0xFF1D274D),
                1.0f to Color(0xFF5678FF)
            )
        )
        isLuminous -> Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF151721),
                0.68f to Color(0xFF171A27),
                1.0f to Color(0xFF212740)
            )
        )
        active -> {
            val c = if (isGlass) Color(0xFF2E204E) else activeColor
            Brush.verticalGradient(colors = listOf(c, c))
        }
        else -> {
            val c = if (isGlass) Color(0xFF1E1E26) else Color(0xFF16161A)
            Brush.verticalGradient(colors = listOf(c, c))
        }
    }
    val borderBrush = when {
        isLuminous && active -> Brush.verticalGradient(
            colors = listOf(Color(0x30FFFFFF), LuminousMist.copy(alpha = 0.85f))
        )
        isLuminous -> Brush.verticalGradient(
            colors = listOf(Color(0x16FFFFFF), LuminousViolet.copy(alpha = 0.34f))
        )
        active -> {
            val c = if (isGlass) Color(0xFFA78BFA) else activeBorderColor
            Brush.verticalGradient(colors = listOf(c, c))
        }
        else -> {
            val c = if (isGlass) Color(0x30FFFFFF) else Color(0xFF242428)
            Brush.verticalGradient(colors = listOf(c, c))
        }
    }
    val borderW = if (active || isGlass || isLuminous) 1.0.dp else 0.6.dp
    val cornerR = if (isLuminous) 20.dp else 22.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(cornerR))
                .background(bgBrush)
                .border(borderW, borderBrush, RoundedCornerShape(cornerR))
                .clickable(enabled = interactive, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (active) Color.White else if (isLuminous) LuminousMuted else Color(0xFFA0A0A0),
            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
private fun MediaCardContent(
    host: IslandService,
    interactive: Boolean,
    showLyrics: Boolean = false,
    onToggleLyrics: () -> Unit = {},
    onShowDashboard: () -> Unit = {},
    hideTopBar: Boolean = false
) {
    val media = host.media ?: return

    var currentPos by remember(media.position, media.lastPositionUpdate, media.playing) {
        mutableLongStateOf(media.position)
    }

    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(media.playing, media.position, media.lastPositionUpdate) {
        if (media.playing && media.duration > 0L) {
            while (isActive) {
                withFrameMillis {
                    val elapsed = SystemClock.elapsedRealtime() - media.lastPositionUpdate
                    val est = (media.position + (elapsed * media.playbackSpeed).toLong()).coerceIn(0L, media.duration)
                    currentPos = est
                }
            }
        } else {
            currentPos = media.position
        }
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    // Elastic spring seek catchup
    var lastKnownPos by remember { mutableLongStateOf(media.position) }
    LaunchedEffect(media.position) {
        if (!isScrubbing && media.duration > 0L && abs(media.position - lastKnownPos) > 1200L) {
            val target = (media.position.toFloat() / media.duration).coerceIn(0f, 1f)
            animProgress.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 300f)
            )
        }
        lastKnownPos = media.position
    }

    val displayPos = if (isScrubbing && media.duration > 0L) {
        (scrubFraction * media.duration).toLong()
    } else {
        currentPos
    }

    val currentFraction = when {
        isScrubbing -> scrubFraction
        animProgress.isRunning -> animProgress.value
        media.duration > 0L -> (currentPos.toFloat() / media.duration).coerceIn(0f, 1f)
        else -> 0f
    }

    val trackHeight by animateDpAsState(
        targetValue = if (isScrubbing) 8.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 380f),
        label = "trackHeight"
    )

    val thumbScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 420f),
        label = "thumbScale"
    )

    val pulseAnim = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseAnim.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "playheadPulse"
    )
    val pulseRadius by pulseAnim.animateFloat(
        initialValue = 6f,
        targetValue = 11f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "playheadRadius"
    )

    val albumPalette = remember(media.artwork) {
        extractAlbumPalette(media.artwork)
    }
    val haloColor = if (albumPalette.hasColor) albumPalette.accentColor else Color(0x30FFFFFF)
    val targetWaveColor = if (host.settings.dynamicAlbumColor && albumPalette.hasColor) {
        albumPalette.accentColor
    } else {
        Color.White.copy(alpha = 0.88f)
    }
    val animWaveColor by animateColorAsState(
        targetValue = targetWaveColor,
        animationSpec = tween(durationMillis = 280),
        label = "waveformColor"
    )

    val artScale by animateFloatAsState(
        targetValue = if (media.playing) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "artScale"
    )
    val artAlpha by animateFloatAsState(
        targetValue = if (media.playing) 1f else 0.75f,
        animationSpec = tween(220),
        label = "artAlpha"
    )

    var lyricsResult by remember(media.title, media.artist) { mutableStateOf<LyricsResult?>(null) }
    var lyricsLoading by remember(media.title, media.artist) { mutableStateOf(false) }

    LaunchedEffect(showLyrics, media.title, media.artist, media.duration) {
        if (showLyrics && lyricsResult == null) {
            lyricsLoading = true
            lyricsResult = LyricsRepository.fetchLyrics(media.title, media.artist, media.duration)
            lyricsLoading = false
        }
    }

    val useAccent = host.settings.dynamicAlbumColor && albumPalette.hasColor
    val isLuminous = true /* luminous */
    val isGlass = host.settings.let { true }
    val lumAccent = if (useAccent) albumPalette.accentColor else LuminousMist
    val lumEdge = if (useAccent) albumPalette.luminousEdge else LuminousViolet

    val progressBarRow: @Composable () -> Unit = {
        MediaProgressBar(
            host = host,
            media = media,
            interactive = interactive,
            displayPos = displayPos,
            currentFraction = currentFraction,
            trackHeight = trackHeight,
            thumbScale = thumbScale,
            pulseAlpha = pulseAlpha,
            pulseRadius = pulseRadius,
            useAccent = useAccent,
            accentColor = albumPalette.accentColor,
            onScrubStart = { frac ->
                isScrubbing = true
                scrubFraction = frac
            },
            onScrubMove = { frac ->
                scrubFraction = frac
            },
            onScrubEnd = { targetMs ->
                isScrubbing = false
                host.mediaSeek(targetMs)
            },
            onScrubCancel = {
                isScrubbing = false
            },
            animProgress = animProgress
        )
    }

    if (showLyrics) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // --- Lyrics Mode Compact Header ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            enabled = interactive,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { host.openMediaApp() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val art = media.artwork
                    if (art != null) {
                        Image(
                            bitmap = art.asImageBitmap(),
                            contentDescription = "Cover Art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E1E22)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_lucide_music),
                                contentDescription = "Cover",
                                tint = Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLuminous) LuminousText else Color.White,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1200, velocity = 28.dp)
                        )
                        Text(
                            text = media.artist,
                            fontSize = 11.sp,
                            color = if (isLuminous) LuminousMuted else Color(0xFFA5A5A5),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Active Lyrics Button
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .then(
                                if (isLuminous) {
                                    Modifier.luminousIconButton(isLuminous = true, isGlass = isGlass, active = true, accent = lumAccent)
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(if (useAccent) albumPalette.accentColor.copy(alpha = 0.25f) else Color(0x44FFFFFF))
                                        .border(
                                            1.dp,
                                            if (useAccent) albumPalette.accentColor.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.5f),
                                            CircleShape
                                        )
                                }
                            )
                            .clickable(enabled = interactive, onClick = onToggleLyrics),
                        contentAlignment = Alignment.Center
                    ) {
                        LyricsIcon(
                            color = if (useAccent) albumPalette.accentColor else if (isLuminous) LuminousText else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (!hideTopBar) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .luminousIconButton(isLuminous = isLuminous, isGlass = isGlass, accent = lumAccent)
                                .clickable(enabled = interactive, onClick = onShowDashboard),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_lucide_layout_grid),
                                contentDescription = "Dashboard",
                                tint = (if (isLuminous) LuminousText else Color.White).copy(alpha = 0.80f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            // --- Lyrics Scroll Area ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                val res = lyricsResult
                when {
                    lyricsLoading -> {
                        Text(
                            text = "Fetching lyrics...",
                            fontSize = 13.sp,
                            color = Color(0xFF8E8E93)
                        )
                    }
                    res == null || (res.synced.isEmpty() && res.plain.isEmpty() && !res.instrumental) -> {
                        Text(
                            text = "No lyrics found",
                            fontSize = 13.sp,
                            color = Color(0xFF8E8E93)
                        )
                    }
                    res.instrumental -> {
                        Text(
                            text = "Instrumental",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFA5A5A5)
                        )
                    }
                    res.synced.isNotEmpty() -> {
                        val synced = res.synced
                        val activeIdx = remember(displayPos, synced) {
                            val idx = synced.indexOfLast { it.timeMs <= displayPos }
                            if (idx >= 0) idx else 0
                        }
                        val listState = rememberLazyListState()
                        LaunchedEffect(activeIdx) {
                            listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            itemsIndexed(synced) { idx, line ->
                                val isCurrent = idx == activeIdx
                                Text(
                                    text = line.text,
                                    fontSize = if (isCurrent) 15.sp else 13.sp,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isCurrent) Color.White else Color(0x66FFFFFF),
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = interactive && media.duration > 0L) {
                                            host.mediaSeek(line.timeMs)
                                        }
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            itemsIndexed(res.plain) { _, line ->
                                Text(
                                    text = line,
                                    fontSize = 13.sp,
                                    color = Color(0xCCFFFFFF),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // --- Same Interactive Progress Bar as Normal View ---
            progressBarRow()

            // --- Compact Bottom Controls ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(enabled = interactive) { host.mediaAction("previous") },
                    contentAlignment = Alignment.Center
                ) {
                    SkipPreviousIcon(color = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(18.dp, 12.dp))
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (useAccent) albumPalette.accentColor.copy(alpha = 0.22f) else Color(0x22FFFFFF))
                        .border(1.dp, if (useAccent) albumPalette.accentColor.copy(alpha = 0.55f) else Color(0x38FFFFFF), CircleShape)
                        .clickable(enabled = interactive) { host.mediaAction("toggle") },
                    contentAlignment = Alignment.Center
                ) {
                    if (media.playing) {
                        PauseIcon(color = Color.White, modifier = Modifier.size(13.dp, 16.dp))
                    } else {
                        PlayIcon(color = Color.White, modifier = Modifier.size(15.dp, 15.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(enabled = interactive) { host.mediaAction("next") },
                    contentAlignment = Alignment.Center
                ) {
                    SkipNextIcon(color = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(18.dp, 12.dp))
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // --- 1. Top Section: Album Artwork + Title & Artist + Animated Waveform ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Album Artwork with soft Ambient Glow & Play/Pause scale animation
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clickable(
                        enabled = interactive,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        host.openMediaApp()
                    },
                contentAlignment = Alignment.Center
            ) {
                // Soft Ambient Halo
                Canvas(modifier = Modifier.size(76.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                haloColor.copy(alpha = if (media.playing) 0.70f else 0.35f),
                                haloColor.copy(alpha = if (media.playing) 0.30f else 0.12f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension / 2f
                        )
                    )
                }

                // Square Artwork with animated scale + crisp 1dp glass rim
                val art = media.artwork
                val artBorder = if (isLuminous) {
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.26f), lumAccent.copy(alpha = 0.45f))
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.16f))
                    )
                }
                if (art != null) {
                    Image(
                        bitmap = art.asImageBitmap(),
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .graphicsLayer {
                                scaleX = artScale
                                scaleY = artScale
                                alpha = artAlpha
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .border(0.9.dp, artBorder, RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .graphicsLayer {
                                scaleX = artScale
                                scaleY = artScale
                                alpha = artAlpha
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isLuminous) Color(0xB3141624) else Color(0xFF1E1E22))
                            .border(0.9.dp, artBorder, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_lucide_music),
                            contentDescription = "Cover",
                            tint = (if (isLuminous) LuminousText else Color.White).copy(alpha = 0.78f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Track Title & Artist (with smooth marquee for long names)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp)
                    .clickable(
                        enabled = interactive,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        host.openMediaApp()
                    },
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = media.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLuminous) LuminousText else Color.White,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1400, velocity = 28.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = media.artist,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (isLuminous) LuminousMuted else Color(0xFFA5A5A5),
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1800, velocity = 24.dp)
                )
            }

            // Equalizer + Lyrics Toggle + Quick Dashboard Switch (Right side)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WaveformEqualizer(
                    playing = media.playing,
                    color = animWaveColor
                )

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .luminousIconButton(isLuminous = isLuminous, isGlass = isGlass, accent = lumAccent)
                        .clickable(enabled = interactive, onClick = onToggleLyrics),
                    contentAlignment = Alignment.Center
                ) {
                    LyricsIcon(
                        color = (if (isLuminous) LuminousText else Color.White).copy(alpha = 0.82f),
                        modifier = Modifier.size(14.dp)
                    )
                }

                if (!hideTopBar) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .luminousIconButton(isLuminous = isLuminous, isGlass = isGlass, accent = lumAccent)
                            .clickable(enabled = interactive, onClick = onShowDashboard),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_lucide_layout_grid),
                            contentDescription = "Dashboard",
                            tint = (if (isLuminous) LuminousText else Color.White).copy(alpha = 0.80f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        // --- 2. Middle Section: Elapsed Time, Sleek Progress Bar, Total Duration ---
        progressBarRow()

        // --- 3. Bottom Section: Centered Media Playback Controls ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(42.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(
                        enabled = interactive,
                        onClick = { host.mediaAction("previous") }
                    ),
                contentAlignment = Alignment.Center
            ) {
                SkipPreviousIcon(
                    color = if (isLuminous) LuminousText else Color.White,
                    modifier = Modifier.size(24.dp, 16.dp)
                )
            }

            // Play / Pause Button (anchored frosted circle)
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .then(
                        if (isLuminous) {
                            Modifier.luminousIconButton(isLuminous = true, isGlass = isGlass, active = true, accent = lumEdge)
                        } else {
                            Modifier
                                .clip(CircleShape)
                                .background(if (useAccent) albumPalette.accentColor.copy(alpha = 0.22f) else Color(0x20FFFFFF))
                                .border(
                                    1.dp,
                                    if (useAccent) albumPalette.accentColor.copy(alpha = 0.55f) else Color(0x38FFFFFF),
                                    CircleShape
                                )
                        }
                    )
                    .clickable(
                        enabled = interactive,
                        onClick = { host.mediaAction("toggle") }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (media.playing) {
                    PauseIcon(
                        color = Color.White,
                        modifier = Modifier.size(16.dp, 20.dp)
                    )
                } else {
                    PlayIcon(
                        color = Color.White,
                        modifier = Modifier.size(18.dp, 18.dp)
                    )
                }
            }

            // Next Button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(
                        enabled = interactive,
                        onClick = { host.mediaAction("next") }
                    ),
                contentAlignment = Alignment.Center
            ) {
                SkipNextIcon(
                    color = if (isLuminous) LuminousText else Color.White,
                    modifier = Modifier.size(24.dp, 16.dp)
                )
            }
        }
    }
}

@Composable
private fun MediaProgressBar(
    host: IslandService,
    media: MediaInfo,
    interactive: Boolean,
    displayPos: Long,
    currentFraction: Float,
    trackHeight: androidx.compose.ui.unit.Dp,
    thumbScale: Float,
    pulseAlpha: Float,
    pulseRadius: Float,
    useAccent: Boolean,
    accentColor: Color,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: (Long) -> Unit,
    onScrubCancel: () -> Unit,
    animProgress: Animatable<Float, *>
) {
    val isScrubbing = thumbScale > 0.01f
    val isLuminous = true /* luminous */
    val timeColor = if (isLuminous) LuminousMuted else Color(0xFF8E8E93)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatMs(displayPos),
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = timeColor,
            style = androidx.compose.ui.text.TextStyle(
                fontFeatureSettings = "tnum"
            )
        )

        val coroutineScope = rememberCoroutineScope()
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .height(28.dp)
                .pointerInput(interactive, media.duration) {
                    if (!interactive || media.duration <= 0L) return@pointerInput
                    detectTapGestures(
                        onPress = { offset ->
                            val frac = (offset.x / size.width).coerceIn(0f, 1f)
                            onScrubStart(frac)
                            coroutineScope.launch { animProgress.snapTo(frac) }
                            val targetMs = (frac * media.duration).toLong()
                            tryAwaitRelease()
                            onScrubEnd(targetMs)
                        }
                    )
                }
                .pointerInput(interactive, media.duration) {
                    if (!interactive || media.duration <= 0L) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val frac = (offset.x / size.width).coerceIn(0f, 1f)
                            onScrubStart(frac)
                            coroutineScope.launch { animProgress.snapTo(frac) }
                        },
                        onDragEnd = {
                            val targetMs = (currentFraction * media.duration).toLong()
                            onScrubEnd(targetMs)
                        },
                        onDragCancel = onScrubCancel,
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                            onScrubMove(frac)
                            coroutineScope.launch { animProgress.snapTo(frac) }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current.density
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            ) {
                val w = size.width
                val h = size.height
                val centerY = h / 2f
                val currentTrackH = trackHeight.toPx()
                val trackRadius = currentTrackH / 2f
                val currentFrac = currentFraction.coerceIn(0f, 1f)
                val progressW = w * currentFrac

                drawRoundRect(
                    color = if (isLuminous) Color(0x22FFFFFF) else Color(0x38FFFFFF),
                    topLeft = Offset(0f, centerY - currentTrackH / 2f),
                    size = Size(w, currentTrackH),
                    cornerRadius = CornerRadius(trackRadius, trackRadius)
                )

                if (progressW > 0f) {
                    val activeBrush = if (useAccent) {
                        Brush.horizontalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.92f), Color.White, accentColor),
                            startX = 0f,
                            endX = progressW
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.88f), Color.White),
                            startX = 0f,
                            endX = progressW
                        )
                    }

                    drawRoundRect(
                        brush = activeBrush,
                        topLeft = Offset(0f, centerY - currentTrackH / 2f),
                        size = Size(progressW, currentTrackH),
                        cornerRadius = CornerRadius(trackRadius, trackRadius)
                    )

                    if (media.playing && !isScrubbing && progressW > 4f) {
                        val headColor = if (useAccent) accentColor else Color.White
                        val glowR = pulseRadius * density
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    headColor.copy(alpha = pulseAlpha * 0.70f),
                                    headColor.copy(alpha = pulseAlpha * 0.25f),
                                    Color.Transparent
                                ),
                                center = Offset(progressW, centerY),
                                radius = glowR
                            ),
                            center = Offset(progressW, centerY),
                            radius = glowR
                        )
                        drawCircle(
                            color = Color.White,
                            radius = currentTrackH / 2f,
                            center = Offset(progressW, centerY)
                        )
                    }
                }

                if (thumbScale > 0.01f) {
                    val thumbR = (6.5f * density) * thumbScale
                    val thumbGlowR = thumbR * 2.2f
                    val thumbCenter = Offset(progressW.coerceIn(thumbR, w - thumbR), centerY)
                    val accent = if (useAccent) accentColor else Color.White

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.50f * thumbScale),
                                accent.copy(alpha = 0.15f * thumbScale),
                                Color.Transparent
                            ),
                            center = thumbCenter,
                            radius = thumbGlowR
                        ),
                        center = thumbCenter,
                        radius = thumbGlowR
                    )
                    drawCircle(
                        color = Color.White,
                        radius = thumbR,
                        center = thumbCenter
                    )
                    drawCircle(
                        color = Color(0x33000000),
                        radius = thumbR,
                        center = thumbCenter,
                        style = Stroke(width = 1f * density)
                    )
                }
            }
        }

        Text(
            text = if (media.duration > 0L) formatMs(media.duration) else "—:—",
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = timeColor,
            style = androidx.compose.ui.text.TextStyle(
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
private fun MultiActivityCardContent(
    host: IslandService,
    interactive: Boolean,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    showLyrics: Boolean = false,
    onToggleLyrics: () -> Unit = {},
    onShowDashboard: () -> Unit
) {
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(interactive, selectedTab) {
                if (!interactive) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragAccumulator = 0f },
                    onDragEnd = { dragAccumulator = 0f },
                    onDragCancel = { dragAccumulator = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumulator += dragAmount
                        if (dragAccumulator > 36f && selectedTab == 1) {
                            onSelectTab(0)
                            dragAccumulator = 0f
                        } else if (dragAccumulator < -36f && selectedTab == 0) {
                            onSelectTab(1)
                            dragAccumulator = 0f
                        }
                    }
                )
            },
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Horizontal sliding content area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { width -> width } + fadeIn(tween(180)))
                            .togetherWith(slideOutHorizontally { width -> -width } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally { width -> -width } + fadeIn(tween(180)))
                            .togetherWith(slideOutHorizontally { width -> width } + fadeOut(tween(180)))
                    }
                },
                label = "multiActivitySlide"
            ) { tab ->
                when (tab) {
                    0 -> MediaCardContent(
                        host = host,
                        interactive = interactive,
                        showLyrics = showLyrics,
                        onToggleLyrics = onToggleLyrics,
                        onShowDashboard = onShowDashboard,
                        hideTopBar = false
                    )
                    else -> ClockCardContent(
                        host = host,
                        interactive = interactive,
                        onShowDashboard = onShowDashboard,
                        hideTopBar = false
                    )
                }
            }
        }

        // Bottom-center pager dots
        val activeMedia = host.media
        val mediaPalette = remember(activeMedia?.artwork) {
            extractAlbumPalette(activeMedia?.artwork)
        }
        val clockDotAccent = if (activeMedia != null && host.settings.dynamicAlbumColor && mediaPalette.hasColor) {
            mediaPalette.accentColor
        } else {
            Color(0xFFB088FF)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0..1) {
                val isSelected = selectedTab == index
                val dotWidth by animateDpAsState(
                    targetValue = if (isSelected) 16.dp else 5.dp,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
                    label = "pagerDotW$index"
                )
                val isLuminous = true /* luminous */
                val dotColor = when {
                    isSelected && index == 1 -> clockDotAccent
                    isSelected -> if (isLuminous) LuminousText else Color.White
                    else -> if (isLuminous) LuminousMuted.copy(alpha = 0.40f) else Color(0x45FFFFFF)
                }
                Box(
                    modifier = Modifier
                        .height(5.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(dotColor)
                        .clickable(
                            enabled = interactive,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(index) }
                )
            }
        }
    }
}

@Composable
private fun ClockCardContent(
    host: IslandService,
    interactive: Boolean,
    onShowDashboard: () -> Unit = {},
    hideTopBar: Boolean = false
) {
    val activity = host.clockActivity
    val isTimer = activity?.mode == ClockMode.TIMER
    val isRunning = activity?.running == true

    var displayMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(activity?.running, activity?.baseTimeMillis, activity?.mode, activity?.remainingMillis) {
        if (activity != null && activity.running) {
            while (isActive) {
                withFrameMillis {
                    val now = SystemClock.elapsedRealtime()
                    if (activity.mode == ClockMode.STOPWATCH) {
                        displayMs = (now - activity.baseTimeMillis).coerceAtLeast(0L)
                    } else {
                        displayMs = (activity.baseTimeMillis - now).coerceAtLeast(0L)
                    }
                }
            }
        } else {
            displayMs = activity?.remainingMillis ?: 0L
        }
    }

    val isGlass = host.settings.let { true }
    val isLuminous = true /* luminous */
    val media = host.media
    val albumPalette = remember(media?.artwork) {
        extractAlbumPalette(media?.artwork)
    }
    val useMusicAccent = media != null && host.settings.dynamicAlbumColor && albumPalette.hasColor
    val clockAccent = when {
        useMusicAccent -> albumPalette.accentColor
        isLuminous -> LuminousMist
        else -> Color(0xFFB088FF)
    }
    val clockAccentBg = if (useMusicAccent) albumPalette.accentColor.copy(alpha = 0.22f) else Color(0xFF2E204E)
    val clockAccentBorder = if (useMusicAccent) albumPalette.accentColor.copy(alpha = 0.72f) else Color(0xFFA78BFA)
    val clockPauseColor = if (useMusicAccent || isLuminous) Color.White else Color(0xFFD4BFFF)
    val clockBarStart = when {
        useMusicAccent -> albumPalette.luminousEdge
        isLuminous -> LuminousCobalt
        else -> Color(0xFF8A6CFF)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // --- 1. Top Section (omitted if embedded inside multi-activity) ---
        if (!hideTopBar) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Mode indicator chip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isRunning) clockAccent else if (isLuminous) LuminousMuted else Color(0xFF8E8E93))
                    )
                    Text(
                        text = if (isTimer) "TIMER" else "STOPWATCH",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                        color = if (isRunning) clockAccent else if (isLuminous) LuminousMuted else Color(0xFF8E8E93)
                    )
                }

                // Dashboard button
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .luminousIconButton(isLuminous = isLuminous, isGlass = isGlass, accent = clockAccent)
                        .clickable(enabled = interactive, onClick = onShowDashboard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lucide_layout_grid),
                        contentDescription = "Dashboard",
                        tint = (if (isLuminous) LuminousText else Color.White).copy(alpha = 0.80f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        // --- 2. Main Digital Time & Progress Countdown ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (hideTopBar) 0.dp else 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isTimer) {
                // Formatted timer: MM:SS or HH:MM:SS
                val totalSec = (displayMs / 1000).coerceAtLeast(0L)
                val hours = totalSec / 3600
                val mins = (totalSec % 3600) / 60
                val secs = totalSec % 60
                val timerString = if (hours > 0) {
                    "%02d:%02d:%02d".format(hours, mins, secs)
                } else {
                    "%02d:%02d".format(mins, secs)
                }

                Text(
                    text = timerString,
                    fontSize = if (hours > 0) 30.sp else 36.sp,
                    fontFamily = NDotFont,
                    color = if (isLuminous) LuminousText else Color.White,
                    letterSpacing = 2.sp,
                    style = androidx.compose.ui.text.TextStyle(
                        fontFeatureSettings = "tnum"
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Linear Timer Progress Bar
                val totalDur = activity?.totalDurationMillis?.takeIf { it > 0L } ?: 300000L
                val progress = (displayMs.toFloat() / totalDur).coerceIn(0f, 1f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(3.5.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val r = h / 2f
                    // Track
                    drawRoundRect(
                        color = if (isLuminous) Color(0x22FFFFFF) else Color(0x28FFFFFF),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(r, r)
                    )
                    // Active bar
                    if (progress > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(clockBarStart, clockAccent)
                            ),
                            size = Size(w * progress, h),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                }
            } else {
                // Formatted Stopwatch: MM:SS.cs
                val mins = displayMs / 60000
                val secs = (displayMs % 60000) / 1000
                val centis = (displayMs % 1000) / 10

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        fontSize = 36.sp,
                        fontFamily = NDotFont,
                        color = if (isLuminous) LuminousText else Color.White,
                        letterSpacing = 2.sp,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Text(
                        text = ".%02d".format(centis),
                        fontSize = 24.sp,
                        fontFamily = NDotFont,
                        color = if (isLuminous) LuminousMuted else Color(0xFFA0A0A5),
                        modifier = Modifier.padding(bottom = 2.dp),
                        style = androidx.compose.ui.text.TextStyle(
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }

        // --- 3. Bottom Controls ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Button 1 (Left): Reset / Stop
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .then(
                        if (isLuminous) {
                            Modifier.luminousIconButton(isLuminous = true, isGlass = isGlass, accent = clockAccent)
                        } else {
                            Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF1E1E26))
                                .border(0.8.dp, Color(0x30FFFFFF), CircleShape)
                        }
                    )
                    .clickable(
                        enabled = interactive,
                        onClick = {
                            if (isTimer) host.stopTimer() else host.resetStopwatch()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Reset",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isLuminous) LuminousText.copy(alpha = 0.85f) else Color(0xFFCCCCCC)
                )
            }

            // Button 2 (Center Primary): Start / Pause / Resume
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .then(
                        if (isLuminous) {
                            Modifier.luminousIconButton(
                                isLuminous = true,
                                isGlass = isGlass,
                                active = isRunning,
                                accent = if (useMusicAccent) albumPalette.luminousEdge else LuminousViolet
                            )
                        } else {
                            Modifier
                                .clip(CircleShape)
                                .background(if (isRunning) clockAccentBg else Color(0xFF22222A))
                                .border(
                                    1.2.dp,
                                    if (isRunning) clockAccentBorder else Color(0x40FFFFFF),
                                    CircleShape
                                )
                        }
                    )
                    .clickable(
                        enabled = interactive,
                        onClick = {
                            if (activity == null) {
                                host.startStopwatch()
                            } else if (activity.running) {
                                if (isTimer) host.pauseTimer() else host.pauseStopwatch()
                            } else {
                                if (isTimer) host.resumeTimer() else host.resumeStopwatch()
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isRunning) {
                    PauseIcon(
                        color = clockPauseColor,
                        modifier = Modifier.size(16.dp, 20.dp)
                    )
                } else {
                    PlayIcon(
                        color = Color.White,
                        modifier = Modifier.size(20.dp, 20.dp)
                    )
                }
            }

            // Button 3 (Right): +1m for timer OR 5 min for stopwatch
            if (isTimer) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .then(
                            if (isLuminous) {
                                Modifier.luminousIconButton(isLuminous = true, isGlass = isGlass, accent = clockAccent)
                            } else {
                                Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF1E1E26))
                                    .border(0.8.dp, Color(0x30FFFFFF), CircleShape)
                            }
                        )
                        .clickable(
                            enabled = interactive,
                            onClick = { host.addTimerMinute() }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+1m",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = clockAccent
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .then(
                            if (isLuminous) {
                                Modifier.luminousIconButton(isLuminous = true, isGlass = isGlass, accent = clockAccent)
                            } else {
                                Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF1E1E26))
                                    .border(0.8.dp, Color(0x30FFFFFF), CircleShape)
                            }
                        )
                        .clickable(
                            enabled = interactive,
                            onClick = { host.startTimer(300L) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "5 min",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = clockAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveformEqualizer(
    playing: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")

    val h0 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w0"
    )
    val h1 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.98f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w1"
    )
    val h2 by infiniteTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.60f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w2"
    )
    val h3 by infiniteTransition.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(410, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w3"
    )
    val h4 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            animation = tween(460, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w4"
    )

    val animProgress by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = tween(240),
        label = "eqAnim"
    )

    val density = LocalDensity.current.density

    Canvas(modifier = modifier.size(28.dp, 24.dp)) {
        val totalW = size.width
        val totalH = size.height
        val barCount = 5
        val barW = 3.2f * density
        val spacing = (totalW - (barCount * barW)) / (barCount - 1)
        val minH = 3.5f * density

        val heights = floatArrayOf(h0, h1, h2, h3, h4)

        for (i in 0 until barCount) {
            val targetH = (minH + (totalH - minH) * heights[i]) * animProgress + minH * (1f - animProgress)
            val x = i * (barW + spacing)
            val y = (totalH - targetH) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barW, targetH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${if (seconds < 10) "0$seconds" else "$seconds"}"
}

@Composable
private fun SkipPreviousIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gap = w * 0.08f
        val triW = (w - gap) / 2f

        // Left triangle
        val path1 = Path().apply {
            moveTo(triW, 0f)
            lineTo(0f, h / 2f)
            lineTo(triW, h)
            close()
        }
        // Right triangle
        val path2 = Path().apply {
            moveTo(w, 0f)
            lineTo(w - triW, h / 2f)
            lineTo(w, h)
            close()
        }
        drawPath(path1, color)
        drawPath(path2, color)
    }
}

@Composable
private fun SkipNextIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gap = w * 0.08f
        val triW = (w - gap) / 2f

        // Left triangle
        val path1 = Path().apply {
            moveTo(0f, 0f)
            lineTo(triW, h / 2f)
            lineTo(0f, h)
            close()
        }
        // Right triangle
        val path2 = Path().apply {
            moveTo(w - triW, 0f)
            lineTo(w, h / 2f)
            lineTo(w - triW, h)
            close()
        }
        drawPath(path1, color)
        drawPath(path2, color)
    }
}

@Composable
private fun PauseIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.32f
        val cr = CornerRadius(barW / 2f, barW / 2f)
        // Left bar
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, 0f),
            size = Size(barW, h),
            cornerRadius = cr
        )
        // Right bar
        drawRoundRect(
            color = color,
            topLeft = Offset(w - barW, 0f),
            size = Size(barW, h),
            cornerRadius = cr
        )
    }
}

@Composable
private fun PlayIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, h / 2f)
            lineTo(0f, h)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
private fun LyricsIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (h * 0.14f).coerceAtLeast(2f)
        val r = CornerRadius(stroke / 2f, stroke / 2f)
        drawRoundRect(color = color, topLeft = Offset(0f, h * 0.15f), size = Size(w * 0.92f, stroke), cornerRadius = r)
        drawRoundRect(color = color, topLeft = Offset(0f, h * 0.45f), size = Size(w * 0.68f, stroke), cornerRadius = r)
        drawRoundRect(color = color, topLeft = Offset(0f, h * 0.75f), size = Size(w * 0.82f, stroke), cornerRadius = r)
    }
}

private const val LUMINOUS_EDGE_AGSL = """
uniform float2 uOrigin;
uniform float2 uResolution;
uniform float uCornerRadius;
uniform float uSpread;
uniform float uHotSpread;
uniform float uTime;
uniform float uSpeed;
layout(color) uniform half4 uDarkTop;
layout(color) uniform half4 uDarkBot;
layout(color) uniform half4 uEdgeGlow;
layout(color) uniform half4 uCornerGlow;

half4 main(float2 fragCoord) {
    float2 pos = fragCoord - uOrigin;
    float2 halfSize = max(uResolution * 0.5, float2(1.0, 1.0));
    float2 p = pos - halfSize;
    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
    float2 q = abs(p) - halfSize + float2(r, r);
    float k = 32.0;
    float h = clamp(0.5 + 0.5 * (q.y - q.x) / k, 0.0, 1.0);
    float smax = mix(q.x, q.y, h) + k * h * (1.0 - h);
    float dist = min(smax, 0.0) + length(max(q, float2(0.0, 0.0))) - r;
    float inward = max(-dist, 0.0);

    float2 uv = pos / max(uResolution, float2(1.0, 1.0));
    float t = uTime * uSpeed;
    float cornerX = pow(abs(uv.x - 0.5) * 2.0, 1.35);

    // Continuous full-width flowing wave across the entire bottom edge (never splits into isolated spots)
    float w1 = 0.5 + 0.5 * sin(uv.x * 3.8 - t * 1.15);
    float w2 = 0.5 + 0.5 * cos(uv.x * 2.3 + t * 0.85);
    float waveFlow = 0.58 * w1 + 0.42 * w2;

    // Gentle vertical mist undulation across the full width
    float mistRipple = 0.045 * sin(uv.x * 5.0 - t * 1.10) + 0.030 * cos(uv.x * 3.0 + t * 0.80);
    float uvYWarped = clamp(uv.y + mistRipple, 0.0, 1.0);

    // Gaussian blur falloff with continuous full-width floor so the glow stays unbroken
    float bottomWeight = smoothstep(0.24, 1.0, uvYWarped);
    float botMask = 0.56 + 0.24 * cornerX + 0.38 * waveFlow;
    float botSpread = uSpread * (0.92 + 0.34 * cornerX + 0.28 * waveFlow);
    float botFalloff = exp(-pow(inward / max(botSpread, 1.0), 1.75));
    float botHot = exp(-pow(inward / max(uHotSpread, 1.0), 1.85)) * smoothstep(0.54, 1.0, uvYWarped) * (0.62 + 0.38 * waveFlow);
    float botLum = bottomWeight * botMask * botFalloff * 0.78 + botHot * 0.24;

    // Very subtle grazing bounce reflection on top edge & top-left/top-right corners from the bottom light
    float topWeight = smoothstep(0.22, 0.0, uv.y);
    float topReflMask = 0.16 + 0.38 * cornerX + 0.16 * waveFlow;
    float topReflSpread = uSpread * (0.22 + 0.16 * cornerX);
    float topReflFalloff = exp(-pow(inward / max(topReflSpread, 1.0), 1.75));
    float topLum = topWeight * topReflMask * topReflFalloff * 0.10;

    float lum = clamp(botLum + topLum, 0.0, 1.0);
    float hotTotal = clamp(botHot + topLum * 0.35, 0.0, 1.0);

    half4 base = mix(uDarkTop, uDarkBot, half(clamp(uv.y, 0.0, 1.0)));
    float colorShift = clamp(hotTotal * 0.75 + 0.45 * w2, 0.0, 1.0);
    half3 glowCol = mix(uEdgeGlow.rgb, uCornerGlow.rgb, half(colorShift));
    half3 rgb = mix(base.rgb, glowCol, half(lum));
    half outAlpha = clamp(base.a + half(lum * 0.10), 0.0, 1.0);
    return half4(rgb * outAlpha, outAlpha);
}
"""

data class AlbumPalette(
    val topTint: Color = Color(0xFA121217),
    val bottomTint: Color = Color(0xFD09090C),
    val primaryGlow: Color = Color(0xFF282038),
    val secondaryGlow: Color = Color(0xFF181C2E),
    val accentColor: Color = Color.White.copy(alpha = 0.88f),
    val luminousEdge: Color = Color(0xFF4C6EFF),
    val luminousCorner: Color = Color(0xFF9B90FF),
    val hasColor: Boolean = false
)

private fun hueLuminanceBoost(hue: Float): Float {
    // Boost perceptual brightness slightly for deep blues/purples (~245 deg), trim warm yellows (~60 deg)
    val rad = Math.toRadians((hue - 245.0))
    return (cos(rad).toFloat() * 0.055f + 0.015f).coerceIn(-0.04f, 0.07f)
}

private fun extractAlbumPalette(bitmap: Bitmap?): AlbumPalette {
    val fallback = AlbumPalette()
    if (bitmap == null) return fallback
    var scaled: Bitmap? = null
    return try {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return fallback

        val sample = if (w > 24 || h > 24) {
            Bitmap.createScaledBitmap(bitmap, 24, 24, true).also { scaled = it }
        } else bitmap

        val sw = sample.width
        val sh = sample.height
        val binWeight = FloatArray(18)
        val binHueWeight = FloatArray(18)
        val binSatSum = FloatArray(18)
        val binCount = IntArray(18)

        var totalWeight = 0f
        var warmthSum = 0f
        var warmthCount = 0
        val hsv = FloatArray(3)

        for (y in 0 until sh) {
            for (x in 0 until sw) {
                val px = sample.getPixel(x, y)
                val r = android.graphics.Color.red(px)
                val g = android.graphics.Color.green(px)
                val b = android.graphics.Color.blue(px)
                warmthSum += (r - b).toFloat()
                warmthCount++

                android.graphics.Color.colorToHSV(px, hsv)
                val hue = hsv[0]
                val s = hsv[1]
                val v = hsv[2]

                if (v < 0.12f || (s < 0.12f && v > 0.86f)) continue
                if (s >= 0.14f) {
                    val bin = ((hue / 20f).toInt()).coerceIn(0, 17)
                    val weight = (0.35f + s * 0.65f) * (0.4f + 0.6f * v)
                    binWeight[bin] += weight
                    binHueWeight[bin] += hue * weight
                    binSatSum[bin] += s
                    binCount[bin]++
                    totalWeight += weight
                }
            }
        }

        if (totalWeight <= 0.01f) {
            // B&W / sepia / minimalist cover: subtle slate or warm smoke tint
            val avgWarmth = if (warmthCount > 0) warmthSum / warmthCount else 0f
            val monoHue = if (avgWarmth > 12f) 34f else 218f
            val monoSat = if (avgWarmth > 12f) 0.24f else 0.18f
            return AlbumPalette(
                topTint = Color(android.graphics.Color.HSVToColor(0xFA, floatArrayOf(monoHue, monoSat, 0.16f))),
                bottomTint = Color(android.graphics.Color.HSVToColor(0xFD, floatArrayOf(monoHue, monoSat * 0.6f, 0.08f))),
                primaryGlow = Color(android.graphics.Color.HSVToColor(0xFF, floatArrayOf(monoHue, monoSat * 1.2f, 0.28f))),
                secondaryGlow = Color(android.graphics.Color.HSVToColor(0xFF, floatArrayOf((monoHue + 20f) % 360f, monoSat, 0.22f))),
                accentColor = Color(android.graphics.Color.HSVToColor(0xFF, floatArrayOf(monoHue, monoSat * 1.1f, 0.94f))),
                luminousEdge = Color(android.graphics.Color.HSVToColor(0xFF, floatArrayOf(monoHue, (monoSat * 1.4f).coerceIn(0.18f, 0.45f), 0.72f))),
                luminousCorner = Color(android.graphics.Color.HSVToColor(0xFF, floatArrayOf((monoHue + 20f) % 360f, (monoSat * 1.1f).coerceIn(0.16f, 0.38f), 0.90f))),
                hasColor = true
            )
        }

        var primaryBin = 0
        for (i in 1 until 18) {
            if (binWeight[i] > binWeight[primaryBin]) primaryBin = i
        }
        val primaryHue = (binHueWeight[primaryBin] / binWeight[primaryBin]).coerceIn(0f, 360f)
        val primarySat = (binSatSum[primaryBin] / binCount[primaryBin].coerceAtLeast(1)).coerceIn(0.25f, 0.95f)

        // Find distinct secondary color at least 2 bins (~40 deg) apart
        var secondaryBin = -1
        var bestSecondaryW = binWeight[primaryBin] * 0.16f
        for (i in 0 until 18) {
            val dist = abs(i - primaryBin).let { minOf(it, 18 - it) }
            if (dist >= 2 && binWeight[i] > bestSecondaryW) {
                bestSecondaryW = binWeight[i]
                secondaryBin = i
            }
        }

        val secondaryHue: Float
        val secondarySat: Float
        if (secondaryBin >= 0) {
            secondaryHue = (binHueWeight[secondaryBin] / binWeight[secondaryBin]).coerceIn(0f, 360f)
            secondarySat = (binSatSum[secondaryBin] / binCount[secondaryBin].coerceAtLeast(1)).coerceIn(0.25f, 0.90f)
        } else {
            secondaryHue = (primaryHue + 34f) % 360f
            secondarySat = (primarySat * 0.85f).coerceIn(0.28f, 0.78f)
        }

        val pBoost = hueLuminanceBoost(primaryHue)
        val sBoost = hueLuminanceBoost(secondaryHue)

        val topColorInt = android.graphics.Color.HSVToColor(
            0xFA,
            floatArrayOf(primaryHue, primarySat.coerceIn(0.38f, 0.68f), (0.20f + pBoost * 0.6f).coerceIn(0.16f, 0.27f))
        )
        val botColorInt = android.graphics.Color.HSVToColor(
            0xFD,
            floatArrayOf(secondaryHue, (secondarySat * 0.55f).coerceIn(0.18f, 0.45f), 0.09f)
        )
        val primaryGlowInt = android.graphics.Color.HSVToColor(
            0xFF,
            floatArrayOf(primaryHue, (primarySat * 0.92f).coerceIn(0.48f, 0.86f), (0.35f + pBoost).coerceIn(0.30f, 0.46f))
        )
        val secondaryGlowInt = android.graphics.Color.HSVToColor(
            0xFF,
            floatArrayOf(secondaryHue, (secondarySat * 0.88f).coerceIn(0.44f, 0.82f), (0.30f + sBoost).coerceIn(0.25f, 0.42f))
        )
        val accentColorInt = android.graphics.Color.HSVToColor(
            0xFF,
            floatArrayOf(primaryHue, primarySat.coerceIn(0.58f, 0.90f), 0.96f)
        )
        val lumEdgeInt = android.graphics.Color.HSVToColor(
            0xFF,
            floatArrayOf(primaryHue, (primarySat * 0.96f).coerceIn(0.55f, 0.96f), (0.82f + pBoost * 0.6f).coerceIn(0.76f, 0.94f))
        )
        val lumCornerInt = android.graphics.Color.HSVToColor(
            0xFF,
            floatArrayOf(secondaryHue, (secondarySat * 0.88f).coerceIn(0.46f, 0.88f), 0.97f)
        )

        AlbumPalette(
            topTint = Color(topColorInt),
            bottomTint = Color(botColorInt),
            primaryGlow = Color(primaryGlowInt),
            secondaryGlow = Color(secondaryGlowInt),
            accentColor = Color(accentColorInt),
            luminousEdge = Color(lumEdgeInt),
            luminousCorner = Color(lumCornerInt),
            hasColor = true
        )
    } catch (_: Exception) {
        fallback
    } finally {
        if (scaled != null && scaled !== bitmap) scaled?.recycle()
    }
}
