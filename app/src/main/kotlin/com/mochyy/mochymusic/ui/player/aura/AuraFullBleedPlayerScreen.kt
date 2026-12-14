package com.mochyy.mochymusic.ui.player.aura

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Reproductor principal Aura Full-Bleed:
 * - Portada de borde a borde con disolución suave hacia el fondo mesh (que se mueve despacio y toma los colores de la portada).
 * - Portada con transición cruzada al cambiar de canción, "respira" al reproducir y se desliza con el dedo para saltar de tema.
 * - Barra superior con auto-hide, título que se desliza al cambiar de canción, cápsula de letras en vivo,
 *   barras luminosas (con arrastre fluido) y botones con rebote.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuraFullBleedPlayerScreen(
    title: String,
    artist: String,
    artworkUrl: String?,
    codecLabel: String,
    currentLyricLine: String,
    nextLyricLine: String,
    progressFraction: Float,
    currentTimeLabel: String,
    totalTimeLabel: String,
    volumeFraction: Float,
    outputDeviceLabel: String,
    isPlaying: Boolean,
    isLiked: Boolean,
    isLyricsExpanded: Boolean,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    onSeekTo: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleLike: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSignalPath: () -> Unit,
    onOpenOutputPicker: () -> Unit,
    onOpenQueue: () -> Unit,
    onCollapsePlayer: () -> Unit,
    onShareTrack: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    onOpenAuraSettings: () -> Unit = {},
    animated: Boolean = true,
    state: AuraCustomState = AuraThemeRegistry.state
) {
    var tapPulse by remember { mutableIntStateOf(0) }
    val palette = rememberAuraPalette(state)
    val haptics = LocalHapticFeedback.current

    val baseBackgroundColor = if (state.pureBlackAmoled || state.backdropMode == AuraBackdropMode.AMOLED_FADE) {
        Color.Black
    } else {
        palette.deep
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(baseBackgroundColor)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        // Al tocar el fondo o la portada, alterna la visibilidad de los controles superiores
                        state.isPlayerChromeVisible = !state.isPlayerChromeVisible
                        if (state.isPlayerChromeVisible) tapPulse++
                    }
                )
            }
    ) {
        // Capa 1: fondo mesh animado con los colores de la portada
        AuraMeshBackground(palette = palette, state = state, animated = animated)

        // Capa 2: portada full-bleed (transición cruzada, respiración y gesto de deslizar para cambiar de canción)
        AuraCoverLayer(
            artworkUrl = artworkUrl,
            title = title,
            isPlaying = isPlaying,
            fadeStrength = state.coverFadeStrength,
            onNext = onNextTrack,
            onPrevious = onPreviousTrack,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Capa 3: degradado oscuro arriba (para que los iconos blancos se lean sobre portadas claras)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(150.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.36f), Color.Transparent)))
        )

        // Capa 4: degradado oscuro abajo (legibilidad de título, barras y controles)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.52f)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.34f))))
        )

        // Capa 5: barra superior con auto-hide
        AuraAutoHidingTopBar(
            isPlaying = isPlaying,
            isLyricsExpanded = isLyricsExpanded,
            interactionTrigger = tapPulse,
            onCollapsePlayer = onCollapsePlayer,
            onShareTrack = onShareTrack,
            onOpenMenu = onOpenMoreMenu,
            onOpenAuraSettings = onOpenAuraSettings,
            modifier = Modifier.align(Alignment.TopCenter),
            animated = animated,
            state = state
        )

        // Capa 6: bloque inferior (metadatos, letra en vivo, barras luminosas y controles)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Título + badge de códec + botones Me gusta y Ruta de señal ("^")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedContent(
                    targetState = title to artist,
                    transitionSpec = {
                        (fadeIn(tween(320, delayMillis = 90)) +
                            slideInVertically(tween(380, easing = FastOutSlowInEasing)) { it / 3 }) togetherWith
                            (fadeOut(tween(160)) + slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { -it / 3 })
                    },
                    modifier = Modifier.weight(1f),
                    label = "auraTitle"
                ) { (shownTitle, shownArtist) ->
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = shownTitle,
                                style = palette.auraTextStyle(alpha = 1f, soft = false),
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .then(
                                        if (state.marqueeTitleScroll) {
                                            Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                        } else Modifier
                                    )
                            )
                            if (codecLabel.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = codecLabel,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = shownArtist,
                            style = palette.auraTextStyle(alpha = 0.85f, soft = true),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Botón Me gusta (el corazón da un pequeño salto al cambiar)
                val heartScale = remember { Animatable(1f) }
                LaunchedEffect(isLiked) {
                    heartScale.snapTo(0.7f)
                    heartScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                    )
                }
                AuraGlassActionCircle(onClick = onToggleLike) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "Quitar de me gusta" else "Me gusta",
                        tint = if (isLiked) palette.primary else Color.White,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                scaleX = heartScale.value
                                scaleY = heartScale.value
                            }
                    )
                }

                // Botón Ruta de la señal / Menú FX ("^")
                AuraGlassActionCircle(onClick = onOpenSignalPath) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Ruta de la señal",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Cápsula de letra en vivo (al tocarla abre las letras y oculta la barra superior)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .auraClickable(pressedScale = 0.975f) {
                        state.hideChromeForFocus()
                        onOpenLyrics()
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.primary.copy(alpha = 0.42f),
                                palette.secondary.copy(alpha = 0.20f)
                            )
                        )
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(20.dp))
                    .heightIn(min = 66.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedContent(
                        targetState = currentLyricLine to nextLyricLine,
                        transitionSpec = {
                            (fadeIn(tween(260, delayMillis = 60)) +
                                slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 2 }) togetherWith
                                (fadeOut(tween(150)) + slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { -it / 2 })
                        },
                        modifier = Modifier.weight(1f),
                        label = "auraCapsuleLyric"
                    ) { (current, next) ->
                        Column {
                            if (current.isBlank() && next.isBlank()) {
                                Text(
                                    text = "Toca para ver la letra",
                                    style = palette.auraTextStyle(alpha = 0.9f, soft = true),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = current.ifBlank { "♪" },
                                    style = palette.auraTextStyle(alpha = 1f, soft = false),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = next,
                                    style = palette.auraTextStyle(alpha = 0.65f, soft = true),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Letras",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Barra de progreso: se arrastra con fluidez y solo hace seek al soltar
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AuraLuminousSlider(
                    value = progressFraction,
                    onValueChange = {},
                    accentStart = Color.White,
                    accentMid = palette.secondary,
                    accentEnd = palette.primary,
                    luminousGradient = state.luminousGradientBars,
                    wavy = state.wavySeekbarEnabled && isPlaying,
                    liveUpdates = false,
                    onValueChangeFinished = onSeekTo,
                    animated = animated
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = currentTimeLabel,
                        style = palette.auraTextStyle(alpha = 0.8f, soft = true),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = totalTimeLabel,
                        style = palette.auraTextStyle(alpha = 0.8f, soft = true),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Controles principales de transporte con rebote y brillo detrás del play
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .auraClickable(pressedScale = 0.82f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPreviousTrack()
                        }
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Anterior",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }

                val glowAlpha by animateFloatAsState(
                    targetValue = if (isPlaying) 0.55f else 0f,
                    animationSpec = tween(500),
                    label = "playGlow"
                )
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .drawBehind {
                            if (glowAlpha > 0.01f) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(palette.primary.copy(alpha = glowAlpha), Color.Transparent),
                                        center = center,
                                        radius = size.minDimension * 0.78f
                                    ),
                                    radius = size.minDimension * 0.78f,
                                    center = center
                                )
                            }
                        }
                        .auraClickable(pressedScale = 0.86f) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTogglePlayPause()
                        }
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.7f, animationSpec = spring(Spring.DampingRatioMediumBouncy))) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.7f))
                        },
                        label = "playPauseAnim"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Pausar" else "Reproducir",
                            tint = Color.White,
                            modifier = Modifier.size(58.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .auraClickable(pressedScale = 0.82f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNextTrack()
                        }
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Siguiente",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            // Barra de volumen con el mismo degradado luminoso (ocultable en ajustes)
            AnimatedVisibility(visible = state.showVolumeSlider) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        AuraLuminousSlider(
                            value = volumeFraction,
                            onValueChange = onVolumeChange,
                            accentStart = Color.White,
                            accentMid = palette.secondary,
                            accentEnd = palette.primary,
                            luminousGradient = state.luminousGradientBars,
                            wavy = false,
                            animated = animated
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Fila inferior: píldora de salida de audio + botón circular de cola
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .auraClickable(pressedScale = 0.95f, onClick = onOpenOutputPicker)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = outputDeviceLabel,
                        style = palette.auraTextStyle(alpha = 1f, soft = true),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                AuraGlassActionCircle(onClick = onOpenQueue) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Cola de reproducción",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * La portada: ocupa el 58% superior, se disuelve hacia el fondo, hace transición cruzada al cambiar de canción,
 * "respira" (crece un poco) mientras suena y sigue al dedo cuando se desliza hacia los lados (soltar = cambiar de canción).
 */
@Composable
private fun AuraCoverLayer(
    artworkUrl: String?,
    title: String,
    isPlaying: Boolean,
    fadeStrength: Float,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentNext by rememberUpdatedState(onNext)
    val currentPrevious by rememberUpdatedState(onPrevious)
    var dragDx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }

    val offsetX by animateFloatAsState(
        targetValue = if (dragging) dragDx else 0f,
        animationSpec = if (dragging) snap() else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "coverDrag"
    )
    val breathe by animateFloatAsState(
        targetValue = if (isPlaying) 1.06f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "coverBreathe"
    )

    // hasta dónde la portada es opaca antes de empezar a disolverse
    val solidEnd = (0.9f - 0.4f * fadeStrength).coerceIn(0.25f, 0.8f)
    val midStop = solidEnd + (1f - solidEnd) * 0.6f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.58f)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragging = true
                        dragDx = 0f
                    },
                    onDragEnd = {
                        val threshold = size.width * 0.22f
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
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = offsetX * 0.45f
                    scaleX = breathe
                    scaleY = breathe
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    alpha = (1f - abs(offsetX) / (size.width * 1.4f)).coerceIn(0.45f, 1f)
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Black,
                            solidEnd to Color.Black,
                            midStop to Color.Black.copy(alpha = 0.22f),
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            Crossfade(
                targetState = artworkUrl,
                animationSpec = tween(650),
                label = "coverCrossfade"
            ) { url ->
                AsyncImage(
                    model = url,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun AuraGlassActionCircle(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .auraClickable(pressedScale = 0.86f, onClick = onClick)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Barra luminosa con degradado multi-parada (blanco → color pastel → acento) y cabezal con halo.
 * - Al tocarla o arrastrarla el trazo y el cabezal crecen con un resorte.
 * - [liveUpdates] = true avisa en cada movimiento (volumen); false solo avisa al soltar (progreso, evita decenas de seeks).
 * - [onValueChangeFinished] se llama al soltar o al tocar con el valor final.
 * - Modo ondulado ([wavy]) con onda que avanza en el tiempo.
 */
@Composable
fun AuraLuminousSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentStart: Color,
    accentMid: Color,
    accentEnd: Color,
    luminousGradient: Boolean = true,
    wavy: Boolean = false,
    modifier: Modifier = Modifier,
    liveUpdates: Boolean = true,
    onValueChangeFinished: ((Float) -> Unit)? = null,
    animated: Boolean = true
) {
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var committed by remember { mutableStateOf<Float?>(null) }
    var active by remember { mutableStateOf(false) }

    // tras soltar, se mantiene el valor elegido un instante hasta que el reproductor lo alcanza (evita el salto atrás)
    LaunchedEffect(committed) {
        if (committed != null) {
            delay(450)
            committed = null
        }
    }

    val grow by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "sliderGrow"
    )
    val wavePhase = if (wavy && animated) {
        rememberInfiniteTransition(label = "sliderWave").animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(animation = tween(durationMillis = 1500, easing = LinearEasing)),
            label = "sliderWavePhase"
        )
    } else null

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width).coerceIn(0f, 1f)
                    if (liveUpdates) currentOnChange(f)
                    currentOnFinished?.invoke(f)
                    committed = f
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        active = true
                        val f = (offset.x / size.width).coerceIn(0f, 1f)
                        dragFraction = f
                        if (liveUpdates) currentOnChange(f)
                    },
                    onDragEnd = {
                        val f = dragFraction
                        if (f != null) {
                            currentOnFinished?.invoke(f)
                            committed = f
                        }
                        dragFraction = null
                        active = false
                    },
                    onDragCancel = {
                        dragFraction = null
                        active = false
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val f = (change.position.x / size.width).coerceIn(0f, 1f)
                        dragFraction = f
                        if (liveUpdates) currentOnChange(f)
                    }
                )
            }
    ) {
        val shown = (dragFraction ?: committed ?: value).coerceIn(0f, 1f)
        val cy = size.height / 2f
        val trackHeight = (4.dp + 3.dp * grow).toPx()
        val activeWidth = size.width * shown

        // Pista inactiva translúcida
        drawRoundRect(
            color = Color.White.copy(alpha = 0.24f),
            topLeft = Offset(0f, cy - trackHeight / 2f),
            size = Size(size.width, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
        )

        val activeBrush = if (luminousGradient) {
            Brush.horizontalGradient(
                colors = listOf(accentStart, accentMid, accentEnd, Color.White),
                startX = 0f,
                endX = activeWidth.coerceAtLeast(1f)
            )
        } else {
            Brush.horizontalGradient(listOf(Color.White, Color.White))
        }

        val amplitude = 3.2.dp.toPx()
        val phase = wavePhase?.value ?: 0f
        fun waveY(x: Float): Float {
            val taper = (x / 24.dp.toPx()).coerceIn(0f, 1f)
            return cy + sin(x * 0.07f - phase) * amplitude * taper
        }

        var headY = cy
        if (wavy && activeWidth > 12f) {
            val path = Path()
            val step = 4f
            var x = 0f
            path.moveTo(0f, waveY(0f))
            while (x <= activeWidth) {
                path.lineTo(x, waveY(x))
                x += step
            }
            headY = waveY(activeWidth)
            drawPath(
                path = path,
                brush = activeBrush,
                style = Stroke(width = trackHeight, cap = StrokeCap.Round)
            )
        } else if (activeWidth > 0f) {
            drawRoundRect(
                brush = activeBrush,
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(activeWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
        }

        // Halo y punto luminoso del cabezal (crecen al tocar)
        drawCircle(
            color = accentMid.copy(alpha = 0.42f),
            radius = (10.dp + 5.dp * grow).toPx(),
            center = Offset(activeWidth, headY)
        )
        drawCircle(
            color = Color.White,
            radius = (6.dp + 2.5.dp * grow).toPx(),
            center = Offset(activeWidth, headY)
        )
    }
}
