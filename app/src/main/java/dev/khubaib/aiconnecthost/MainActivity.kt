package dev.khubaib.aiconnecthost

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import java.util.UUID

class MainActivity : ComponentActivity() {
    private val events get() = (application as HostApp).events
    private lateinit var customTabs: CustomTabs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        events.add(if (savedInstanceState == null) "main created" else "main restored from saved state")
        customTabs = CustomTabs(applicationContext, events).also(CustomTabs::bind)
        setContent {
            MaterialTheme {
                val lines by events.lines.collectAsState()
                HostScreen(lines, ::open, ::shareLog, events::clear)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        events.add("main visible")
    }

    override fun onStop() {
        events.add("main hidden")
        super.onStop()
    }

    override fun onDestroy() {
        customTabs.unbind()
        super.onDestroy()
    }

    /** Opens the page and returns an error for the address field, or null. */
    private fun open(base: String, surface: Surface): String? {
        val run = UUID.randomUUID().toString().take(6)
        val url = hostUrl(base, surface, run) ?: return "Enter an http or https address"
        events.add("open ${surface.id}, run $run")
        return try {
            when (surface) {
                Surface.WebView -> startActivity(WebHostActivity.intent(this, url))
                Surface.CustomTab -> customTabs.open(this, url)
                Surface.Browser -> startActivity(
                    Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            null
        } catch (_: ActivityNotFoundException) {
            events.add("no app can open ${surface.id}")
            "No browser on this device can open it"
        }
    }

    private fun shareLog() {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, events.lines.value.joinToString("\n"))
        startActivity(Intent.createChooser(send, null))
    }
}

@Composable
private fun HostScreen(
    lines: List<String>,
    onOpen: (String, Surface) -> String?,
    onShare: () -> Unit,
    onClear: () -> Unit,
) {
    var url by rememberSaveable { mutableStateOf(DEFAULT_URL) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("AI Connect Host", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = url,
                onValueChange = { url = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Site address") },
                supportingText = error?.let { { Text(it) } },
                isError = error != null,
                singleLine = true,
            )
            Surface.entries.forEach { surface ->
                Button(onClick = { error = onOpen(url, surface) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Open in ${surface.title}")
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onShare) { Text("Share log") }
                TextButton(onClick = onClear) { Text("Clear log") }
            }
            SelectionContainer {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(lines.asReversed()) { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
