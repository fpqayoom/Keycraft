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
import java.io.ByteArrayOutputStream
import java.io.StringReader
import org.xmlpull.v1.XmlPullParser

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
        val backgroundAssets = mutableListOf<Pair<String, ByteArray>>()
        val themePrefs = files.firstOrNull { it.name == "keycraft_keyboard_theme.xml" }
        if (themePrefs != null) {
            val xml = themePrefs.readText(Charsets.UTF_8)
            val savedUri = Regex("""<string name="background_image">(.*?)</string>""").find(xml)
                ?.groupValues?.getOrNull(1)?.replace("&amp;", "&")
            if (!savedUri.isNullOrBlank()) runCatching {
                context.contentResolver.openInputStream(Uri.parse(savedUri))?.use { input ->
                    val bytes = input.readBytes()
                    require(bytes.size <= 6 * 1024 * 1024) { "Theme background image is too large." }
                    backgroundAssets += savedUri to bytes
                }
            }
        }
        val manifest = JSONObject().put("app", BACKUP_MAGIC).put("version", BACKUP_VERSION)
            .put("createdAt", System.currentTimeMillis()).put("files", JSONArray(files.map { it.name }))
            .put("backgroundAssets", JSONArray(backgroundAssets.mapIndexed { index, pair ->
                JSONObject().put("uri", pair.first).put("entry", "backgrounds/theme-background-$index.bin")
            }))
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
                backgroundAssets.forEachIndexed { index, pair ->
                    zip.putNextEntry(ZipEntry("backgrounds/theme-background-$index.bin"))
                    zip.write(pair.second)
                    zip.closeEntry()
                }
            }
        } ?: error("Could not create the backup file.")
    }

    fun restore(context: Context, uri: Uri): Int {
        val entries = linkedMapOf<String, ByteArray>()
        var totalBytes = 0
        var entryCount = 0

        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }
                    entryCount++
                    require(entryCount <= 128) { "Backup contains too many files." }
                    require(entry.name == "manifest.json" ||
                        (entry.name.startsWith("preferences/") &&
                            entry.name.substringAfterLast('/').matches(Regex("keycraft_[A-Za-z0-9_]+\\.xml"))) ||
                        entry.name.matches(Regex("backgrounds/theme-background-[0-9]+\\.bin"))) {
                        "Backup contains an unsupported file."
                    }
                    require(!entries.containsKey(entry.name)) { "Backup contains duplicate file entries." }

                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = zip.read(buffer)
                        if (read < 0) break
                        totalBytes += read
                        require(totalBytes <= MAX_BACKUP_BYTES) { "Backup is too large." }
                        output.write(buffer, 0, read)
                    }
                    entries[entry.name] = output.toByteArray()
                    zip.closeEntry()
                }
            }
        } ?: error("Could not open the selected backup.")

        val manifestBytes = entries["manifest.json"] ?: error("Backup manifest is missing.")
        require(manifestBytes.size <= 256 * 1024) { "Backup manifest is too large." }
        val manifest = JSONObject(String(manifestBytes, Charsets.UTF_8))
        require(manifest.optString("app") == BACKUP_MAGIC) { "This is not a KeyCraft backup." }
        require(manifest.optInt("version") == BACKUP_VERSION) { "This backup version is not supported." }

        val names = manifest.optJSONArray("files") ?: error("Backup file list is missing.")
        require(names.length() in 1..100) { "Backup file list is invalid." }
        val uniqueNames = linkedSetOf<String>()
        for (i in 0 until names.length()) {
            val name = names.optString(i)
            require(name.matches(Regex("keycraft_[A-Za-z0-9_]+\\.xml")) &&
                !name.contains("clipboard", ignoreCase = true) &&
                uniqueNames.add(name)) { "Backup file name is invalid or duplicated." }
            val bytes = entries["preferences/$name"] ?: error("Backup is missing $name.")
            validatePreferencesXml(bytes, name)
        }

        val assets = manifest.optJSONArray("backgroundAssets") ?: JSONArray()
        require(assets.length() <= 10) { "Backup contains too many theme images." }
        val restoredBackgroundUris = mutableMapOf<String, String>()
        val themeDir = java.io.File(context.filesDir, "theme_backgrounds")
        val pendingFiles = mutableListOf<Pair<java.io.File, ByteArray>>()
        val referencedAssetEntries = mutableSetOf<String>()

        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: error("Theme image metadata is invalid.")
            val oldUri = asset.optString("uri")
            val entryName = asset.optString("entry")
            require(oldUri.isNotBlank() && oldUri.length <= 2048 &&
                entryName.matches(Regex("backgrounds/theme-background-[0-9]+\\.bin")) &&
                referencedAssetEntries.add(entryName)) { "Backup image metadata is invalid." }
            val imageBytes = entries[entryName] ?: error("Backup is missing its theme background image.")
            require(imageBytes.isNotEmpty() && imageBytes.size <= 6 * 1024 * 1024) {
                "Theme background image is empty or too large."
            }
            val target = java.io.File(themeDir, "restored-background-$i.bin")
            restoredBackgroundUris[oldUri] = Uri.fromFile(target).toString()
            pendingFiles += target to imageBytes
        }

        val prefsDir = java.io.File(context.applicationInfo.dataDir, "shared_prefs")
        for (name in uniqueNames) {
            var bytes = entries["preferences/$name"]!!
            if (name == "keycraft_keyboard_theme.xml" && restoredBackgroundUris.isNotEmpty()) {
                var xml = String(bytes, Charsets.UTF_8)
                for ((oldUri, newUri) in restoredBackgroundUris) {
                    val oldEscaped = oldUri.replace("&", "&amp;")
                    val newEscaped = newUri.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                    xml = xml.replace(
                        """<string name="background_image">$oldEscaped</string>""",
                        """<string name="background_image">$newEscaped</string>"""
                    )
                }
                bytes = xml.toByteArray(Charsets.UTF_8)
                validatePreferencesXml(bytes, name)
            }
            pendingFiles += java.io.File(prefsDir, name) to bytes
        }

        // Prepare every temporary file before replacing any live preference.
        val staged = mutableListOf<Triple<java.io.File, java.io.File, java.io.File>>()
        try {
            for ((target, bytes) in pendingFiles) {
                val parent = target.parentFile ?: error("Restore target is invalid.")
                if (!parent.exists()) require(parent.mkdirs()) { "Could not prepare restore storage." }
                val temp = java.io.File(parent, target.name + ".restore-new")
                val backup = java.io.File(parent, target.name + ".restore-old")
                require(!temp.exists() && !backup.exists()) { "A previous restore needs cleanup. Reopen KeyCraft and try again." }
                temp.writeBytes(bytes)
                staged += Triple(target, temp, backup)
            }

            val applied = mutableListOf<Triple<java.io.File, java.io.File, java.io.File>>()
            try {
                for ((target, temp, backup) in staged) {
                    if (target.exists()) require(target.renameTo(backup)) { "Could not protect existing ${target.name}." }
                    if (!temp.renameTo(target)) {
                        if (backup.exists()) backup.renameTo(target)
                        error("Could not install ${target.name}.")
                    }
                    applied += Triple(target, temp, backup)
                }
            } catch (failure: Exception) {
                for ((target, _, backup) in applied.asReversed()) {
                    target.delete()
                    if (backup.exists()) backup.renameTo(target)
                }
                throw failure
            }
            staged.forEach { (_, temp, backup) ->
                temp.delete()
                backup.delete()
            }
        } catch (failure: Exception) {
            staged.forEach { (_, temp, _) -> temp.delete() }
            throw failure
        }
        return uniqueNames.size
    }

    private fun validatePreferencesXml(bytes: ByteArray, fileName: String) {
        require(bytes.isNotEmpty() && bytes.size <= MAX_BACKUP_BYTES) { "$fileName is empty or too large." }
        val parser = android.util.Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
        parser.setInput(StringReader(String(bytes, Charsets.UTF_8)))
        var rootSeen = false
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && !rootSeen) {
                require(parser.name == "map") { "$fileName is not a KeyCraft preferences file." }
                rootSeen = true
            }
        }
        require(rootSeen) { "$fileName contains invalid preferences XML." }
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

    Surface(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF11172B), Color(0xFF080A14)))), color = Color.Transparent) {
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
