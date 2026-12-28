package dev.khubaib.aiconnecthost

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * Takes the page's return link and goes back to [MainActivity], closing the Custom Tab above it. Any app or page can
 * open this link, so it only brings the app forward and logs known values. It must not be trusted as proof that the
 * visitor connected or signed in.
 */
class ReturnActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.data?.takeIf { it.isHierarchical }?.getQueryParameter("surface")
        val surface = Surface.entries.find { it.id == id }?.id ?: "unknown"
        (application as HostApp).events.add("return link from $surface")
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        finish()
    }
}
