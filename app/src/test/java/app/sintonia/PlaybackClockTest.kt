package app.sintonia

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
}
