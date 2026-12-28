package dev.khubaib.aiconnecthost

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.browser.customtabs.CustomTabsCallback
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.browser.customtabs.CustomTabsSession
import androidx.core.net.toUri

/** Opens Custom Tabs and logs what the browser reports about them. The reports stop if this process is killed. */
class CustomTabs(private val context: Context, private val events: EventLog) {
    private val browser: String? = CustomTabsClient.getPackageName(context, null)
    private var session: CustomTabsSession? = null
    private var bound = false

    private val connection = object : CustomTabsServiceConnection() {
        override fun onCustomTabsServiceConnected(name: ComponentName, client: CustomTabsClient) {
            session = client.newSession(callback)
        }

        override fun onServiceDisconnected(name: ComponentName) {
            session = null
        }
    }

    private val callback = object : CustomTabsCallback() {
        override fun onNavigationEvent(navigationEvent: Int, extras: Bundle?) {
            val name = when (navigationEvent) {
                NAVIGATION_STARTED -> "navigation started"
                NAVIGATION_FINISHED -> "navigation finished"
                NAVIGATION_FAILED -> "navigation failed"
                NAVIGATION_ABORTED -> "navigation aborted"
                TAB_SHOWN -> "shown"
                TAB_HIDDEN -> "hidden"
                else -> "event $navigationEvent"
            }
            events.add("custom tab $name")
        }
    }

    fun bind() {
        events.add("custom tabs browser: ${browser ?: "none"}")
        bound = browser != null && CustomTabsClient.bindCustomTabsService(context, browser, connection)
    }

    fun unbind() {
        if (bound) context.unbindService(connection)
        bound = false
        session = null
    }

    fun open(from: Context, url: String) {
        val tab = CustomTabsIntent.Builder(session).setShowTitle(true).build()
        browser?.let(tab.intent::setPackage)
        tab.launchUrl(from, url.toUri())
    }
}
