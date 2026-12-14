package com.mochyy.mochymusic.ui.player.styles

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.graphics.ColorUtils
import com.mochyy.mochymusic.LocalArtworkColor
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.modules.skin.SheetKind
import com.mochyy.mochymusic.ui.player.streamBadgeText
import com.mochyy.mochymusic.ui.player.aura.AuraAppleLyricsScreen
import com.mochyy.mochymusic.ui.player.aura.AuraFullBleedPlayerScreen
import com.mochyy.mochymusic.ui.player.aura.AuraLyricLine
import com.mochyy.mochymusic.ui.player.aura.AuraPersistEffect
import com.mochyy.mochymusic.ui.player.aura.AuraSignalPathScreen
import com.mochyy.mochymusic.ui.player.aura.AuraThemeRegistry
import com.mochyy.mochymusic.ui.player.aura.auraBlockTouches
import com.mochyy.mochymusic.ui.player.rememberMusicVolume
import com.mochyy.mochymusic.ui.screens.settings.aura.AuraCustomSettingsScreen
import com.mochyy.mochymusic.utils.makeTimeString
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * El reproductor "Aura": conecta las pantallas de Aura (que solo dibujan) con el reproductor real de Mochy.
 * Aquí se leen la canción, el progreso, las letras y el volumen, y se envían de vuelta los toques
 * (pausa, siguiente, me gusta, cola...). Las pantallas extra (letras, ruta de la señal, ajustes de Aura)
 * se abren encima con animación y se cierran con el botón atrás.
 */
@Composable
internal fun AuraPlayerStyle(actions: StyleActions, modifier: Modifier, preview: Boolean) {
    val connection = LocalPlayerConnection.current
    val state = AuraThemeRegistry.state
    val blockTouches = if (preview) {
        // una tarjeta del selector enseña el estilo, no lo reproduce
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
    } else Modifier
    if (connection == null) {
        Box(modifier.fillMaxSize().background(Color.Black).then(blockTouches))
        return
    }

    AuraPersistEffect(state)

    val ui = connection.uiState
    val track by ui.trackInfo.collectAsState()
    val transport by ui.transportState.collectAsState()
    val queue by ui.queueState.collectAsState()
    val facts by remember(track.mediaId) { connection.streamFacts(track.mediaId) }.collectAsState(initial = null)
    val lyrics = rememberStyleLyrics(readings = !preview)
    val lines = lyrics.lines

    // colores de la portada → acentos y fondo de Aura
    val seed = LocalArtworkColor.current
    LaunchedEffect(seed) {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(seed.toArgb(), hsl)
        state.primaryAccent = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1].coerceIn(0.45f, 0.9f), 0.68f)))
        state.secondaryAccent = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1].coerceIn(0.35f, 0.8f), 0.82f)))
        state.deepAmbientColor = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1].coerceIn(0.25f, 0.6f), 0.09f)))
    }

    // formato real del audio para la "ruta de la señal" (sin inventar lo que no se sabe)
    val codecText = streamBadgeText(facts, showSampleRate = true)
    LaunchedEffect(codecText, facts) {
        val codec = facts?.codec?.uppercase().orEmpty()
        state.signalTelemetry = state.signalTelemetry.copy(
            sourceFormat = codecText ?: "Desconocido",
            decoderName = "Nativo del teléfono",
            mixerSummary = "Mezcla estándar",
            spatialAudioLabel = "No disponible",
            outputRouteLabel = "Salida del sistema",
            isLossless = codec == "FLAC" || codec == "ALAC" || codec == "WAV",
        )
    }

    // progreso y línea de letra activa, actualizados solo cuando algo cambia de verdad (no 15 veces por segundo)
    var fraction by remember { mutableFloatStateOf(0f) }
    var timeLabel by remember { mutableStateOf("0:00") }
    var totalLabel by remember { mutableStateOf("0:00") }
    var activeLine by remember { mutableIntStateOf(-1) }
    LaunchedEffect(connection, lines) {
        ui.progressState.collect { p ->
            val dur = p.duration.coerceAtLeast(1L)
            val f = (p.position.toFloat() / dur).coerceIn(0f, 1f)
            if (abs(f - fraction) > 0.002f || f == 0f) fraction = f
            val t = makeTimeString(p.position)
            if (t != timeLabel) timeLabel = t
            val total = makeTimeString(p.duration)
            if (total != totalLabel) totalLabel = total
            val at = p.position + connection.lyricsOffsetMs.value + state.lyricsOffsetMs
            val idx = lines.indexOfLast { it.time <= at }
            if (idx != activeLine) activeLine = idx
        }
    }

    // volumen del teléfono (sigue las teclas de volumen)
    val volume = rememberMusicVolume(listening = !preview)
    var volumeTouched by remember { mutableIntStateOf(0) }
    LaunchedEffect(volumeTouched) {
        if (volumeTouched > 0) {
            delay(400)
            volume.release()
        }
    }

    // se vuelve a armar al activar la traducción, para recoger las traducciones que ya hayan llegado
    val lyricLines = remember(lines, state.showInlineTranslation) {
        lines.mapIndexed { i, e ->
            AuraLyricLine(id = i, text = e.text, translation = e.translatedTextFlow.value, timeMs = e.time.toLong())
        }
    }
    // todas las animaciones continuas se apagan en las tarjetas de vista previa y en el modo ahorro
    val animated = state.highRefreshRate120Hz && !preview
    val next = queue.items.getOrNull(queue.currentIndex + 1)

    var showLyrics by remember { mutableStateOf(false) }
    var showSignal by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    BackHandler(enabled = !preview && (showLyrics || showSignal || showSettings)) {
        when {
            showSettings -> showSettings = false
            showSignal -> showSignal = false
            else -> showLyrics = false
        }
    }

    val enter = fadeIn(tween(300, easing = FastOutSlowInEasing)) +
        slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 7 }
    val exit = fadeOut(tween(220)) + slideOutVertically(tween(300, easing = FastOutSlowInEasing)) { it / 7 }

    Box(modifier.fillMaxSize().then(blockTouches)) {
        AuraFullBleedPlayerScreen(
            title = track.title,
            artist = track.artist,
            artworkUrl = track.thumbnailUrl,
            codecLabel = codecText.orEmpty(),
            currentLyricLine = lines.getOrNull(activeLine)?.text.orEmpty(),
            nextLyricLine = lines.getOrNull(activeLine + 1)?.text.orEmpty(),
            progressFraction = fraction,
            currentTimeLabel = timeLabel,
            totalTimeLabel = totalLabel,
            volumeFraction = volume.shown,
            outputDeviceLabel = "Este teléfono",
            isPlaying = transport.isPlaying,
            isLiked = track.liked,
            isLyricsExpanded = showLyrics,
            onTogglePlayPause = { connection.togglePlayPause() },
            onNextTrack = { connection.seekToNext() },
            onPreviousTrack = { connection.seekToPrevious() },
            onSeekTo = { f -> connection.player.seekTo((f.coerceIn(0f, 1f) * ui.progressState.value.duration).toLong()) },
            onVolumeChange = { f -> volume.drag(f); volumeTouched++ },
            onToggleLike = { connection.toggleLike() },
            onOpenLyrics = {
                // con letras sincronizadas se abre la pantalla estilo Apple; si no, la página de letras de Mochy
                if (lines.isNotEmpty()) showLyrics = true else actions.onLyrics?.invoke()
            },
            onOpenSignalPath = { showSignal = true },
            onOpenOutputPicker = { actions.onOpenSheet?.invoke(SheetKind.Output) },
            onOpenQueue = { actions.onQueue?.invoke() },
            onCollapsePlayer = actions.onClose,
            onShareTrack = { actions.onOpenSheet?.invoke(SheetKind.Share) },
            onOpenMoreMenu = actions.onOtherMenu,
            onOpenAuraSettings = { showSettings = true },
            animated = animated,
            state = state,
        )

        AnimatedVisibility(visible = showLyrics, enter = enter, exit = exit) {
            AuraAppleLyricsScreen(
                trackTitle = track.title,
                artistName = track.artist,
                artworkUrl = track.thumbnailUrl,
                lines = lyricLines,
                activeLineIndex = activeLine,
                nextTrackTitle = next?.title.orEmpty(),
                nextTrackArtist = next?.artist.orEmpty(),
                nextTrackArtworkUrl = next?.artworkUri?.toString(),
                onCloseLyrics = { showLyrics = false },
                modifier = Modifier.auraBlockTouches(),
                onSeekToLine = { line ->
                    // la línea suena en su tiempo menos los desfases (letras de Mochy + el de Aura)
                    val shift = connection.lyricsOffsetMs.value.toLong() + state.lyricsOffsetMs
                    connection.player.seekTo((line.timeMs - shift).coerceAtLeast(0L))
                },
                animated = animated,
                state = state,
            )
        }
        AnimatedVisibility(visible = showSignal, enter = enter, exit = exit) {
            AuraSignalPathScreen(
                trackTitle = track.title,
                artistName = track.artist,
                artworkUrl = track.thumbnailUrl,
                onDismiss = { showSignal = false },
                modifier = Modifier.auraBlockTouches(),
                animated = animated,
                state = state,
            )
        }
        AnimatedVisibility(visible = showSettings, enter = enter, exit = exit) {
            AuraCustomSettingsScreen(onBack = { showSettings = false }, modifier = Modifier.auraBlockTouches(), state = state)
        }
    }
}
