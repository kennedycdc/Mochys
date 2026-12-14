package com.mochyy.mochymusic.ui.player.aura

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Barra superior inmersiva del reproductor ("v", píldora "Mochy • Aura", y cápsula "Compartir / •••").
 * Se oculta sola unos segundos después de empezar a sonar o al abrir las letras, y reaparece con un toque en la portada.
 * Entra y sale con resorte + escala; la píldora central muestra un ecualizador vivo mientras suena la música.
 */
@Composable
fun AuraAutoHidingTopBar(
    isPlaying: Boolean,
    isLyricsExpanded: Boolean,
    interactionTrigger: Int,
    onCollapsePlayer: () -> Unit,
    onShareTrack: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAuraSettings: () -> Unit = {},
    animated: Boolean = true,
    state: AuraCustomState = AuraThemeRegistry.state
) {
    // Ocultar automáticamente si se abren las letras o tras el tiempo configurado mientras suena música
    LaunchedEffect(isPlaying, isLyricsExpanded, interactionTrigger, state.autoHideChromeEnabled, state.autoHideDelayMs) {
        if (!state.autoHideChromeEnabled) {
            state.isPlayerChromeVisible = true
            return@LaunchedEffect
        }
        if (isLyricsExpanded) {
            state.isPlayerChromeVisible = false
            return@LaunchedEffect
        }
        state.isPlayerChromeVisible = true
        if (isPlaying) {
            delay(state.autoHideDelayMs.toLong())
            state.isPlayerChromeVisible = false
        }
    }

    AnimatedVisibility(
        visible = state.isPlayerChromeVisible,
        enter = fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
            scaleIn(initialScale = 0.94f, animationSpec = tween(320, easing = FastOutSlowInEasing)) +
            slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { -it / 2 }
            ),
        exit = fadeOut(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.96f, animationSpec = tween(320, easing = FastOutSlowInEasing)) +
            slideOutVertically(
                animationSpec = tween(320, easing = FastOutSlowInEasing),
                targetOffsetY = { -it / 2 }
            ),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Botón circular minimizar ("v")
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .auraClickable(pressedScale = 0.86f, onClick = onCollapsePlayer)
                    .clip(CircleShape)
                    .background(Color(0x42141418))
                    .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Minimizar reproductor",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Píldora central "Mochy • Aura" (abre los ajustes de Aura)
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .auraClickable(pressedScale = 0.94f) {
                        state.revealChromeTemporarily()
                        onOpenAuraSettings()
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x38141418), Color(0x52101014))
                        )
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isPlaying && animated) {
                    AuraEqBars(color = Color.White.copy(alpha = 0.92f))
                }
                Text(
                    text = "Mochy • Aura",
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp
                )
            }

            // Cápsula derecha agrupada (Compartir + Menú •••)
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(Color(0x42141418))
                    .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .auraClickable(pressedScale = 0.84f, onClick = onShareTrack)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.IosShare,
                        contentDescription = "Compartir canción",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .auraClickable(pressedScale = 0.84f, onClick = onOpenMenu)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Más opciones",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

/** Tres barritas que suben y bajan, como el ecualizador de YouTube Music. Solo se compone mientras suena. */
@Composable
private fun AuraEqBars(color: Color) {
    val transition = rememberInfiniteTransition(label = "auraEq")
    val a by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eqA"
    )
    val b by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(640, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eqB"
    )
    val c by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eqC"
    )
    Canvas(modifier = Modifier.size(width = 13.dp, height = 12.dp)) {
        val barW = 3.dp.toPx()
        val gap = (size.width - barW * 3f) / 2f
        val heights = floatArrayOf(a, b, c)
        for (i in 0..2) {
            val h = size.height * heights[i]
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}
