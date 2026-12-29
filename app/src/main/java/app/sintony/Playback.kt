package app.sintony

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.MediaSession
import kotlin.math.abs
import android.media.session.MediaSession as SystemMediaSession

/**
 * Une el audio de la web con Android: controles del sistema, foco de audio, auriculares
 * y servicio en segundo plano. Todo se ejecuta en el hilo principal.
 */
class Playback(
    private val context: Context,
    private val session: GeckoSession,
    private val sendToPage: (String) -> Unit,
) : MediaSession.Delegate {

    private val main = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(AudioManager::class.java)
    private val wakeLock = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sintony:playback")
        .apply { setReferenceCounted(false) }

    private var web: MediaSession? = null
    private var metadata: MediaSession.Metadata? = null
    private var artwork: Bitmap? = null
    private val clock = PlaybackClock(SystemClock::elapsedRealtime)
    private var features = 0L
    private var shuffle: Boolean? = null
    private var repeat: MobileUi.Repeat? = null
    private var hasFocus = false
    private var resumeOnFocus = false
    private var listeningForNoise = false
    private var pauseRequested = false
    private var trackNumber = 0

    var isPlaying = false
        private set

    val title: String? get() = metadata?.title
    val artist: String? get() = metadata?.artist
    val cover: Bitmap? get() = artwork
    val canSkipNext get() = has(MediaSession.Feature.NEXT_TRACK)
    val canSkipPrevious get() = has(MediaSession.Feature.PREVIOUS_TRACK)
    val token: SystemMediaSession.Token get() = controls.sessionToken

    /** Lo asigna el servicio mientras está vivo para refrescar su notificación. */
    var service: PlaybackService? = null

    private val controls = SystemMediaSession(context, "Sintony").apply {
        setCallback(object : SystemMediaSession.Callback() {
            override fun onPlay() = play()
            override fun onPause() = pause()
            override fun onStop() = pause()
            override fun onSkipToNext() = next()
            override fun onSkipToPrevious() = previous()
            override fun onCustomAction(action: String, extras: Bundle?) {
                if (action == MobileUi.SHUFFLE || action == MobileUi.REPEAT) {
                    order(if (action == MobileUi.SHUFFLE) "aleatorio" else "bucle")
                    sendToPage(action)
                }
            }
            override fun onSeekTo(pos: Long) {
                log("orden", "tipo" to "mover", "posicion_ms" to pos)
                web?.seekTo(pos / 1000.0, false)
                clock.seekTo(pos)
                publish()
            }
        })
        setSessionActivity(openApp(context))
    }

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
        )
        .setOnAudioFocusChangeListener(::onFocusChange, main)
        .build()

    private val noiseReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            log("auriculares desconectados")
            pause()
        }
    }

    private val shutDown = Runnable {
        log("se cierra por inactividad")
        reset()
    }
    private val letSleep = Runnable {
        log("la siguiente pista no llega")
        sleep()
    }

    fun play() {
        order("reproducir")
        web?.play()
    }

    fun pause() {
        order("pausar")
        resumeOnFocus = false
        pauseRequested = true
        web?.pause()
    }

    fun next() {
        order("siguiente")
        web?.nextTrack()
    }

    fun previous() {
        order("anterior")
        web?.previousTrack()
    }

    /** La API multimedia de la web no incluye estos modos: los comunica la extensión. */
    fun setModes(shuffle: Boolean?, repeat: MobileUi.Repeat?) {
        if (shuffle == this.shuffle && repeat == this.repeat) return
        this.shuffle = shuffle
        this.repeat = repeat
        if (web != null) publish()
    }

    /** Libera todo; se usa al terminar y si el motor se cierra inesperadamente. */
    fun reset() {
        main.removeCallbacks(shutDown)
        markStopped()
        sleep()
        abandonFocus()
        web = null
        metadata = null
        artwork = null
        clock.clear()
        features = 0L
        controls.isActive = false
        context.stopService(Intent(context, PlaybackService::class.java))
    }

    override fun onActivated(session: GeckoSession, mediaSession: MediaSession) {
        log("sesión multimedia activada")
        main.removeCallbacks(shutDown)
        web = mediaSession
        controls.isActive = true
    }

    override fun onDeactivated(session: GeckoSession, mediaSession: MediaSession) {
        log("sesión multimedia desactivada")
        markStopped()
        publish()
        // La web puede desactivar la sesión un instante entre dos pistas.
        main.postDelayed(shutDown, SHUTDOWN_DELAY_MS)
    }

    override fun onMetadata(
        session: GeckoSession,
        mediaSession: MediaSession,
        meta: MediaSession.Metadata,
    ) {
        val previous = metadata
        if (previous?.title != meta.title || previous?.artist != meta.artist) {
            clock.onTrackChanged()
            logTrack(meta)
        }
        metadata = meta
        artwork = null
        publish()
        meta.artwork?.getBitmap(ARTWORK_SIZE)?.accept(
            { bitmap ->
                // Descarta portadas que llegan cuando ya suena otra cosa.
                if (metadata === meta) {
                    artwork = bitmap
                    publish()
                }
            },
            { error -> Log.w(TAG, "No se pudo cargar la portada", error) },
        )
    }

    override fun onFeatures(session: GeckoSession, mediaSession: MediaSession, features: Long) {
        this.features = features
        publish()
    }

    override fun onPositionState(
        session: GeckoSession,
        mediaSession: MediaSession,
        state: MediaSession.PositionState,
    ) {
        val expected = clock.positionMs
        val duration = clock.durationMs
        clock.update(state.position, state.duration, state.playbackRate)
        logJump(expected, duration)
        publish()
    }

    override fun onPlay(session: GeckoSession, mediaSession: MediaSession) {
        main.removeCallbacks(shutDown)
        web = mediaSession
        if (!gainFocus()) {
            log("Android no concede el audio")
            mediaSession.pause()
            return
        }
        log("suena", "posicion_ms" to clock.positionMs)
        isPlaying = true
        pauseRequested = false
        clock.setRunning(true)
        resumeOnFocus = false
        controls.isActive = true
        main.removeCallbacks(letSleep)
        this.session.setPriorityHint(GeckoSession.PRIORITY_HIGH)
        wakeLock.acquire(WAKE_LOCK_LIMIT_MS)
        listenForNoise(true)
        sendToPage(MobileUi.SYNC)
        startService()
        publish()
    }

    override fun onPause(session: GeckoSession, mediaSession: MediaSession) {
        log("en pausa", "pedida" to pauseRequested, "posicion_ms" to clock.positionMs)
        markStopped()
        publish()
    }

    override fun onStop(session: GeckoSession, mediaSession: MediaSession) {
        log("parada", "pedida" to pauseRequested)
        markStopped()
        publish()
    }

    private fun markStopped() {
        val wasPlaying = isPlaying
        isPlaying = false
        clock.setRunning(false)
        listenForNoise(false)
        if (pauseRequested) sleep() else if (wasPlaying) stayAwakeForNextTrack()
    }

    /**
     * Entre dos canciones, y sobre todo con un anuncio bloqueado, la web pasa unos segundos sin
     * sonar. Con la pantalla apagada, el móvil se dormía justo entonces y la lista tardaba hasta
     * un minuto en seguir.
     */
    private fun stayAwakeForNextTrack() {
        log("se mantiene despierto hasta la siguiente pista")
        wakeLock.acquire(GAP_LIMIT_MS)
        main.removeCallbacks(letSleep)
        main.postDelayed(letSleep, GAP_LIMIT_MS)
    }

    private fun sleep() {
        main.removeCallbacks(letSleep)
        session.setPriorityHint(GeckoSession.PRIORITY_DEFAULT)
        if (wakeLock.isHeld) {
            log("el móvil ya puede dormirse")
            wakeLock.release()
        }
    }

    private fun startService() {
        if (service != null) return
        try {
            context.startForegroundService(Intent(context, PlaybackService::class.java))
        } catch (e: IllegalStateException) {
            // Android lo impide si la app llevaba tiempo en segundo plano.
            Log.w(TAG, "No se pudo iniciar el servicio de reproducción", e)
            log("Android impide el servicio en segundo plano")
        }
    }

    private fun gainFocus(): Boolean {
        if (!hasFocus) {
            hasFocus =
                audio.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        return hasFocus
    }

    private fun abandonFocus() {
        audio.abandonAudioFocusRequest(focusRequest)
        hasFocus = false
        resumeOnFocus = false
    }

    private fun onFocusChange(change: Int) {
        log(
            "cambio de audio",
            "tipo" to when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> "recuperado"
                AudioManager.AUDIOFOCUS_LOSS -> "perdido"
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> "perdido_un_momento"
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> "volumen_bajo"
                else -> change
            },
        )
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasFocus = true
                if (resumeOnFocus) play()
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                pause()
                abandonFocus()
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                val wasPlaying = isPlaying
                pause()
                hasFocus = false
                resumeOnFocus = wasPlaying
            }
            // Con LOSS_TRANSIENT_CAN_DUCK, Android baja el volumen por su cuenta.
        }
    }

    private fun listenForNoise(listen: Boolean) {
        if (listen == listeningForNoise) return
        listeningForNoise = listen
        if (listen) {
            // Es una emisión del sistema: no hace falta exponer el receptor.
            context.registerReceiver(
                noiseReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            )
        } else {
            context.unregisterReceiver(noiseReceiver)
        }
    }

    private fun log(text: String, vararg fields: Pair<String, Any?>) =
        EventLog.add("audio", text, *fields)

    private fun order(type: String) = log("orden", "tipo" to type)

    private fun logTrack(meta: MediaSession.Metadata) {
        trackNumber++
        val titles = EventLog.enabled && EventLog.includeTitles
        log(
            "pista",
            "numero" to trackNumber,
            "titulo" to if (titles) LogFormat.freeText(meta.title) else null,
            "artista" to if (titles) LogFormat.freeText(meta.artist) else null,
        )
        EventLog.addPhoneState()
    }

    /** La web avisa a menudo de la posición: solo interesa si no es la que tocaba. */
    private fun logJump(expected: Long?, duration: Long?) {
        val position = clock.positionMs ?: return
        val jumped = expected == null || abs(position - expected) > JUMP_MS
        if (!jumped && duration == clock.durationMs) return
        log(
            "posición",
            "posicion_ms" to position,
            "esperada_ms" to expected,
            "duracion_ms" to clock.durationMs,
        )
    }

    private fun publish() {
        controls.setPlaybackState(playbackState())
        controls.setMetadata(systemMetadata())
        service?.refresh()
    }

    private fun playbackState(): PlaybackState {
        var actions = PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE
        if (canSkipNext) actions = actions or PlaybackState.ACTION_SKIP_TO_NEXT
        if (canSkipPrevious) actions = actions or PlaybackState.ACTION_SKIP_TO_PREVIOUS
        if (has(MediaSession.Feature.SEEK_TO)) actions = actions or PlaybackState.ACTION_SEEK_TO

        val state = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val builder = PlaybackState.Builder()
        shuffle?.let { on ->
            builder.addCustomAction(
                MobileUi.SHUFFLE,
                if (on) "Aleatorio activado" else "Aleatorio desactivado",
                if (on) R.drawable.ic_shuffle_on else R.drawable.ic_shuffle,
            )
        }
        repeat?.let { mode ->
            val (label, icon) = when (mode) {
                MobileUi.Repeat.OFF -> "Bucle desactivado" to R.drawable.ic_repeat
                MobileUi.Repeat.ALL -> "Repetir todo" to R.drawable.ic_repeat_on
                MobileUi.Repeat.ONE -> "Repetir canción" to R.drawable.ic_repeat_one
            }
            builder.addCustomAction(MobileUi.REPEAT, label, icon)
        }
        return builder
            .setActions(actions)
            .setState(
                state,
                clock.positionMs ?: PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                if (isPlaying) clock.rate.toFloat() else 0f,
            )
            .build()
    }

    private fun systemMetadata(): MediaMetadata =
        MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, metadata?.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, metadata?.artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, metadata?.album)
            .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, clock.durationMs ?: -1L)
            .build()

    private fun has(feature: Long) = features and feature != 0L

    companion object {
        private const val TAG = "Sintony"
        private const val ARTWORK_SIZE = 512
        private const val SHUTDOWN_DELAY_MS = 30_000L
        private const val GAP_LIMIT_MS = 60_000L
        private const val JUMP_MS = 2_000L

        /** Tope de seguridad; se renueva cada vez que empieza a sonar algo. */
        private const val WAKE_LOCK_LIMIT_MS = 4 * 60 * 60 * 1000L

        fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
