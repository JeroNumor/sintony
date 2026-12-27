package app.sintony

/**
 * Calcula la posición actual de la pista entre los avisos de la web, que solo llegan de vez
 * en cuando. [now] devuelve milisegundos de un reloj que nunca retrocede.
 */
class PlaybackClock(private val now: () -> Long) {
    private var anchorPosition: Long? = null
    private var anchorTime = 0L
    private var running = false

    /** Cuándo empezó a llegar la posición de una pista nueva, quizá antes que su título. */
    private var startedAt: Long? = null

    var durationMs: Long? = null
        private set

    var rate = 1.0
        private set

    val positionMs: Long?
        get() {
            val start = anchorPosition ?: return null
            val elapsed = if (running) ((now() - anchorTime) * rate).toLong() else 0L
            val position = (start + elapsed).coerceAtLeast(0L)
            return durationMs?.let { position.coerceAtMost(it) } ?: position
        }

    fun update(positionSeconds: Double, durationSeconds: Double, playbackRate: Double) {
        val duration = durationSeconds.toMillis()?.takeIf { it > 0L }
        val position = positionSeconds.toMillis()
        if (startsTrack(position, duration)) startedAt = now()
        durationMs = duration
        rate = playbackRate.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
        moveTo(position)
    }

    fun seekTo(positionMs: Long) = moveTo(positionMs)

    fun setRunning(value: Boolean) {
        if (value == running) return
        // Fija la posición alcanzada antes de cambiar de estado.
        val reached = positionMs
        running = value
        moveTo(reached)
    }

    /**
     * Olvida la posición al cambiar de pista, salvo que ya sea la de la nueva: la web suele
     * enviarla antes que el título, y con la pantalla apagada pasa más de un segundo entre ambos.
     */
    fun onTrackChanged() {
        val started = startedAt
        startedAt = null
        if (started != null && now() - started <= TITLE_LIMIT_MS) return
        clear()
    }

    fun clear() {
        anchorPosition = null
        durationMs = null
        rate = 1.0
        startedAt = null
    }

    /** Una pista nueva cambia la duración o hace retroceder la posición. */
    private fun startsTrack(position: Long?, duration: Long?): Boolean {
        val reached = positionMs ?: return true
        return duration != durationMs || (position != null && position < reached - JUMP_MS)
    }

    private fun moveTo(position: Long?) {
        anchorPosition = position
        anchorTime = now()
    }

    private fun Double.toMillis(): Long? = if (isFinite()) (this * 1000).toLong() else null

    private companion object {
        /** Pasado este tiempo, el salto era dentro de la misma pista. */
        const val TITLE_LIMIT_MS = 10_000L

        /** Margen para los pequeños ajustes que hace la web mientras suena. */
        const val JUMP_MS = 2_000L
    }
}
