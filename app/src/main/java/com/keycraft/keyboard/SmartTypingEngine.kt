package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray

enum class AutocorrectMode { CONSERVATIVE, BALANCED, AGGRESSIVE }

data class SmartTypingConfig(
    val suggestionsEnabled: Boolean = true,
    val autocorrectEnabled: Boolean = true,
    val nextWordEnabled: Boolean = true,
    val personalDictionaryEnabled: Boolean = true,
    val wordCompletionEnabled: Boolean = true,
    val spellingCheckEnabled: Boolean = true,
    val autocorrectMode: AutocorrectMode = AutocorrectMode.BALANCED
)

object SmartTypingEngine {
    private const val PREFS = "keycraft_smart_typing"
    private const val WORDS = "personal_words"

    // Offline starter vocabulary. Personal words are always protected from autocorrection.
    private val dictionary = """
        a about above across actually after again against all almost along already also always am
        an and another any anyone anything are around as ask at away back be because become been
        before begin being believe best better between big both but by call can cannot change check
        come could day different do does doing done don't down each early easy either else end enough
        even ever every everyone everything example experience face fact family feel few find first
        for found friend from full get give go good great group had hand happen has have he hello help
        her here high him his home hope how however i idea if important in information into is it its
        just keep key keyboard kind know large last later learn leave let life like little live long
        look love made make many may me mean might more most much must my name near need never new
        next no not now of off often oh ok old on once one only or other our out over own people
        person place play please point pretty problem put question quick quite read really right same
        say see seem she should show since small so some someone something sometimes soon start still
        stop such sure take tell than thank thanks that the their them then there these they thing
        think this those though through time to today together too try turn two under understand until
        up us use used useful very want was way we well were what when where which while who why will
        with without word work world would write wrong yes yet you your you're can't won't isn't
        aren't didn't doesn't i'm i've i'll we're they're that's what's here's there's
        apple application beautiful before tomorrow yesterday morning evening afternoon night
        android mobile phone tablet computer internet message email text typing suggestion spelling
        correction autocorrect completion settings custom personal dictionary language english
        pakistan karachi islamabad lahore
    """.trimIndent().lowercase().split(Regex("\\s+")).distinct()

    private val corrections = mapOf(
        "teh" to "the", "adn" to "and", "taht" to "that", "thier" to "their",
        "recieve" to "receive", "wierd" to "weird", "definately" to "definitely",
        "becuase" to "because", "dont" to "don't", "cant" to "can't",
        "wont" to "won't", "isnt" to "isn't", "im" to "I'm", "youre" to "you're",
        "thats" to "that's", "whats" to "what's", "helllo" to "hello",
        "goood" to "good", "beleive" to "believe", " adress" to "address",
        "addresss" to "address", "accomodate" to "accommodate", "definately" to "definitely",
        "seperate" to "separate", "occured" to "occurred", "untill" to "until",
        " goverment" to "government", "goverment" to "government", " recieve" to "receive"
    )

    private val nextWords = mapOf(
        "how" to listOf("are", "is", "do"), "how are" to listOf("you", "they", "things"),
        "thank" to listOf("you", "you!"), "thank you" to listOf("for", "so", "very"),
        "i" to listOf("am", "think", "want"), "i am" to listOf("going", "here", "happy"),
        "see" to listOf("you", "the", "what"), "good" to listOf("morning", "work", "idea"),
        "are" to listOf("you", "we", "they"), "what" to listOf("is", "are", "do"),
        "have" to listOf("a", "to", "been"), "nice" to listOf("to", "work", "day")
    )

    fun loadConfig(context: Context): SmartTypingConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val mode = runCatching {
            AutocorrectMode.valueOf(p.getString("autocorrect_mode", "BALANCED") ?: "BALANCED")
        }.getOrDefault(AutocorrectMode.BALANCED)
        return SmartTypingConfig(
            suggestionsEnabled = p.getBoolean("suggestions", true),
            autocorrectEnabled = p.getBoolean("autocorrect", true),
            nextWordEnabled = p.getBoolean("next_word", true),
            personalDictionaryEnabled = p.getBoolean("personal_dictionary", true),
            wordCompletionEnabled = p.getBoolean("word_completion", true),
            spellingCheckEnabled = p.getBoolean("spelling_check", true),
            autocorrectMode = mode
        )
    }

    fun saveConfig(context: Context, config: SmartTypingConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("suggestions", config.suggestionsEnabled)
            .putBoolean("autocorrect", config.autocorrectEnabled)
            .putBoolean("next_word", config.nextWordEnabled)
            .putBoolean("personal_dictionary", config.personalDictionaryEnabled)
            .putBoolean("word_completion", config.wordCompletionEnabled)
            .putBoolean("spelling_check", config.spellingCheckEnabled)
            .putString("autocorrect_mode", config.autocorrectMode.name)
            .apply()
    }

    fun suggestions(context: Context, prefix: String, previousWords: String = ""): List<String> {
        val config = loadConfig(context)
        if (!config.suggestionsEnabled) return emptyList()
        val personal = if (config.personalDictionaryEnabled) loadWords(context) else emptySet()
        val clean = prefix.trim()
        if (clean.isEmpty()) {
            if (!config.nextWordEnabled) return emptyList()
            return nextWords[previousWords.trim().lowercase()].orEmpty().take(3)
        }

        val results = linkedSetOf<String>()
        results.add(clean)
        if (config.wordCompletionEnabled) {
            (personal + dictionary).filter {
                it.startsWith(clean, ignoreCase = true) && !it.equals(clean, true)
            }.sortedWith(compareBy<String> { !personal.contains(it) }.thenBy { it.length })
                .take(5).forEach { results.add(matchCase(clean, it)) }
        }
        if (config.spellingCheckEnabled && clean.length >= 3) {
            spellingCandidates(context, clean, 3).forEach { results.add(matchCase(clean, it)) }
        }
        return results.take(3)
    }

    fun spellingCandidates(context: Context, word: String, limit: Int = 3): List<String> {
        if (!loadConfig(context).spellingCheckEnabled) return emptyList()
        val clean = word.trim().lowercase()
        if (clean.length < 3 || clean in dictionary || loadWords(context).any { it.equals(clean, true) }) return emptyList()
        val maxDistance = if (clean.length <= 5) 1 else 2
        val candidates = (dictionary + loadWords(context)).distinct()
            .asSequence()
            .filter { kotlin.math.abs(it.length - clean.length) <= maxDistance }
            .map { it to editDistance(clean, it, maxDistance) }
            .filter { (_, distance) -> distance in 1..maxDistance }
            .sortedWith(compareBy<Pair<String, Int>> { it.second }.thenBy { kotlin.math.abs(it.first.length - clean.length) })
            .take(limit).map { it.first }.toList()
        return candidates
    }

    fun autocorrect(context: Context, word: String): String {
        val config = loadConfig(context)
        if (!config.autocorrectEnabled || word.isBlank()) return word
        val lower = word.lowercase()
        if (loadWords(context).any { it.equals(lower, true) }) return word
        val exact = corrections[lower]
        val corrected = exact ?: when (config.autocorrectMode) {
            AutocorrectMode.CONSERVATIVE -> null
            AutocorrectMode.BALANCED -> spellingCandidates(context, lower, 2).singleOrNull()
            AutocorrectMode.AGGRESSIVE -> spellingCandidates(context, lower, 2).firstOrNull()
        } ?: return word
        return if (word.first().isUpperCase()) corrected.replaceFirstChar { it.uppercase() } else corrected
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

    private fun matchCase(source: String, candidate: String): String =
        if (source.firstOrNull()?.isUpperCase() == true) candidate.replaceFirstChar { it.uppercase() } else candidate

    private fun editDistance(a: String, b: String, cutoff: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > cutoff) return cutoff + 1
        var previous = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val current = IntArray(b.length + 1)
            current[0] = i + 1
            var rowMin = current[0]
            for (j in b.indices) {
                current[j + 1] = minOf(
                    current[j] + 1, previous[j + 1] + 1,
                    previous[j] + if (a[i] == b[j]) 0 else 1
                )
                rowMin = minOf(rowMin, current[j + 1])
            }
            if (rowMin > cutoff) return cutoff + 1
            previous = current
        }
        return previous[b.length]
    }
}
