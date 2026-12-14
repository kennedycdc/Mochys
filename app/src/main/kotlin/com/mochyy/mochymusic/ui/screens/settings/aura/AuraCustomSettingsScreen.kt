package com.mochyy.mochymusic.ui.screens.settings.aura

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.ui.player.aura.AuraBackdropMode
import com.mochyy.mochymusic.ui.player.aura.AuraCustomState
import com.mochyy.mochymusic.ui.player.aura.AuraLyricsMode
import com.mochyy.mochymusic.ui.player.aura.AuraPalette
import com.mochyy.mochymusic.ui.player.aura.AuraThemeRegistry
import com.mochyy.mochymusic.ui.player.aura.auraClickable
import com.mochyy.mochymusic.ui.player.aura.rememberAuraPalette

@Composable
fun AuraCustomSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    state: AuraCustomState = AuraThemeRegistry.state
) {
    val palette = rememberAuraPalette(state)
    val base = if (state.pureBlackAmoled) Color.Black else Color(0xFF0E0E12)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(base)
            .background(
                Brush.verticalGradient(
                    0.0f to palette.primary.copy(alpha = if (state.pureBlackAmoled) 0.10f else 0.30f),
                    0.45f to Color.Transparent
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .auraClickable(pressedScale = 0.86f, onClick = onBack)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
                Text(
                    text = "Ajustes de Aura",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Restablecer",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .auraClickable(pressedScale = 0.93f) { state.resetToDefaults() }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            SectionLabel("RENDIMIENTO")
            ChipRow(
                palette = palette,
                options = listOf("Ahorro", "Equilibrado", "Ultra"),
                selectedIndex = when {
                    !state.highRefreshRate120Hz -> 0
                    state.blurStrengthDp >= 46 -> 2
                    else -> 1
                },
                onSelect = { i -> state.applyPerformancePreset(listOf("saver", "balanced", "ultra")[i]) }
            )
            HintText("Ahorro apaga las animaciones continuas (fondo en movimiento y ondas) para gastar menos batería.")

            SectionLabel("FONDO")
            ChipRow(
                palette = palette,
                options = listOf("Mesh animado", "Portada", "AMOLED"),
                selectedIndex = state.backdropMode.ordinal,
                onSelect = { i -> state.backdropMode = AuraBackdropMode.values()[i] }
            )
            SliderCard(
                palette = palette,
                title = "Intensidad del brillo",
                valueText = "${(state.meshGlowIntensity * 100).toInt()}%",
                value = state.meshGlowIntensity,
                range = 0f..1f,
                onChange = { state.meshGlowIntensity = it }
            )
            SliderCard(
                palette = palette,
                title = "Disolución de la portada",
                valueText = "${(state.coverFadeStrength * 100).toInt()}%",
                value = state.coverFadeStrength,
                range = 0.4f..1f,
                onChange = { state.coverFadeStrength = it }
            )
            ToggleCard(
                palette = palette,
                title = "Modo negro puro AMOLED",
                subtitle = "Ideal para ahorrar batería en pantallas OLED",
                checked = state.pureBlackAmoled,
                onCheckedChange = { state.pureBlackAmoled = it }
            )

            SectionLabel("REPRODUCTOR")
            ToggleCard(
                palette = palette,
                title = "Ocultar controles superiores solos",
                subtitle = "Oculta \"Mochy • Aura\" y los botones de arriba mientras suena la música",
                checked = state.autoHideChromeEnabled,
                onCheckedChange = { state.autoHideChromeEnabled = it }
            )
            if (state.autoHideChromeEnabled) {
                SliderCard(
                    palette = palette,
                    title = "Tiempo antes de ocultarse",
                    valueText = "${"%.1f".format(state.autoHideDelayMs / 1000f)} s",
                    value = state.autoHideDelayMs / 1000f,
                    range = 2f..8f,
                    onChange = { state.autoHideDelayMs = (it * 10f).toInt() * 100 }
                )
            }
            ToggleCard(
                palette = palette,
                title = "Barras con degradado luminoso",
                subtitle = "Degradado de varios colores en progreso y volumen",
                checked = state.luminousGradientBars,
                onCheckedChange = { state.luminousGradientBars = it }
            )
            ToggleCard(
                palette = palette,
                title = "Barra de progreso ondulada",
                subtitle = "Onda que avanza mientras suena la música",
                checked = state.wavySeekbarEnabled,
                onCheckedChange = { state.wavySeekbarEnabled = it }
            )
            ToggleCard(
                palette = palette,
                title = "Barra de volumen",
                subtitle = "Muestra el control de volumen bajo los botones",
                checked = state.showVolumeSlider,
                onCheckedChange = { state.showVolumeSlider = it }
            )
            ToggleCard(
                palette = palette,
                title = "Títulos largos con desplazamiento",
                subtitle = "Desliza el texto en vez de cortarlo con \"...\"",
                checked = state.marqueeTitleScroll,
                onCheckedChange = { state.marqueeTitleScroll = it }
            )
            ToggleCard(
                palette = palette,
                title = "Degradado y ondas en el mini-reproductor",
                subtitle = "Color de la portada y onda luminosa en la cápsula inferior",
                checked = state.miniPlayerWaveformEnabled,
                onCheckedChange = {
                    state.miniPlayerWaveformEnabled = it
                    state.miniPlayerGradientEnabled = it
                }
            )

            SectionLabel("LETRAS")
            ChipRow(
                palette = palette,
                options = listOf("Apple", "Suave", "Limpio"),
                selectedIndex = state.lyricsMode.ordinal,
                onSelect = { i -> state.lyricsMode = AuraLyricsMode.values()[i] }
            )
            HintText("Apple: desenfoque y tamaño según la distancia. Suave: solo atenúa. Limpio: todas las líneas iguales.")
            ToggleCard(
                palette = palette,
                title = "Desenfoque progresivo",
                subtitle = "Difumina los versos lejanos (solo en el estilo Apple)",
                checked = state.lyricsProgressiveBlur,
                onCheckedChange = { state.lyricsProgressiveBlur = it }
            )
            ToggleCard(
                palette = palette,
                title = "Mostrar traducción",
                subtitle = "Debajo de cada verso, si hay traducción disponible",
                checked = state.showInlineTranslation,
                onCheckedChange = { state.showInlineTranslation = it }
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp)
    )
}

@Composable
private fun HintText(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 12.sp,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun ChipRow(
    palette: AuraPalette,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) palette.primary.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.08f),
                animationSpec = tween(240),
                label = "chipBg"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) Color(0xFF14080E) else Color.White.copy(alpha = 0.85f),
                animationSpec = tween(240),
                label = "chipText"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .auraClickable(pressedScale = 0.94f) { onSelect(index) }
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SliderCard(
    palette: AuraPalette,
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(text = valueText, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = palette.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.18f)
            )
        )
    }
}

@Composable
private fun ToggleCard(
    palette: AuraPalette,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .auraClickable(pressedScale = 0.985f) { onCheckedChange(!checked) }
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.primary,
                uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
