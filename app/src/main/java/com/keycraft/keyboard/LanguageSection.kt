package com.keycraft.keyboard

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.concurrent.thread

@Composable
fun LanguageSection(context: Context) {
    var refresh by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("Tap a language to make it active. The 🌐 key switches between enabled languages.") }
    val app = context.applicationContext

    fun work(code: String, task: () -> Unit) {
        busy = code
        thread {
            val result = runCatching(task)
            Handler(Looper.getMainLooper()).post {
                busy = null
                message = if (result.isSuccess) "${Languages.all[code]} dictionary installed"
                    else "Could not install: ${result.exceptionOrNull()?.message}"
                refresh++
            }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val code = Languages.active(app)
        if (uri != null) work(code) {
            app.contentResolver.openInputStream(uri)!!.use { Languages.install(app, code, it) }
        }
    }

    // Reading the counter redraws the list after a change.
    val active = refresh.let { Languages.active(app) }
    val enabled = refresh.let { Languages.enabled(app) }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Available dictionaries", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text(message, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
        Languages.all.forEach { (code, name) ->
            key(code, refresh) {
                val file = Languages.downloaded(app, code)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable { Languages.setActive(app, code); refresh++ }.padding(vertical = 8.dp)) {
                        Text(if (code == active) "✓ $name" else name, color = Color.White)
                        Text(
                            when {
                                file.exists() -> "Downloaded"
                                code in Languages.bundled -> "Built in"
                                else -> "No dictionary yet"
                            },
                            color = Color.Gray, style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (busy == code) CircularProgressIndicator(Modifier.size(24.dp))
                    else if (file.exists()) TextButton({ file.delete(); refresh++ }) { Text("Remove") }
                    else if (Languages.canDownload(code)) TextButton(
                        { work(code) { Languages.download(app, code) } }, enabled = busy == null
                    ) { Text("Download") }
                    Switch(code in enabled, { Languages.setEnabled(app, code, it); refresh++ })
                }
            }
        }
        TextButton({ picker.launch(arrayOf("text/plain")) }, enabled = busy == null) {
            Text("Import word list for ${Languages.all[active]}")
        }
    }
}
