package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray

data class SmartTypingConfig(
    val suggestionsEnabled: Boolean = true,
    val autocorrectEnabled: Boolean = true,
    val nextWordEnabled: Boolean = true,
    val personalDictionaryEnabled: Boolean = true
)

object SmartTypingEngine {
    private const val PREFS = "keycraft_smart_typing"
    private const val SETTINGS = "settings"
    private const val WORDS = "personal_words"

    private val dictionary = listOf(
        "about", "after", "again", "also", "always", "and", "any", "are", "because",
        "been", "before", "being", "best", "better", "can", "come", "could", "day",
        "did", "different", "do", "does", "done", "down", "each", "even", "every",
        "first", "for", "from", " get", "give", "good", "great", " had", "has", "have",
        "hello", "help", "here", "how", "i", "if", "in", "into", "is", "it", "just",
        "know", "like", "love", "make", "many", "me", "more", "most", "much", "my",
        "new", "next", "no", "not", "now", "of", "on", "one", "only", "or", "other",
        "our", "out", "people", "please", " really", "right", "said", "see", "some",
        "something", " take", "than", "thank", "thanks", "that", "the", "their", "them",
        "then", "there", "these", "they", "thing", "think", "this", "time", "to", "today",
        "too", "use", "very", "want", "was", "way", "we", "well", "were", "what", "when",
        "where", "which", "who", "will", "with", "work", "would", "yes", "you", "your",
        "keyboard", "keycraft", "typing", "android", "friend", "family", "beautiful"
    ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    private val corrections = mapOf(
        " teh" to "the", "teh" to "the", "adn" to "and", "taht" to "that",
        "thier" to "their", "recieve" to "receive", "wierd" to "weird",
        "definately" to "definitely", " becuase" to "because", "becuase" to "because",
        " dont" to "don't", "dont" to "don't", " cant" to "can't", "cant" to "can't",
        "wont" to "won't", " isnt" to "isn't", " im" to "I'm", " i" to "I",
        "youre" to "you're", "thats" to "that's", "whats" to "what's",
        " hte" to "the", "helllo" to "hello", "goood" to "good"
    )

    private val nextWords = mapOf(
        "how" to listOf("are", "is", "do"),
        "how are" to listOf("you", "they", "things"),
        "thank" to listOf("you", "you!", "you."),
        "thank you" to listOf("for", "so", "very"),
        "i" to listOf("am", "think", "want"),
        "i am" to listOf("going", "here", "happy"),
        "see" to listOf("you", "the", "what"),
        "good" to listOf("morning", "work", "idea"),
        "are" to listOf("you", "we", "they"),
        "what" to listOf("is", "are", "do"),
        "have" to listOf("a", "to", "been"),
        "nice" to listOf("to", "work", "day")
    )

    fun loadConfig(context: Context): SmartTypingConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return SmartTypingConfig(
            suggestionsEnabled = p.getBoolean("suggestions", true),
            autocorrectEnabled = p.getBoolean("autocorrect", true),
            nextWordEnabled = p.getBoolean("next_word", true),
            personalDictionaryEnabled = p.getBoolean("personal_dictionary", true)
        )
    }

    fun saveConfig(context: Context, config: SmartTypingConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("suggestions", config.suggestionsEnabled)
            .putBoolean("autocorrect", config.autocorrectEnabled)
            .putBoolean("next_word", config.nextWordEnabled)
            .putBoolean("personal_dictionary", config.personalDictionaryEnabled)
            .apply()
    }

    fun suggestions(context: Context, prefix: String, previousWords: String = ""): List<String> {
        val config = loadConfig(context)
        if (!config.suggestionsEnabled) return emptyList()
        val personal = if (config.personalDictionaryEnabled) loadWords(context) else emptySet()
        val cleanPrefix = prefix.trim()
        if (cleanPrefix.isEmpty()) {
            if (!config.nextWordEnabled) return emptyList()
            return nextWords[previousWords.trim().lowercase()].orEmpty().take(3)
        }
        val candidates = (personal + dictionary).filter {
            it.startsWith(cleanPrefix, ignoreCase = true) && !it.equals(cleanPrefix, true)
        }.sortedWith(compareBy<String> { !personal.contains(it) }.thenBy { it.length })
        return (listOf(cleanPrefix) + candidates).distinct().take(3)
    }

    fun autocorrect(context: Context, word: String): String {
        if (!loadConfig(context).autocorrectEnabled || word.isBlank()) return word
        val lower = word.lowercase()
        val corrected = corrections[lower] ?: return word
        return when {
            word.all { !it.isLetter() } -> word
            word.first().isUpperCase() -> corrected.replaceFirstChar { it.uppercase() }
            else -> corrected
        }
    }

    fun addWord(context: Context, word: String) {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 40 || clean.any { !it.isLetter() && it != '\'' && it != '-' }) return
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val words = loadWords(context).toMutableSet()
        words.add(clean)
        p.edit().putString(WORDS, JSONArray(words.toList()).toString()).apply()
    }

    fun removeWord(context: Context, word: String) {
        val words = loadWords(context).toMutableSet()
        words.removeAll { it.equals(word, true) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(WORDS, JSONArray(words.toList()).toString()).apply()
    }

    fun personalWords(context: Context): List<String> = loadWords(context).sorted()

    private fun loadWords(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(WORDS, "[]") ?: "[]"
        return runCatching {
            val json = JSONArray(raw)
            (0 until json.length()).mapNotNull { json.optString(it).takeIf(String::isNotBlank) }.toSet()
        }.getOrDefault(emptySet())
    }
}
