package app.sintonia

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostPolicyTest {
    @Test
    fun `el reproductor y el inicio de sesion se abren en la app`() {
        assertTrue(HostPolicy.opensInApp(HostPolicy.HOME))
        assertTrue(HostPolicy.opensInApp("https://accounts.spotify.com/es/login?continue=a|b"))
        assertTrue(HostPolicy.opensInApp("https://accounts.google.com/o/oauth2/auth"))
    }

    @Test
    fun `los dominios parecidos no se abren en la app`() {
        assertFalse(HostPolicy.opensInApp("https://notspotify.com/"))
        assertFalse(HostPolicy.opensInApp("https://open.spotify.com.example.org/"))
        assertFalse(HostPolicy.opensInApp("https://open.spotify.com@example.org/"))
        assertFalse(HostPolicy.opensInApp("http://open.spotify.com/"))
    }

    @Test
    fun `solo los enlaces web externos van al navegador`() {
        assertTrue(HostPolicy.opensInBrowser("https://example.org/articulo"))
        assertFalse(HostPolicy.opensInBrowser(HostPolicy.HOME))
        assertFalse(HostPolicy.opensInBrowser("intent://example.org#Intent;end"))
        assertFalse(HostPolicy.opensInBrowser("file:///sdcard/a.html"))
    }

    @Test
    fun `solo el reproductor obtiene permisos de reproduccion`() {
        assertTrue(HostPolicy.isPlayer("https://open.spotify.com/collection"))
        assertFalse(HostPolicy.isPlayer("https://accounts.spotify.com/"))
        assertFalse(HostPolicy.isPlayer("https://example.org/"))
    }
}
