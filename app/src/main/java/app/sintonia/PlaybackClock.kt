package app.sintonia

/**
 * Calcula la posición actual de la pista entre los avisos de la web, que solo llegan de vez
 * en cuando. [now] devuelve milisegundos de un reloj que nunca retrocede.
 */
class PlaybackClock(private val now: () -> Long) {
    private var anchorPosition: Long? = null
    private var anchorTime = 0L
    private var running = false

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
        durationMs = durationSeconds.toMillis()?.takeIf { it > 0L }
        rate = playbackRate.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
        moveTo(positionSeconds.toMillis())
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
     * Olvida la posición al cambiar de pista, salvo que acabe de llegar: la web puede
     * enviar la posición de la pista nueva justo antes que su título.
     */
    fun onTrackChanged() {
        if (now() - anchorTime > FRESH_MS) clear()
    }

    fun clear() {
        anchorPosition = null
        durationMs = null
        rate = 1.0
    }

    private fun moveTo(position: Long?) {
        anchorPosition = position
        anchorTime = now()
    }

    private fun Double.toMillis(): Long? = if (isFinite()) (this * 1000).toLong() else null

    private companion object {
        const val FRESH_MS = 1_000L
    }
}
