package com.keycraft.keyboard

import android.content.Context
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

fun isWordChar(c: Char): Boolean = c.isLetter() || c == '\u200c' ||
    Character.getType(c).toByte().let { it == Character.NON_SPACING_MARK || it == Character.COMBINING_SPACING_MARK }

/** Languages, their enabled state and their word lists (bundled, downloaded or imported). */
object Languages {
    val all: Map<String, String> = linkedMapOf(
        "en" to "English", "es" to "Español", "fr" to "Français", "de" to "Deutsch", "it" to "Italiano",
        "pt" to "Português", "ru" to "Русский", "tr" to "Türkçe", "ar" to "العربية", "hi" to "हिन्दी",
        "ur" to "اردو", "fa" to "فارسی", "bn" to "বাংলা", "nl" to "Nederlands", "pl" to "Polski",
        "sv" to "Svenska", "no" to "Norsk", "da" to "Dansk", "fi" to "Suomi", "cs" to "Čeština",
        "ro" to "Română", "hu" to "Magyar", "el" to "Ελληνικά", "he" to "עברית", "uk" to "Українська",
        "bg" to "Български", "id" to "Indonesia", "ms" to "Melayu", "vi" to "Tiếng Việt"
    )
    val bundled = setOf("en", "es", "fr", "de", "it", "pt", "ru", "tr", "ar", "hi", "ur")
    private val noDownload = setOf("hi", "ur")
    private const val MAX_WORDS = 120_000

    private fun prefs(context: Context) = context.getSharedPreferences("keycraft_languages", Context.MODE_PRIVATE)

    fun enabled(context: Context): List<String> {
        val saved = prefs(context).getStringSet("enabled", null) ?: setOf("en")
        return all.keys.filter { it in saved }.ifEmpty { listOf("en") }
    }

    fun active(context: Context): String =
        prefs(context).getString("active", null)?.takeIf { it in enabled(context) } ?: enabled(context).first()

    fun setActive(context: Context, code: String) {
        setEnabled(context, code, true)
        prefs(context).edit().putString("active", code).apply()
    }

    fun setEnabled(context: Context, code: String, on: Boolean) {
        val next = enabled(context).toMutableSet()
        if (on) next.add(code) else next.remove(code)
        prefs(context).edit().putStringSet("enabled", next).apply()
    }

    /** Moves to the next enabled language. False when there is only one. */
    fun next(context: Context): Boolean {
        val list = enabled(context)
        if (list.size < 2) return false
        setActive(context, list[(list.indexOf(active(context)) + 1) % list.size])
        return true
    }

    fun downloaded(context: Context, code: String) = File(context.filesDir, "dictionaries/$code.txt")
    fun canDownload(code: String) = code !in noDownload
    fun hasDictionary(context: Context, code: String) = code in bundled || downloaded(context, code).exists()

    /** Changes whenever the words for [code] change. */
    fun version(context: Context, code: String) = "$code:${downloaded(context, code).lastModified()}"

    fun words(context: Context, code: String): List<String> = runCatching {
        val file = downloaded(context, code)
        val stream = if (file.exists()) file.inputStream()
            else GZIPInputStream(context.assets.open("dictionaries/$code.dictz"))
        stream.bufferedReader().useLines { it.toList() }
    }.getOrDefault(emptyList())

    /** Network call: run on a background thread. */
    fun download(context: Context, code: String) {
        val url = URL("https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/$code/${code}_full.txt")
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        try {
            check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
            connection.inputStream.use { install(context, code, it) }
        } finally {
            connection.disconnect()
        }
    }

    /** Reads "word" or "word count" lines, most frequent first, and replaces the list atomically. */
    fun install(context: Context, code: String, input: InputStream) {
        val target = downloaded(context, code)
        target.parentFile?.mkdirs()
        val temp = File(target.path + ".part")
        var kept = 0
        input.bufferedReader().use { reader ->
            temp.bufferedWriter().use { out ->
                while (kept < MAX_WORDS) {
                    val line = reader.readLine() ?: break
                    val parts = line.trim().split(' ', '\t')
                    val word = parts[0].lowercase()
                    // Words seen only once or twice are mostly typos.
                    if ((parts.getOrNull(1)?.toLongOrNull() ?: 3L) < 3) continue
                    if (word.length in 1..30 && word[0].isLetter() &&
                        word.all { isWordChar(it) || it == '\'' || it == '-' }
                    ) {
                        out.write(word)
                        out.newLine()
                        kept++
                    }
                }
            }
        }
        check(kept >= 100) { "Not a word list" }
        check(temp.renameTo(target)) { "Could not save" }
    }
}
