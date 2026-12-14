package com.mochyy.mochymusic.ui.player.styles

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.ui.player.aura.AuraCustomState
import com.mochyy.mochymusic.ui.player.aura.AuraThemeRegistry
import com.mochyy.mochymusic.ui.player.aura.auraClickable
import com.mochyy.mochymusic.ui.player.aura.rememberAuraPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val WAVEFORM_BARS = 40

/**
 * Onda "decorativa" única por canción: se genera a partir del título, así cada tema tiene su propia forma.
 * (No es el audio real: solo una barra de progreso con personalidad.)
 */
private fun auraWaveformPeaks(seed: Int): FloatArray {
    val rnd = Random(seed)
    val raw = FloatArray(WAVEFORM_BARS) { rnd.nextFloat() }
    return FloatArray(WAVEFORM_BARS) { i ->
        val prev = raw[(i - 1).coerceAtLeast(0)]
        val next = raw[(i + 1).coerceAtMost(WAVEFORM_BARS - 1)]
        val smooth = raw[i] * 0.5f + prev * 0.25f + next * 0.25f
        // más fuerte en el centro de la canción que en los extremos, como una onda real
        val envelope = 0.72f + 0.28f * sin((i.toFloat() / (WAVEFORM_BARS - 1)) * PI.toFloat())
        (0.22f + 0.78f * smooth) * envelope
    }
}

/**
 * Minireproductor con degradado adaptativo de portada + onda luminosa, acoplado sobre el dock "cristal líquido" de 4 pestañas.
 *
 * - Deslizar la cápsula a los lados cambia de canción (como YouTube Music); tocarla abre el reproductor.
 * - La onda se arrastra para buscar y los compases cercanos al cabezal laten mientras suena.
 * - La pestaña activa se expande con su nombre; todo con resortes y transiciones suaves.
 */
@Composable
fun AuraLiquidGlassDockWithMiniPlayer(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    progressFraction: Float,
    isPlaying: Boolean,
    selectedTabIndex: Int,
    onSelectTab: (Int) -> Unit,
    onExpandPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onSeekTo: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onPreviousTrack: () -> Unit = {},
    tabLabels: List<String> = listOf("Inicio", "Buscar", "Biblioteca", "Perfil"),
    animated: Boolean = true,
    state: AuraCustomState = AuraThemeRegistry.state
) {
    val palette = rememberAuraPalette(state)
    val currentNext by rememberUpdatedState(onNextTrack)
    val currentPrevious by rememberUpdatedState(onPreviousTrack)

    val miniBgBrush = if (state.miniPlayerGradientEnabled) {
        Brush.horizontalGradient(
            colors = listOf(
                palette.primary.copy(alpha = 0.34f),
                palette.deep.copy(alpha = 0.88f),
                Color(0xE6141418)
            )
        )
    } else {
        Brush.verticalGradient(listOf(Color(0xE618181D), Color(0xF0121216)))
    }

    // deslizar la cápsula: sigue al dedo y, al soltar, vuelve con resorte (o cambia de canción si pasó el umbral)
    var dragDx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val offsetX by animateFloatAsState(
        targetValue = if (dragging) dragDx else 0f,
        animationSpec = if (dragging) snap() else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "miniDrag"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Cápsula superior: mini-reproductor
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX * 0.6f
                    alpha = (1f - abs(offsetX) / (size.width * 1.3f)).coerceIn(0.5f, 1f)
                }
                .auraClickable(pressedScale = 0.985f, onClick = onExpandPlayer)
                .clip(RoundedCornerShape(26.dp))
                .background(miniBgBrush)
                .border(
                    0.9.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.08f))),
                    RoundedCornerShape(26.dp)
                )
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragging = true
                            dragDx = 0f
                        },
                        onDragEnd = {
                            val threshold = size.width * 0.25f
                            if (dragDx < -threshold) currentNext() else if (dragDx > threshold) currentPrevious()
                            dragging = false
                            dragDx = 0f
                        },
                        onDragCancel = {
                            dragging = false
                            dragDx = 0f
                        },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            dragDx += amount
                        }
                    )
                }
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Crossfade(targetState = artworkUrl, animationSpec = tween(450), label = "miniArt") { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
                AnimatedContent(
                    targetState = title to subtitle,
                    transitionSpec = {
                        (fadeIn(tween(260, delayMillis = 60)) +
                            slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 2 }) togetherWith
                            (fadeOut(tween(140)) + slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { -it / 2 })
                    },
                    modifier = Modifier.weight(1f),
                    label = "miniTitle"
                ) { (shownTitle, shownSubtitle) ->
                    Column {
                        Text(
                            text = shownTitle,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = shownSubtitle,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Play/Pause con anillo de progreso cuando no hay onda
                val ringProgress = progressFraction.coerceIn(0f, 1f)
                val showRing = !state.miniPlayerWaveformEnabled
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .auraClickable(pressedScale = 0.84f, onClick = onTogglePlayPause)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (showRing) {
                        Canvas(modifier = Modifier.size(40.dp)) {
                            val stroke = 2.5.dp.toPx()
                            val inset = stroke / 2f
                            drawArc(
                                color = Color.White.copy(alpha = 0.2f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke)
                            )
                            drawArc(
                                color = Color.White,
                                startAngle = -90f,
                                sweepAngle = 360f * ringProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (fadeIn(tween(160)) + scaleIn(initialScale = 0.6f)) togetherWith
                                (fadeOut(tween(100)) + scaleOut(targetScale = 0.6f))
                        },
                        label = "miniPlayPause"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Pausar" else "Reproducir",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .auraClickable(pressedScale = 0.82f, onClick = onNextTrack)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Siguiente",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            AnimatedVisibility(visible = state.miniPlayerWaveformEnabled) {
                AuraMiniWaveformBar(
                    seed = title.hashCode(),
                    progress = progressFraction,
                    playedColor = palette.primary,
                    isPlaying = isPlaying && animated,
                    onSeekTo = onSeekTo
                )
            }
        }

        // Cápsula inferior: dock de navegación "cristal líquido" con píldora activa que se expande
        val navIcons = listOf(
            Icons.Rounded.Home,
            Icons.Rounded.Search,
            Icons.Rounded.LibraryMusic,
            Icons.Rounded.Person
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(CircleShape)
                .background(Color(0xDC16161B))
                .border(
                    0.9.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f))),
                    CircleShape
                )
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navIcons.forEachIndexed { index, icon ->
                val isSelected = selectedTabIndex == index
                val tabWeight by animateFloatAsState(
                    targetValue = if (isSelected) 1.9f else 1f,
                    animationSpec = tween(320, easing = FastOutSlowInEasing),
                    label = "tabWeight"
                )
                val tabBg by animateColorAsState(
                    targetValue = if (isSelected) Color.White.copy(alpha = 0.20f) else Color.Transparent,
                    animationSpec = tween(260),
                    label = "tabBg"
                )
                val tabBorder by animateColorAsState(
                    targetValue = if (isSelected) Color.White.copy(alpha = 0.30f) else Color.Transparent,
                    animationSpec = tween(260),
                    label = "tabBorder"
                )
                val tabTint by animateColorAsState(
                    targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.62f),
                    animationSpec = tween(260),
                    label = "tabTint"
                )
                Box(
                    modifier = Modifier
                        .weight(tabWeight)
                        .height(48.dp)
                        .auraClickable(pressedScale = 0.9f) { onSelectTab(index) }
                        .clip(CircleShape)
                        .background(tabBg)
                        .border(0.8.dp, tabBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tabLabels.getOrNull(index),
                            tint = tabTint,
                            modifier = Modifier.size(23.dp)
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = fadeIn(tween(220, delayMillis = 100)) + expandHorizontally(tween(300, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(120)) + shrinkHorizontally(tween(240, easing = FastOutSlowInEasing))
                        ) {
                            Text(
                                text = tabLabels.getOrNull(index).orEmpty(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Onda de progreso: las barras ya reproducidas toman el color de la portada, la actual es blanca,
 * y mientras suena las cercanas al cabezal laten. Se toca o se arrastra para buscar (solo busca al soltar).
 */
@Composable
private fun AuraMiniWaveformBar(
    seed: Int,
    progress: Float,
    playedColor: Color,
    isPlaying: Boolean,
    onSeekTo: (Float) -> Unit
) {
    val peaks = remember(seed) { auraWaveformPeaks(seed) }
    val currentSeek by rememberUpdatedState(onSeekTo)

    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var committed by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(committed) {
        if (committed != null) {
            delay(450)
            committed = null
        }
    }

    val beat = if (isPlaying) {
        rememberInfiniteTransition(label = "miniBeat").animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(animation = tween(durationMillis = 900, easing = LinearEasing)),
            label = "miniBeatValue"
        )
    } else null

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width).coerceIn(0f, 1f)
                    currentSeek(f)
                    committed = f
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset -> dragFraction = (offset.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        val f = dragFraction
                        if (f != null) {
                            currentSeek(f)
                            committed = f
                        }
                        dragFraction = null
                    },
                    onDragCancel = { dragFraction = null },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                )
            }
    ) {
        val shown = (dragFraction ?: committed ?: progress).coerceIn(0f, 1f)
        val count = peaks.size
        val step = size.width / count
        val barWidth = (step * 0.46f).coerceAtLeast(2.dp.toPx())
        val activeIndex = (shown * count).toInt().coerceIn(0, count - 1)
        val t = beat?.value ?: 0f

        for (index in 0 until count) {
            var level = peaks[index]
            if (beat != null) {
                val d = abs(index - activeIndex)
                if (d < 4) {
                    level += 0.20f * (1f - d / 4f) * (0.5f + 0.5f * sin(t + index * 0.9f))
                }
            }
            val barHeight = (size.height * level.coerceIn(0.1f, 1f)).coerceAtLeast(4.dp.toPx())
            val x = index * step + (step - barWidth) / 2f
            val y = (size.height - barHeight) / 2f
            val color = when {
                index < activeIndex -> playedColor
                index == activeIndex -> Color.White
                else -> Color.White.copy(alpha = 0.28f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
