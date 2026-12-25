package com.keycraft.keyboard

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val BACKUP_MAGIC = "KEYCRAFT_BACKUP"
private const val BACKUP_VERSION = 1
private const val MAX_BACKUP_BYTES = 8 * 1024 * 1024

object KeyCraftBackup {
    fun export(context: Context, uri: Uri) {
        val prefsDir = java.io.File(context.applicationInfo.dataDir, "shared_prefs")
        val files = prefsDir.listFiles()?.filter {
            it.isFile && it.name.endsWith(".xml") &&
                it.name.startsWith("keycraft_") &&
                !it.name.contains("clipboard", ignoreCase = true)
        }.orEmpty()
        require(files.isNotEmpty()) { "No KeyCraft settings were found." }
        val manifest = JSONObject()
            .put("app", BACKUP_MAGIC)
            .put("version", BACKUP_VERSION)
            .put("createdAt", System.currentTimeMillis())
            .put("files", JSONArray(files.map { it.name }))
        context.contentResolver.openOutputStream(uri)?.use { raw ->
            ZipOutputStream(raw).use { zip ->
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                files.forEach { file ->
                    zip.putNextEntry(ZipEntry("preferences/${file.name}"))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        } ?: error("Could not create the backup file.")
    }

    fun restore(context: Context, uri: Uri): Int {
        val entries = linkedMapOf<String, ByteArray>()
        var total = 0
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    require(entry.name == "manifest.json" ||
                        (entry.name.startsWith("preferences/") &&
                            entry.name.substringAfterLast('/').matches(Regex("keycraft_[A-Za-z0-9_]+\\.xml")))) {
                        "Backup contains an unsupported file."
                    }
                    val bytes = zip.readBytes()
                    total += bytes.size
                    require(total <= MAX_BACKUP_BYTES) { "Backup is too large." }
                    entries[entry.name] = bytes
                    zip.closeEntry()
                }
            }
        } ?: error("Could not open the selected backup.")
        val manifestBytes = entries["manifest.json"] ?: error("Backup manifest is missing.")
        val manifest = JSONObject(String(manifestBytes, Charsets.UTF_8))
        require(manifest.optString("app") == BACKUP_MAGIC) { "This is not a KeyCraft backup." }
        require(manifest.optInt("version") == BACKUP_VERSION) { "This backup version is not supported." }
        val names = manifest.optJSONArray("files") ?: error("Backup file list is missing.")
        val prefsDir = java.io.File(context.applicationInfo.dataDir, "shared_prefs")
        if (!prefsDir.exists()) require(prefsDir.mkdirs()) { "Could not prepare settings storage." }
        var restored = 0
        for (i in 0 until names.length()) {
            val name = names.optString(i)
            require(name.matches(Regex("keycraft_[A-Za-z0-9_]+\\.xml")) &&
                !name.contains("clipboard", ignoreCase = true)) { "Backup file name is invalid." }
            val bytes = entries["preferences/$name"] ?: error("Backup is missing $name.")
            val target = java.io.File(prefsDir, name)
            val temp = java.io.File(prefsDir, "$name.restore")
            temp.writeBytes(bytes)
            require(temp.renameTo(target)) { "Could not restore $name." }
            restored++
        }
        return restored
    }
}

@Composable
fun BackupRestoreScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var message by remember { mutableStateOf("Backups include KeyCraft preferences, themes, custom layouts and smart-typing data.") }
    var busy by remember { mutableStateOf(false) }

    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            busy = true
            runCatching { KeyCraftBackup.export(context, uri) }
                .onSuccess { message = "Backup created. Keep the file somewhere safe." }
                .onFailure { message = "Backup failed: ${it.message ?: "unknown error"}" }
            busy = false
        }
    }
    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            busy = true
            runCatching { KeyCraftBackup.restore(context, uri) }
                .onSuccess { count ->
                    message = "Restored $count settings files. Close and reopen KeyCraft to reload everything."
                }
                .onFailure { message = "Restore failed: ${it.message ?: "invalid backup"}" }
            busy = false
        }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF080A14)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, null, tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text("BACKUP & RESTORE", color = Color.White,
                        fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Keep your KeyCraft setup safe", color = Color(0xFF22D3EE), fontSize = 12.sp)
                }
            }

            Column(
                Modifier.fillMaxWidth().background(Color(0xFF151A2D), RoundedCornerShape(18.dp))
                    .padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(Icons.Default.Backup, null, tint = Color(0xFF22D3EE),
                    modifier = Modifier.size(34.dp))
                Text("Create a backup", color = Color.White, fontSize = 17.sp,
                    fontWeight = FontWeight.Bold)
                Text("Save your themes, custom keyboard layouts, typing preferences and other KeyCraft settings into one ZIP file.",
                    color = Color(0xFF9BA5C0), fontSize = 12.sp)
                Button(
                    onClick = { exportPicker.launch("KeyCraft-Backup.zip") },
                    enabled = !busy, modifier = Modifier.fillMaxWidth()
                ) { Text("Export backup") }
            }

            Column(
                Modifier.fillMaxWidth().background(Color(0xFF151A2D), RoundedCornerShape(18.dp))
                    .padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(Icons.Default.Restore, null, tint = Color(0xFF8B5CF6),
                    modifier = Modifier.size(34.dp))
                Text("Restore a backup", color = Color.White, fontSize = 17.sp,
                    fontWeight = FontWeight.Bold)
                Text("Choose a KeyCraft backup ZIP. Matching settings will be replaced with the saved versions.",
                    color = Color(0xFF9BA5C0), fontSize = 12.sp)
                OutlinedButton(
                    onClick = { importPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                    enabled = !busy, modifier = Modifier.fillMaxWidth()
                ) { Text("Choose backup file") }
            }

            Text(message, color = Color(0xFF22D3EE), fontSize = 12.sp)
            Text("Privacy: clipboard history is deliberately excluded. Backups are stored wherever you choose; keep them private. Restoring replaces matching KeyCraft preference files. Reopen the app and keyboard after restoring.",
                color = Color(0xFF77819B), fontSize = 11.sp)
            if (busy) CircularProgressIndicator(color = Color(0xFF22D3EE),
                modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}
