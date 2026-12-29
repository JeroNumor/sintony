package app.sintony

import java.net.URI

/** Decide qué direcciones se abren dentro de la app y cuáles pueden reproducir audio. */
object HostPolicy {
    const val HOME = "https://open.spotify.com/"

    private const val PLAYER_HOST = "open.spotify.com"
    private const val SERVICE_DOMAIN = "spotify.com"

    /** Proveedores externos que la web ofrece para iniciar sesión. */
    private val LOGIN_HOSTS = setOf(
        "accounts.google.com",
        // Google pasa por aquí al terminar, para guardar la sesión en sus otros dominios.
        "accounts.youtube.com",
        "appleid.apple.com",
        "www.facebook.com",
        "m.facebook.com",
    )

    /** El mismo paso con el dominio de cada país: accounts.google.es, accounts.google.co.uk… */
    private val GOOGLE_COUNTRY = Regex("""accounts\.google\.((com?\.)?[a-z]{2}|cat)""")

    fun isPlayer(uri: String): Boolean = httpsHost(uri) == PLAYER_HOST

    fun opensInApp(uri: String): Boolean {
        if (uri == "about:blank") return true
        val host = httpsHost(uri) ?: return false
        return host == SERVICE_DOMAIN || host.endsWith(".$SERVICE_DOMAIN") ||
            host in LOGIN_HOSTS || GOOGLE_COUNTRY.matches(host)
    }

    /** Solo se entregan al navegador enlaces web, nunca esquemas como intent: o file:. */
    fun opensInBrowser(uri: String): Boolean {
        val scheme = parse(uri)?.scheme?.lowercase()
        return !opensInApp(uri) && (scheme == "https" || scheme == "http")
    }

    private fun httpsHost(uri: String): String? =
        parse(uri)?.takeIf { it.scheme.equals("https", ignoreCase = true) }?.host?.lowercase()

    /** Descarta consulta y fragmento, que pueden traer caracteres que URI rechaza. */
    private fun parse(uri: String): URI? =
        runCatching { URI(uri.substringBefore('?').substringBefore('#')) }.getOrNull()
}
