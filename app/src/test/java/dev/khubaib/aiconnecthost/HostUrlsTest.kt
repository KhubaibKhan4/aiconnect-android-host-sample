package dev.khubaib.aiconnecthost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HostUrlsTest {
    @Test
    fun `adds the surface and the run to the address`() {
        assertEquals("http://localhost:7107/?surface=webview&run=a1", hostUrl(DEFAULT_URL, Surface.WebView, "a1"))
        assertEquals("https://shop.example/?surface=browser&run=a1", hostUrl(" https://shop.example ", Surface.Browser, "a1"))
    }

    @Test
    fun `keeps the address's own query and fragment`() {
        assertEquals(
            "https://shop.example/p?q=a%20b&surface=customtab&run=a1#top",
            hostUrl("https://shop.example/p?q=a%20b#top", Surface.CustomTab, "a1"),
        )
    }

    @Test
    fun `refuses what is not a web address`() {
        listOf("", "localhost:7107", "javascript:alert(1)", "file:///sdcard/a.html", "https://", "http://a b").forEach {
            assertNull(it, hostUrl(it, Surface.WebView, "a1"))
        }
    }

    @Test
    fun `only web addresses load in the web view`() {
        assertEquals(Navigation.Load, navigationFor("https://openrouter.ai/auth"))
        assertEquals(Navigation.Load, navigationFor("HTTP://localhost:7107/"))
        assertEquals(Navigation.Return, navigationFor("aiconnecthost://return?surface=webview"))
        listOf("intent://x#Intent;end", "market://details", "javascript:1", "file:///a", "about", "").forEach {
            assertEquals(it, Navigation.Block, navigationFor(it))
        }
    }

    @Test
    fun `the log never holds a query or a fragment`() {
        assertEquals("https://a.example/cb", loggable("https://a.example/cb?code=secret#state"))
        assertEquals("https://a.example/", loggable("https://a.example/#code=secret"))
    }
}
