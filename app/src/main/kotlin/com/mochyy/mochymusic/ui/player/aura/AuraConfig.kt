package com.mochyy.mochymusic.ui.player.aura

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class AuraBackdropMode {
    APPLE_MESH,
    COVER_DISSOLVE,
    AMOLED_FADE
}

enum class AuraLyricsMode {
    APPLE_WORD_BLUR,
    SMOOTH_LINE,
    MINIMAL_CLEAN
}

data class AuraSignalTelemetry(
    val sourceFormat: String = "FLAC · 24 bit · 96 kHz",
    val decoderName: String = "Nativo del teléfono",
    val mixerSummary: String = "EQ 10 bandas · Reverb suave",
    val spatialAudioLabel: String = "Activo · auriculares",
    val outputRouteLabel: String = "Altavoz interno · 48 kHz",
    val isLossless: Boolean = true
)

/**
 * Estado reactivo central de Aura Custom Edition para Mochy Music (com.mochyy.mochymusic).
 * Diseñado para mantener bajo consumo en pantallas 120Hz y permitir mejoras futuras modulares.
 */
@Stable
class AuraCustomState {
    // 1. Auto-hide de controles superiores ("v", "Mochy • Aura", "Compartir / •••")
    var autoHideChromeEnabled by mutableStateOf(true)
    var autoHideDelayMs by mutableIntStateOf(3200)
    var isPlayerChromeVisible by mutableStateOf(true)

    // 2. Portada Full-Bleed difuminada + Fondo Mesh
    var backdropMode by mutableStateOf(AuraBackdropMode.APPLE_MESH)
    var coverFadeStrength by mutableFloatStateOf(0.88f)
    var meshGlowIntensity by mutableFloatStateOf(0.75f)
    var pureBlackAmoled by mutableStateOf(false)

    // 3. Barras luminosas y Mini-player Waveform
    var luminousGradientBars by mutableStateOf(true)
    var wavySeekbarEnabled by mutableStateOf(false)
    var showVolumeSlider by mutableStateOf(true)
    var miniPlayerGradientEnabled by mutableStateOf(true)
    var miniPlayerWaveformEnabled by mutableStateOf(true)

    // 4. Liquid Glass y Rendimiento 120Hz
    var liquidGlassEnabled by mutableStateOf(true)
    var blurStrengthDp by mutableIntStateOf(32)
    // en la práctica: "animaciones fluidas" (fondo mesh en movimiento, ondas); el modo ahorro las apaga
    var highRefreshRate120Hz by mutableStateOf(true)
    var thumbnailCornerRadiusDp by mutableIntStateOf(24)

    // 5. Letras Apple Music + Marquee + Sincronización
    var lyricsMode by mutableStateOf(AuraLyricsMode.APPLE_WORD_BLUR)
    var lyricsProgressiveBlur by mutableStateOf(true)
    var showInlineTranslation by mutableStateOf(false)
    var marqueeTitleScroll by mutableStateOf(true)
    var lyricsOffsetMs by mutableIntStateOf(0)

    // 6. Telemetría en vivo de ruta de señal
    var signalTelemetry by mutableStateOf(AuraSignalTelemetry())

    // Colores dinámicos extraídos de la portada actual
    var primaryAccent by mutableStateOf(Color(0xFFFF7EB3))
    var secondaryAccent by mutableStateOf(Color(0xFFFFB8D9))
    var deepAmbientColor by mutableStateOf(Color(0xFF280B18))

    fun revealChromeTemporarily() {
        isPlayerChromeVisible = true
    }

    fun hideChromeForFocus() {
        if (autoHideChromeEnabled) {
            isPlayerChromeVisible = false
        }
    }

    /** Vuelve todos los ajustes visibles a sus valores de fábrica (no toca los colores de la portada). */
    fun resetToDefaults() {
        autoHideChromeEnabled = true
        autoHideDelayMs = 3200
        backdropMode = AuraBackdropMode.APPLE_MESH
        coverFadeStrength = 0.88f
        meshGlowIntensity = 0.75f
        pureBlackAmoled = false
        luminousGradientBars = true
        wavySeekbarEnabled = false
        showVolumeSlider = true
        miniPlayerGradientEnabled = true
        miniPlayerWaveformEnabled = true
        liquidGlassEnabled = true
        blurStrengthDp = 32
        highRefreshRate120Hz = true
        thumbnailCornerRadiusDp = 24
        lyricsMode = AuraLyricsMode.APPLE_WORD_BLUR
        lyricsProgressiveBlur = true
        showInlineTranslation = false
        marqueeTitleScroll = true
        lyricsOffsetMs = 0
    }

    fun applyPerformancePreset(preset: String) {
        when (preset) {
            "saver" -> {
                blurStrengthDp = 18
                lyricsProgressiveBlur = false
                liquidGlassEnabled = false
                highRefreshRate120Hz = false
            }
            "ultra" -> {
                blurStrengthDp = 46
                lyricsProgressiveBlur = true
                liquidGlassEnabled = true
                highRefreshRate120Hz = true
            }
            else -> {
                blurStrengthDp = 32
                lyricsProgressiveBlur = true
                liquidGlassEnabled = true
                highRefreshRate120Hz = true
            }
        }
    }
}

object AuraThemeRegistry {
    val state = AuraCustomState()
}
