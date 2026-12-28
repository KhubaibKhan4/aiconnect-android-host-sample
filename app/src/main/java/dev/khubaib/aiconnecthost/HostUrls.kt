package dev.khubaib.aiconnecthost

import java.net.URI

/** Where the host app can open the site. [id] goes in the page's address, so the page's report names it. */
enum class Surface(val id: String, val title: String) {
    WebView("webview", "WebView"),
    CustomTab("customtab", "Custom Tab"),
    Browser("browser", "External browser"),
}

const val DEFAULT_URL = "http://localhost:7107/"
const val RETURN_SCHEME = "aiconnecthost"

/** The page's address for one test, or null when [base] is not a web address. */
fun hostUrl(base: String, surface: Surface, run: String): String? {
    val uri = runCatching { URI(base.trim()) }.getOrNull() ?: return null
    if (uri.scheme?.lowercase() !in setOf("http", "https") || uri.host.isNullOrEmpty()) return null
    val query = listOfNotNull(uri.rawQuery?.takeIf { it.isNotEmpty() }, "surface=${surface.id}", "run=$run")
        .joinToString("&")
    val path = uri.rawPath.takeUnless { it.isNullOrEmpty() } ?: "/"
    val fragment = uri.rawFragment?.let { "#$it" }.orEmpty()
    return "${uri.scheme}://${uri.rawAuthority}$path?$query$fragment"
}

enum class Navigation { Load, Return, Block }

/**
 * What the WebView does with an address the page goes to. Web addresses stay inside, because AI Connect signs a web
 * view's visitor in through the page itself. Any other scheme is blocked and logged: a page must not be able to
 * start other apps through `intent:` addresses.
 */
fun navigationFor(url: String): Navigation = when (url.substringBefore(':', "").lowercase()) {
    "http", "https" -> Navigation.Load
    RETURN_SCHEME -> Navigation.Return
    else -> Navigation.Block
}

/** An address fit for the log: no query or fragment, where sign in codes travel. */
fun loggable(url: String): String = url.substringBefore('#').substringBefore('?').take(200)
