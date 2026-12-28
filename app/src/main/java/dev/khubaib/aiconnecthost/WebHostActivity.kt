package dev.khubaib.aiconnecthost

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.os.Bundle
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/** Hosts the site in a WebView with the settings a page with AI Connect needs, and logs where the page goes. */
class WebHostActivity : ComponentActivity() {
    private val events get() = (application as HostApp).events
    private var webView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled") // The site is the app's own and needs scripts. No native bridge is exposed.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            WebView.setWebContentsDebuggingEnabled(true)
        }
        events.add("webview version ${WebView.getCurrentWebViewPackage()?.versionName}")
        val view = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = client
        }
        webView = view
        val restored = savedInstanceState?.let(view::restoreState)
        events.add(if (restored == null) "webview created" else "webview restored from saved state")
        if (restored == null) intent.getStringExtra(EXTRA_URL)?.let(view::loadUrl)

        onBackPressedDispatcher.addCallback(this) {
            if (view.canGoBack()) view.goBack() else finish()
        }
        setContent { AndroidView({ view }, Modifier.fillMaxSize().safeDrawingPadding()) }
    }

    override fun onStart() {
        super.onStart()
        events.add("webview visible")
    }

    override fun onStop() {
        events.add("webview hidden")
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView?.saveState(outState)
    }

    override fun onDestroy() {
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    private val client = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val url = request.url.toString()
            return when (navigationFor(url)) {
                Navigation.Load -> false
                Navigation.Return -> {
                    events.add("return link from webview")
                    finish()
                    true
                }
                Navigation.Block -> {
                    events.add("webview blocked scheme ${request.url.scheme}")
                    true
                }
            }
        }

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
            events.add("webview started ${loggable(url)}")
        }

        override fun onPageFinished(view: WebView, url: String) {
            events.add("webview finished ${loggable(url)}")
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) events.add("webview error ${error.description}")
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            events.add("webview renderer gone, crashed ${detail.didCrash()}")
            finish()
            return true
        }
    }

    companion object {
        private const val EXTRA_URL = "url"

        fun intent(context: Context, url: String): Intent =
            Intent(context, WebHostActivity::class.java).putExtra(EXTRA_URL, url)
    }
}
