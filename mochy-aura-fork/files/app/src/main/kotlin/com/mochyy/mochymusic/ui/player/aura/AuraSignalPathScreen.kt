package com.mochyy.mochymusic.ui.player.aura

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * Ruta de la señal: cada etapa (fuente → decodificador → mezclador → sonido 3D → salida) aparece en cascada,
 * un pulso de luz recorre la cadena y el sello de calidad respira. Los textos vienen del formato real del audio.
 */
@Composable
fun AuraSignalPathScreen(
    trackTitle: String,
    artistName: String,
    artworkUrl: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    state: AuraCustomState = AuraThemeRegistry.state
) {
    val telemetry = state.signalTelemetry
    val palette = rememberAuraPalette(state)
    val stages = listOf(
        "FUENTE" to telemetry.sourceFormat,
        "DECODIFICADOR" to telemetry.decoderName,
        "MEZCLADOR" to telemetry.mixerSummary,
        "SONIDO 3D" to telemetry.spatialAudioLabel,
        "SALIDA" to telemetry.outputRouteLabel
    )
    val lastIndex = stages.lastIndex

    // pulso de luz que baja por la cadena (0 .. cantidad de etapas); se lee solo al dibujar
    val pulse: State<Float>? = if (animated) {
        rememberInfiniteTransition(label = "signalPulse").animateFloat(
            initialValue = 0f,
            targetValue = stages.size.toFloat(),
            animationSpec = infiniteRepeatable(animation = tween(durationMillis = 3200, easing = LinearEasing)),
            label = "signalPulseValue"
        )
    } else null

    // el sello de calidad respira
    val breath: State<Float>? = if (animated) {
        rememberInfiniteTransition(label = "signalBreath").animateFloat(
            initialValue = 0.10f,
            targetValue = 0.26f,
            animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "signalBreathValue"
        )
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to palette.primary.copy(alpha = 0.65f),
                    0.5f to palette.deep.copy(alpha = 0.94f),
                    1.0f to Color(0xFF0A0A0E)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = trackTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ruta de la señal",
                            style = palette.auraTextStyle(alpha = 1f, soft = false),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$trackTitle · $artistName",
                            style = palette.auraTextStyle(alpha = 0.85f, soft = true),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .auraClickable(pressedScale = 0.86f, onClick = onDismiss)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            // Tarjeta translúcida de cadena de señal
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(0.9.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(26.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "Lo que llega a tus oídos, en vivo",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                stages.forEachIndexed { idx, (label, detail) ->
                    // entrada en cascada: cada etapa llega un poco después de la anterior
                    val appear = remember { Animatable(0f) }
                    LaunchedEffect(Unit) {
                        delay(140L + idx * 90L)
                        appear.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
                    }
                    val isEdge = idx == 0 || idx == lastIndex

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = appear.value
                                translationY = (1f - appear.value) * 18.dp.toPx()
                            },
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            // punto de la etapa: se ilumina cuando el pulso pasa por él
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .drawBehind {
                                        val p = pulse?.value ?: -10f
                                        val near = (1f - abs(p - (idx + 0.5f)) * 1.6f).coerceIn(0f, 1f)
                                        if (near > 0f) {
                                            drawCircle(
                                                color = palette.secondary.copy(alpha = 0.55f * near),
                                                radius = size.minDimension * (0.55f + 0.9f * near),
                                                center = Offset(size.width / 2f, size.height / 2f)
                                            )
                                        }
                                        drawCircle(
                                            color = if (isEdge) Color.White else palette.secondary,
                                            radius = size.minDimension / 2f - 1.dp.toPx(),
                                            center = Offset(size.width / 2f, size.height / 2f)
                                        )
                                    }
                            )
                            if (idx < lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(34.dp)
                                        .drawBehind {
                                            val p = pulse?.value ?: -10f
                                            val near = (1f - abs(p - (idx + 1f)) * 1.3f).coerceIn(0f, 1f)
                                            drawRect(
                                                brush = Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.24f + 0.55f * near),
                                                        palette.secondary.copy(alpha = 0.24f + 0.55f * near)
                                                    )
                                                )
                                            )
                                        }
                                )
                            }
                        }
                        Column {
                            Text(
                                text = label,
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = detail,
                                style = palette.auraTextStyle(alpha = 1f, soft = false),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Sello de calidad (respira suavemente)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .drawBehind {
                        drawRect(color = palette.primary.copy(alpha = breath?.value ?: 0.16f))
                    }
                    .border(0.8.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (telemetry.isLossless) "Calidad Lossless · sin pérdidas" else "Audio procesado · en vivo",
                    style = palette.auraTextStyle(alpha = 1f, soft = false),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
