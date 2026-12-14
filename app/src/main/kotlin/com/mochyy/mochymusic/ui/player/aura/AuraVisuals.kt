package com.mochyy.mochymusic.ui.player.aura

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.semantics.Role
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Los tres colores de la portada actual, ya animados para que el cambio de canción sea una transición suave y no un salto. */
@Immutable
data class AuraPalette(
    val primary: Color,
    val secondary: Color,
    val deep: Color,
)

@Composable
fun rememberAuraPalette(state: AuraCustomState = AuraThemeRegistry.state): AuraPalette {
    val spec = tween<Color>(durationMillis = 900, easing = FastOutSlowInEasing)
    val primary by animateColorAsState(targetValue = state.primaryAccent, animationSpec = spec, label = "auraPrimary")
    val secondary by animateColorAsState(targetValue = state.secondaryAccent, animationSpec = spec, label = "auraSecondary")
    val deep by animateColorAsState(targetValue = state.deepAmbientColor, animationSpec = spec, label = "auraDeep")
    return AuraPalette(primary = primary, secondary = secondary, deep = deep)
}

/**
 * Clic con "rebote": al presionar se encoge un poco y al soltar vuelve con un resorte.
 * Va PRIMERO en la cadena de modificadores (antes de clip/background) para que se encoja todo el botón.
 */
@Composable
fun Modifier.auraClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.92f,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "auraPress",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
}

/**
 * Una pantalla que se dibuja ENCIMA de otra no frena los toques por sí sola en Compose:
 * sin esto, tocar un hueco de las letras pulsaría el botón que hay debajo.
 */
@Composable
fun Modifier.auraBlockTouches(): Modifier = this.clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    onClick = {},
)

/**
 * Fondo "mesh" estilo Apple Music: manchas grandes de los colores de la portada que se desplazan despacio.
 * Con animaciones apagadas se queda quieto (modo ahorro). Respeta AMOLED y el modo de fondo elegido.
 */
@Composable
fun AuraMeshBackground(
    palette: AuraPalette,
    state: AuraCustomState,
    animated: Boolean,
    modifier: Modifier = Modifier,
) {
    val mode = state.backdropMode
    val phase: State<Float>? = if (animated && mode == AuraBackdropMode.APPLE_MESH) {
        rememberInfiniteTransition(label = "auraMesh").animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(animation = tween(durationMillis = 30000, easing = LinearEasing)),
            label = "auraMeshPhase",
        )
    } else null

    val amoled = state.pureBlackAmoled || mode == AuraBackdropMode.AMOLED_FADE
    val base = if (amoled) Color.Black else palette.deep
    val glow = state.meshGlowIntensity.coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = base)
        val w = size.width
        val h = size.height
        val t = phase?.value ?: 0f
        val strength = if (amoled) 0.55f else 1f

        fun blob(color: Color, cx: Float, cy: Float, radius: Float, alpha: Float) {
            val a = (alpha * strength).coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = a), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
        }

        when (mode) {
            AuraBackdropMode.COVER_DISSOLVE -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to palette.primary.copy(alpha = 0.85f * strength),
                        0.45f to palette.secondary.copy(alpha = 0.55f * strength),
                        0.75f to palette.deep.copy(alpha = 0.92f),
                        1.0f to base,
                    ),
                )
            }
            else -> {
                blob(palette.primary, w * (0.25f + 0.14f * sin(t)), h * (0.16f + 0.07f * cos(t * 0.8f)), w * 1.05f, 0.80f * (0.35f + 0.65f * glow))
                blob(palette.secondary, w * (0.82f + 0.12f * cos(t * 1.3f)), h * (0.40f + 0.09f * sin(t * 0.9f)), w * 0.95f, 0.52f * (0.35f + 0.65f * glow))
                blob(palette.primary, w * (0.18f + 0.15f * cos(t * 0.7f + 1f)), h * (0.76f + 0.05f * sin(t * 1.1f)), w * 0.9f, 0.36f * (0.35f + 0.65f * glow))
                blob(palette.secondary, w * (0.85f + 0.10f * sin(t * 0.6f + 2f)), h * (0.92f + 0.04f * cos(t)), w * 0.8f, 0.24f * (0.35f + 0.65f * glow))
                drawRect(
                    brush = Brush.verticalGradient(
                        0.40f to Color.Transparent,
                        1.00f to base.copy(alpha = 0.94f),
                    ),
                )
            }
        }
    }
}

/**
 * Degradado de texto sacado de la portada: primario -> secundario -> primario aclarado.
 * Los colores se mezclan con blanco para que el texto siempre se lea sobre el fondo oscuro.
 * `soft` = más claro (para textos secundarios pequeños). Usar como `Text(style = palette.auraTextStyle())`.
 */
fun AuraPalette.auraTextStyle(alpha: Float = 1f, soft: Boolean = false): TextStyle {
    val m = if (soft) 0.68f else 0.52f
    return TextStyle(
        brush = Brush.horizontalGradient(
            listOf(
                lerp(primary, Color.White, m),
                lerp(secondary, Color.White, (m + 0.04f).coerceAtMost(1f)),
                lerp(primary, Color.White, (m + 0.22f).coerceAtMost(1f)),
            )
        ),
        alpha = alpha,
    )
}
