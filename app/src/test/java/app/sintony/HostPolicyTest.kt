package app.sintony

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

    @Test
    fun `el inicio de sesion con Google no sale de la app`() {
        val steps = listOf(
            "https://accounts.google.com/v3/signin/challenge/pwd?x=1",
            "https://accounts.youtube.com/accounts/SetSID?ssdc=1",
            "https://accounts.google.es/accounts/SetSID",
            "https://accounts.google.co.uk/accounts/SetSID",
            "https://accounts.google.com.mx/accounts/SetSID",
        )
        for (uri in steps) assertTrue(uri, HostPolicy.opensInApp(uri))
    }

    @Test
    fun `los dominios parecidos a los de Google no se abren en la app`() {
        val others = listOf(
            "http://accounts.youtube.com/",
            "https://www.youtube.com/",
            "https://www.google.es/",
            "https://accounts.google.es.ejemplo.com/",
            "https://accounts.google.evil/",
            "https://accounts-google.es/",
            "https://x.accounts.google.es/",
        )
        for (uri in others) assertFalse(uri, HostPolicy.opensInApp(uri))
    }
}
