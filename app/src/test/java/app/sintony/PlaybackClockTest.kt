package app.sintony

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackClockTest {
    private var time = 50_000L
    private val clock = PlaybackClock { time }

    @Test
    fun `avanza mientras suena aunque no lleguen avisos`() {
        clock.setRunning(true)
        clock.update(10.0, 200.0, 1.0)
        time += 5_000
        assertEquals(15_000L, clock.positionMs)
    }

    @Test
    fun `se detiene en pausa y continua desde el mismo punto`() {
        clock.setRunning(true)
        clock.update(10.0, 200.0, 1.0)
        time += 5_000
        clock.setRunning(false)
        time += 60_000
        assertEquals(15_000L, clock.positionMs)
        clock.setRunning(true)
        time += 2_000
        assertEquals(17_000L, clock.positionMs)
    }

    @Test
    fun `repetir el estado no altera la posicion`() {
        clock.setRunning(true)
        clock.update(10.0, 200.0, 1.0)
        time += 5_000
        clock.setRunning(true)
        assertEquals(15_000L, clock.positionMs)
    }

    @Test
    fun `respeta la velocidad y no pasa del final`() {
        clock.setRunning(true)
        clock.update(10.0, 20.0, 2.0)
        time += 3_000
        assertEquals(16_000L, clock.positionMs)
        time += 60_000
        assertEquals(20_000L, clock.positionMs)
    }

    @Test
    fun `al cambiar de pista olvida la posicion anterior`() {
        clock.setRunning(true)
        clock.update(150.0, 200.0, 1.0)
        time += 30_000
        clock.onTrackChanged()
        assertNull(clock.positionMs)
        assertNull(clock.durationMs)
    }

    @Test
    fun `conserva la posicion que llega justo antes que el titulo`() {
        clock.setRunning(true)
        clock.update(0.0, 180.0, 1.0)
        time += 200
        clock.onTrackChanged()
        assertEquals(200L, clock.positionMs)
        assertEquals(180_000L, clock.durationMs)
    }

    @Test
    fun `admite emisiones sin duracion`() {
        clock.setRunning(true)
        clock.update(5.0, Double.POSITIVE_INFINITY, 1.0)
        time += 1_000
        assertNull(clock.durationMs)
        assertEquals(6_000L, clock.positionMs)
    }

    /** Suena una pista de la que ya se conoce el título. */
    private fun playKnownTrack() {
        clock.setRunning(true)
        clock.update(0.0, 200.0, 1.0)
        clock.onTrackChanged()
        time += 60_000
    }

    @Test
    fun `conserva la posicion nueva aunque el titulo tarde con la pantalla apagada`() {
        playKnownTrack()
        clock.update(0.0, 180.0, 1.0)
        time += 1_224
        clock.onTrackChanged()
        assertEquals(1_224L, clock.positionMs)
        assertEquals(180_000L, clock.durationMs)
    }

    @Test
    fun `reconoce la pista nueva aunque dure lo mismo`() {
        playKnownTrack()
        clock.update(0.0, 200.0, 1.0)
        time += 3_000
        clock.onTrackChanged()
        assertEquals(3_000L, clock.positionMs)
    }

    @Test
    fun `una pausa entre la posicion y el titulo no la pierde`() {
        playKnownTrack()
        clock.setRunning(false)
        clock.update(0.0, 180.0, 1.0)
        clock.setRunning(true)
        time += 1_500
        clock.onTrackChanged()
        assertEquals(1_500L, clock.positionMs)
    }

    @Test
    fun `un aviso reciente de la pista anterior no pasa a la nueva`() {
        playKnownTrack()
        clock.update(60.0, 200.0, 1.0)
        time += 300
        clock.onTrackChanged()
        assertNull(clock.positionMs)
        assertNull(clock.durationMs)
    }

    @Test
    fun `si el titulo llega antes se usa la posicion siguiente`() {
        playKnownTrack()
        clock.onTrackChanged()
        assertNull(clock.positionMs)
        clock.update(0.0, 180.0, 1.0)
        time += 2_000
        assertEquals(2_000L, clock.positionMs)
        // Más adelante ya no puede ser la de la pista siguiente.
        time += 60_000
        clock.onTrackChanged()
        assertNull(clock.positionMs)
    }

    @Test
    fun `un anuncio sin posicion no deja sin ella a las canciones siguientes`() {
        playKnownTrack()
        // El anuncio solo trae título.
        clock.onTrackChanged()
        assertNull(clock.positionMs)
        repeat(3) { song ->
            time += 5_000
            clock.update(0.0, 180.0 + song, 1.0)
            time += 1_400
            clock.onTrackChanged()
            assertEquals(1_400L, clock.positionMs)
        }
    }
}
