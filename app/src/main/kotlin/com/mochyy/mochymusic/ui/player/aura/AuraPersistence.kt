package com.mochyy.mochymusic.ui.player.aura

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

/**
 * Guarda los ajustes de Aura en el teléfono para que no se pierdan al cerrar la app.
 * Usa SharedPreferences (un archivo pequeño "aura_custom"), no toca la base de datos de Mochy.
 */
object AuraPersistence {
    private const val FILE = "aura_custom"
    private var loaded = false

    private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: fallback

    fun load(context: Context, s: AuraCustomState = AuraThemeRegistry.state) {
        if (loaded) return
        loaded = true
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        s.autoHideChromeEnabled = p.getBoolean("autoHide", s.autoHideChromeEnabled)
        s.autoHideDelayMs = p.getInt("autoHideDelay", s.autoHideDelayMs).coerceIn(1500, 12000)
        s.backdropMode = enumOr<AuraBackdropMode>(p.getString("backdrop", null), s.backdropMode)
        s.coverFadeStrength = p.getFloat("coverFade", s.coverFadeStrength)
        s.meshGlowIntensity = p.getFloat("meshGlow", s.meshGlowIntensity)
        s.pureBlackAmoled = p.getBoolean("amoled", s.pureBlackAmoled)
        s.luminousGradientBars = p.getBoolean("luminous", s.luminousGradientBars)
        s.wavySeekbarEnabled = p.getBoolean("wavy", s.wavySeekbarEnabled)
        s.showVolumeSlider = p.getBoolean("volume", s.showVolumeSlider)
        s.miniPlayerGradientEnabled = p.getBoolean("miniGradient", s.miniPlayerGradientEnabled)
        s.miniPlayerWaveformEnabled = p.getBoolean("miniWave", s.miniPlayerWaveformEnabled)
        s.liquidGlassEnabled = p.getBoolean("glass", s.liquidGlassEnabled)
        s.blurStrengthDp = p.getInt("blur", s.blurStrengthDp)
        s.highRefreshRate120Hz = p.getBoolean("hz120", s.highRefreshRate120Hz)
        s.thumbnailCornerRadiusDp = p.getInt("corners", s.thumbnailCornerRadiusDp)
        s.lyricsMode = enumOr<AuraLyricsMode>(p.getString("lyricsMode", null), s.lyricsMode)
        s.lyricsProgressiveBlur = p.getBoolean("lyricsBlur", s.lyricsProgressiveBlur)
        s.showInlineTranslation = p.getBoolean("translation", s.showInlineTranslation)
        s.marqueeTitleScroll = p.getBoolean("marquee", s.marqueeTitleScroll)
        s.lyricsOffsetMs = p.getInt("lyricsOffset", s.lyricsOffsetMs)
    }

    fun save(context: Context, s: AuraCustomState = AuraThemeRegistry.state) {
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putBoolean("autoHide", s.autoHideChromeEnabled)
            .putInt("autoHideDelay", s.autoHideDelayMs)
            .putString("backdrop", s.backdropMode.name)
            .putFloat("coverFade", s.coverFadeStrength)
            .putFloat("meshGlow", s.meshGlowIntensity)
            .putBoolean("amoled", s.pureBlackAmoled)
            .putBoolean("luminous", s.luminousGradientBars)
            .putBoolean("wavy", s.wavySeekbarEnabled)
            .putBoolean("volume", s.showVolumeSlider)
            .putBoolean("miniGradient", s.miniPlayerGradientEnabled)
            .putBoolean("miniWave", s.miniPlayerWaveformEnabled)
            .putBoolean("glass", s.liquidGlassEnabled)
            .putInt("blur", s.blurStrengthDp)
            .putBoolean("hz120", s.highRefreshRate120Hz)
            .putInt("corners", s.thumbnailCornerRadiusDp)
            .putString("lyricsMode", s.lyricsMode.name)
            .putBoolean("lyricsBlur", s.lyricsProgressiveBlur)
            .putBoolean("translation", s.showInlineTranslation)
            .putBoolean("marquee", s.marqueeTitleScroll)
            .putInt("lyricsOffset", s.lyricsOffsetMs)
            .apply()
    }
}

/** Carga los ajustes una vez y los guarda solos poco después de cada cambio. */
@Composable
fun AuraPersistEffect(state: AuraCustomState = AuraThemeRegistry.state) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        AuraPersistence.load(context, state)
        snapshotFlow {
            listOf<Any>(
                state.autoHideChromeEnabled, state.autoHideDelayMs, state.backdropMode, state.coverFadeStrength,
                state.meshGlowIntensity, state.pureBlackAmoled, state.luminousGradientBars,
                state.wavySeekbarEnabled, state.showVolumeSlider, state.miniPlayerGradientEnabled,
                state.miniPlayerWaveformEnabled, state.liquidGlassEnabled, state.blurStrengthDp,
                state.highRefreshRate120Hz, state.thumbnailCornerRadiusDp, state.lyricsMode,
                state.lyricsProgressiveBlur, state.showInlineTranslation, state.marqueeTitleScroll,
                state.lyricsOffsetMs,
            )
        }.drop(1).collectLatest {
            // espera un momento por si sigues moviendo un control, y guarda solo el último valor
            delay(400)
            AuraPersistence.save(context, state)
        }
    }
}
