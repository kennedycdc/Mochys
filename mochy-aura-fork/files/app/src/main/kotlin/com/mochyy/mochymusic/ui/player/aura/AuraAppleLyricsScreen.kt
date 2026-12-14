package com.mochyy.mochymusic.ui.player.aura

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.math.abs
import kotlinx.coroutines.delay

data class AuraLyricLine(
    val id: Int,
    val text: String,
    val translation: String? = null,
    val isSecondaryVoice: Boolean = false,
    val adLibText: String? = null,
    val isInstrumentalDots: Boolean = false,
    /** Momento (ms) en que empieza la línea; -1 si no se conoce. Sirve para saltar a ella al tocarla. */
    val timeMs: Long = -1L
)

/**
 * Pantalla de letras estilo Apple Music para Aura:
 * - La línea activa queda a un tercio de la pantalla; las demás se encogen, se atenúan y se desenfocan según su distancia.
 * - Tocar una línea salta a ese punto de la canción.
 * - Si el usuario hace scroll con el dedo, el seguimiento se pausa y vuelve solo tras unos segundos sin tocar.
 * - Segunda voz alineada a la derecha con ad-libs en cursiva; traducción opcional; ajuste de offset en ms.
 * - Fondo mesh animado y tarjeta inferior "Siguiente canción" (solo si hay una).
 */
@Composable
fun AuraAppleLyricsScreen(
    trackTitle: String,
    artistName: String,
    artworkUrl: String?,
    lines: List<AuraLyricLine>,
    activeLineIndex: Int,
    nextTrackTitle: String,
    nextTrackArtist: String,
    nextTrackArtworkUrl: String?,
    onCloseLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    onSeekToLine: (AuraLyricLine) -> Unit = {},
    animated: Boolean = true,
    state: AuraCustomState = AuraThemeRegistry.state
) {
    val listState = rememberLazyListState()
    val palette = rememberAuraPalette(state)
    val currentSeek by rememberUpdatedState(onSeekToLine)
    var isUserScrollingManually by remember { mutableStateOf(false) }
    var firstScrollDone by remember { mutableStateOf(false) }

    // Solo un arrastre real del dedo pausa el seguimiento (el scroll automático NO cuenta, antes sí contaba y lo rompía)
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) isUserScrollingManually = true
        }
    }

    // Tras unos segundos sin tocar, vuelve a seguir la canción
    LaunchedEffect(isUserScrollingManually, listState.isScrollInProgress) {
        if (isUserScrollingManually && !listState.isScrollInProgress) {
            delay(4500)
            isUserScrollingManually = false
        }
    }

    // Lleva la línea activa a ~22% desde arriba (la primera vez sin animación para no hacer un viaje largo)
    LaunchedEffect(activeLineIndex, isUserScrollingManually) {
        if (!isUserScrollingManually && activeLineIndex in lines.indices) {
            val offset = -(listState.layoutInfo.viewportSize.height * 0.22f).toInt()
            if (!firstScrollDone) {
                listState.scrollToItem(index = activeLineIndex, scrollOffset = offset)
                firstScrollDone = true
            } else {
                listState.animateScrollToItem(index = activeLineIndex, scrollOffset = offset)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AuraMeshBackground(palette = palette, state = state, animated = animated)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cabecera compacta con miniatura, título/artista, botón traducción y cerrar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = trackTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trackTitle,
                        style = palette.auraTextStyle(alpha = 1f, soft = false),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artistName,
                        style = palette.auraTextStyle(alpha = 0.85f, soft = true),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Toggle de traducción
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .auraClickable(pressedScale = 0.86f) { state.showInlineTranslation = !state.showInlineTranslation }
                        .clip(CircleShape)
                        .background(
                            if (state.showInlineTranslation) Color.White.copy(alpha = 0.30f)
                            else Color.White.copy(alpha = 0.12f)
                        )
                        .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = "Traducir letras",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Cerrar letras
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .auraClickable(pressedScale = 0.86f) {
                            isUserScrollingManually = false
                            onCloseLyrics()
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Cerrar letras",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Sincronización (-100 ms / +100 ms; tocar el valor lo reinicia) y botón para volver a seguir la letra
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .auraClickable(pressedScale = 0.84f) { state.lyricsOffsetMs -= 100 }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "-0.1 s", tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        text = "${if (state.lyricsOffsetMs >= 0) "+" else ""}${state.lyricsOffsetMs} ms",
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .auraClickable(pressedScale = 0.94f) { state.lyricsOffsetMs = 0 }
                            .padding(horizontal = 2.dp, vertical = 4.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .auraClickable(pressedScale = 0.84f) { state.lyricsOffsetMs += 100 }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "+0.1 s", tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }

                AnimatedVisibility(
                    visible = isUserScrollingManually,
                    enter = fadeIn(tween(200)) + slideInVertically(tween(260)) { -it / 2 },
                    exit = fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it / 2 }
                ) {
                    Text(
                        text = "Seguir letra",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .auraClickable(pressedScale = 0.92f) { isUserScrollingManually = false }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Lista de versos: enfoque progresivo + máscara que difumina arriba y abajo
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.07f to Color.Black,
                                0.88f to Color.Black,
                                1.00f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    },
                contentPadding = PaddingValues(top = 24.dp, bottom = 240.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(lines, key = { _, item -> item.id }) { index, line ->
                    val distance = abs(index - activeLineIndex).coerceAtMost(5)
                    val isCurrent = index == activeLineIndex
                    val mode = state.lyricsMode
                    val useBlur = state.lyricsProgressiveBlur &&
                        mode == AuraLyricsMode.APPLE_WORD_BLUR &&
                        !isUserScrollingManually &&
                        !isCurrent

                    val blurDp by animateFloatAsState(
                        targetValue = if (useBlur) (distance * 1.2f).coerceAtMost(5f) else 0f,
                        animationSpec = tween(350),
                        label = "lyricBlur"
                    )
                    val lineAlpha by animateFloatAsState(
                        targetValue = when {
                            isCurrent -> 1.0f
                            isUserScrollingManually -> 0.82f
                            else -> (0.78f - distance * 0.12f).coerceAtLeast(0.26f)
                        },
                        animationSpec = tween(350),
                        label = "lyricAlpha"
                    )
                    val lineScale by animateFloatAsState(
                        targetValue = if (isCurrent || mode == AuraLyricsMode.MINIMAL_CLEAN || isUserScrollingManually) 1f else 0.9f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                        label = "lyricScale"
                    )
                    val align = if (line.isSecondaryVoice) TextAlign.End else TextAlign.Start

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .auraClickable(pressedScale = 0.97f) {
                                isUserScrollingManually = false
                                if (line.timeMs >= 0L) currentSeek(line)
                            }
                            .graphicsLayer {
                                alpha = lineAlpha
                                scaleX = lineScale
                                scaleY = lineScale
                                transformOrigin = TransformOrigin(if (line.isSecondaryVoice) 1f else 0f, 0.5f)
                            }
                            .then(
                                if (blurDp > 0.1f) Modifier.blur(blurDp.dp, BlurredEdgeTreatment.Unbounded)
                                else Modifier
                            ),
                        horizontalAlignment = if (line.isSecondaryVoice) Alignment.End else Alignment.Start
                    ) {
                        if (line.isInstrumentalDots) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(3) { dotIdx ->
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = if (isCurrent) 0.95f - dotIdx * 0.2f else 0.4f))
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = line.text,
                                style = palette.auraTextStyle(alpha = 1f, soft = false),
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = align
                            )
                            line.adLibText?.let { adLib ->
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = adLib,
                                    style = palette.auraTextStyle(alpha = 0.8f, soft = true),
                                    fontSize = 16.sp,
                                    fontStyle = FontStyle.Italic,
                                    textAlign = align
                                )
                            }
                            if (state.showInlineTranslation && !line.translation.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = line.translation,
                                    color = palette.secondary.copy(alpha = 0.95f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = align
                                )
                            }
                        }
                    }
                }
            }

            // Tarjeta inferior "Siguiente canción" (solo si hay una)
            AnimatedVisibility(
                visible = nextTrackTitle.isNotBlank(),
                enter = fadeIn(tween(300)) + slideInVertically(tween(360)) { it / 2 },
                exit = fadeOut(tween(200)) + slideOutVertically(tween(240)) { it / 2 }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = nextTrackArtworkUrl,
                        contentDescription = nextTrackTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Siguiente canción",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "$nextTrackTitle — $nextTrackArtist",
                            style = palette.auraTextStyle(alpha = 1f, soft = false),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
