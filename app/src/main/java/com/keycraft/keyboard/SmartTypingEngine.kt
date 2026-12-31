package com.keycraft.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class AutocorrectMode { CONSERVATIVE, BALANCED, AGGRESSIVE }

data class SmartTypingConfig(
    val suggestionsEnabled: Boolean = true,
    val autocorrectEnabled: Boolean = true,
    val nextWordEnabled: Boolean = true,
    val personalDictionaryEnabled: Boolean = true,
    val wordCompletionEnabled: Boolean = true,
    val spellingCheckEnabled: Boolean = true,
    val personalizedLearningEnabled: Boolean = true,
    val autocorrectMode: AutocorrectMode = AutocorrectMode.BALANCED
)

object SmartTypingEngine {
    private const val PREFS = "keycraft_smart_typing"
    private const val WORDS = "personal_words"
    private const val FREQUENCIES = "learned_word_frequencies"
    private const val BIGRAMS = "learned_next_words"

    // Parsed preference data is reused across keystrokes. Raw-value checks keep the
    // cache coherent even when another settings screen edits SharedPreferences.
    @Volatile private var cachedWordsRaw: String? = null
    @Volatile private var cachedWords: Set<String> = emptySet()
    @Volatile private var cachedFrequenciesRaw: String? = null
    @Volatile private var cachedFrequencies: Map<String, Int> = emptyMap()
    @Volatile private var cachedBigramsRaw: String? = null
    @Volatile private var cachedBigrams: Map<String, List<String>> = emptyMap()

    // Broad offline English starter lexicon. User and learned words are added at runtime.
    private val dictionary = """
        a abandon ability able about above abroad absence absolute absolutely absorb abuse academic
        accept access accident accompany accomplish according account accurate achieve achievement
        acknowledge acquire across act action active activity actor actual actually add addition
        address administration admit adult advance advantage adventure advice advise affect afford
        afraid after afternoon again against age agency agenda agent ago agree agreement ahead aid aim
        air airport alarm album alcohol alive all allow almost alone along already also although always
        amazing ambition among amount analysis analyze ancient and anger angle angry animal announce
        annual another answer anxiety any anybody anyone anything anyway anywhere apart apartment
        apology apparent apparently appeal appear appearance apple application apply appreciate
        approach appropriate approve area argue argument arise arm around arrange arrive art article
        artist as ask asleep aspect assist assume at attack attempt attend attention attitude attract
        audience author available average avoid awake award aware away awesome awful baby back background
        bad bag balance ball bank base basic basically basis basket bathroom battery beach beautiful
        beauty because become bed bedroom before begin beginning behalf behave behavior behind believe
        belong below benefit best better between beyond big bill bird birth birthday bit black blame
        blank block blood blue board body book border born borrow both bottle bottom box boy brain branch
        brave bread break breakfast breathe bridge brief bright bring brother brown build building bus
        business busy but buy by calculate call camera campaign can candidate capital car card care career
        careful carefully carry case cash cat catch cause celebrate cell center central century certain
        certainly chair challenge chance change character charge cheap check child choice choose church
        city civil claim class clean clear clearly clever click climate close clothes cloud coach coast
        coffee cold collect college color come comfortable command comment common communicate community
        company compare complete completely computer concern condition conference confidence confirm
        connect connection consider contact contain continue control conversation cook cool copy corner
        correct cost could count country couple courage course court cover create creative culture cup
        current customer cut daily damage dance danger dangerous dark data date daughter day dead deal
        dear death debate decide decision deep deeply define degree delay deliver demand department depend
        describe description design desire desk despite detail develop development device dictionary die
        difference different difficult difficulty dinner direction director discover discuss discussion
        disease do doctor document dog door down draw dream dress drink drive drop during each early earn
        earth east easy eat economic economy education effect effective effort egg eight either elderly
        elect election electricity else email emotion emotional employee empty end enemy energy engine
        enjoy enough enter entire environment equal especially establish even evening event ever every
        everybody everyone everything everywhere evidence exact exactly example excellent except exchange
        excited excitement exercise exist expect experience experiment expert explain explanation express
        extend extra eye face fact factor fail fair fall family famous far farm fast father fault favorite
        fear feature feel feeling few field fight figure fill film final finally finance find fine finger
        finish fire first fish fit five fix flag flat flight floor flower fly focus follow food foot for
        force foreign forget form former forward four free freedom fresh friend friendly from front fruit
        full fun function future gain game garden gas general generally generation gentle get girl give
        glad glass global go goal god gold good goodbye government great green ground group grow growth
        guess guest guide habit hair half hand handle happen happy hard hardly harm hat hate have he head
        health healthy hear heart heat heavy help helpful her here hero high highly hill him himself history
        hit hold hole holiday home honest hope hospital hot hotel hour house how however huge human hundred
        hungry husband idea identify identity if ignore image imagine impact important improve improvement
        in include income increase indeed independent indicate individual industry influence information
        ingredient initial inside insist install instance instead institution instruction interest interested
        interesting international internet interview into introduce introduction invent investment invite
        involve iron island issue it item its itself jacket job join joke journey joy judge jump just keep key
        keyboard kick kid kill kind king kitchen knee know knowledge known lab label labor lack lady lake land
        language large last late later latest laugh launch law lawyer lay lead leader learn learning least
        leave left leg legal lend length less lesson let letter level library lie life lift light like likely
        limit line link list listen little live local location lock long look lose loss lot loud love low luck
        lunch machine magazine main maintain major majority make man manage management manager many map mark
        market marriage married match material matter may maybe me meal mean meaning measure media medical
        medicine meet meeting member memory mental mention message method middle might mile military milk mind
        minute mirror miss mission mistake mix mobile model modern moment money month mood moon more morning
        most mother motion motor mountain mouse mouth move movement movie much music must my myself name narrow
        nation national natural nature near nearly necessary neck need negative neighbor neither network never
        new news newspaper next nice night nine no nobody noise none normal normally north nose not note nothing
        notice novel now nowhere number nurse object objective observe obtain obvious obviously occasion occupy
        occur ocean of off offer office officer official often oh oil okay old on once one online only open
        operate operation opinion opportunity opposite option or orange order ordinary organization organize
        original other otherwise our ourselves out outdoor outside over own owner pace page pain paint pair
        paper parent park part particular particularly partner party pass passenger past path patient pattern
        pay payment peace people per percent perfect perform performance perhaps period person personal
        personality phone photo photograph phrase physical pick picture piece place plan plane planet plant
        plastic plate play player pleasant please pleasure plenty plus pocket point police policy political
        politics poor popular population position positive possible possibly post potential power powerful
        practice prepare present president pressure pretty prevent previous price primary print private
        probably problem process produce product production prediction predict predictive predictor predicted professional professor profile program project
        promise promote proof proper properly property protect protection proud prove provide public publish
        pull purpose push put quality question quick quickly quiet quite race radio raise range rapid rare
        rate rather reach react read reader ready real reality realize really reason reasonable receive recent
        recently recipe recognize recommend record recover red reduce refer reflect refuse region regular
        regularly relationship relative relax release relevant reliable relief remain remember remind remove
        repeat replace reply report represent request require research resource respect respond response rest
        restaurant result return reveal review rich ride right rise risk road rock role room rough round route
        routine rule run safe safety same save say scene schedule school science scientific scientist score
        screen search season seat second secret section security see seek seem select selection self sell send
        senior sense sensitive sentence separate series serious seriously serve service session set settle
        seven several share she sheet shelf shift shine ship shirt shoe shoot shop shopping short shortly
        should shoulder show side sign signal significant similar simple simply since sing single sister sit
        site situation six size skill skin sky sleep slow slowly small smart smile smoke smooth so social society
        software soft soil soldier solution solve some somebody somehow someone something sometimes somewhat
        somewhere son song soon sorry sort sound source south space speak speaker special specific speech speed
        spend sport spread spring staff stage stand standard star start state statement station stay step still
        stock stomach stop store story straight strange strategy street strong structure student study stuff
        style subject success successful such suddenly suffer suggest suggestion summer sun support suppose
        sure surface system table take talk tall task taste teach teacher team technology telephone television
        tell temperature ten tend term terrible test text than thank thanks that the their them themselves then
        theory there therefore these they thing think thinking third this those though thought thousand threat
        three through throughout throw thus ticket time tiny title to today together tomorrow tonight too tool
        tooth top topic total touch tough tour toward town track trade tradition traditional traffic train
        training travel treat treatment tree trial trip trouble true truly trust truth try turn twelve twenty
        twice two type typical understand understanding unfortunately uniform union unique unit united universe
        university unless unlike unlikely until up update upon us use used useful user usual usually vacation
        valuable value various version very video view village visit voice vote wait wake walk wall want war
        warm warn wash watch water way we weak wear weather website wedding week weekend weight welcome well
        west wet what whatever wheel when whenever where whereas whether which while white who whole whom whose
        why wide wife wild will win wind window wish with within without woman wonder wonderful word work worker
        working world worry worth would write writer writing wrong yard year yellow yes yesterday yet you young
        your yourself you're can't don't isn't aren't didn't doesn't won't wouldn't shouldn't couldn't i'm i've
        i'll we're they're that's what's here's there's who's
        about it about you all right as soon as at least by the way for example in fact of course on time
        thank you very much looking forward good morning good night happy birthday how are you nice to meet you
        see you later take care have a good day have a nice day let me know no problem sounds good
        actually almost already always another anything anyone anything anywhere beautiful believe between
        business calendar camera carefully certainly challenge character chocolate church comfortable
        communicate community completely confidence convenient conversation curiosity definitely different
        difficult direction disappointed environment especially excellent exercise February February finally
        foreign forty friend friendly government grammar guarantee happened immediately important independent
        interesting knowledge library lightning medicine necessary neighbor occasionally opportunity
        particular performance personal personnel pronunciation psychology receive recommend restaurant
        Saturday separate similar sincerely successful surprise temperature tomorrow unfortunately Wednesday
        weird welcome
    """.trimIndent().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }.distinct()

    private val corrections = mapOf(
        "teh" to "the", "adn" to "and", "taht" to "that", "thier" to "their",
        "recieve" to "receive", "wierd" to "weird", "definately" to "definitely",
        "becuase" to "because", "dont" to "don't", "cant" to "can't",
        "wont" to "won't", "isnt" to "isn't", "im" to "I'm", "youre" to "you're",
        "thats" to "that's", "whats" to "what's", "helllo" to "hello",
        "goood" to "good", "beleive" to "believe", "addresss" to "address",
        "accomodate" to "accommodate", "seperate" to "separate", "occured" to "occurred",
        "untill" to "until", "goverment" to "government", "begining" to "beginning",
        "tomorow" to "tomorrow", "wich" to "which", "becouse" to "because",
        "freind" to "friend", "thier" to "their", "agian" to "again", "alot" to "a lot",
        "writting" to "writing", "comming" to "coming", "untill" to "until",
        "langauge" to "language", "predition" to "prediction", "teached" to "taught", "wierd" to "weird"
    )

    private val nextWords = mapOf(
        "how" to listOf("are", "is", "do"), "how are" to listOf("you", "they", "things"),
        "thank" to listOf("you"), "thank you" to listOf("for", "so", "very"),
        "i" to listOf("am", "think", "want"), "i am" to listOf("going", "here", "happy"),
        "i want" to listOf("to", "you", "this"), "i think" to listOf("that", "it", "you"),
        "see" to listOf("you", "the", "what"), "good" to listOf("morning", "work", "idea"),
        "are" to listOf("you", "we", "they"), "what" to listOf("is", "are", "do"),
        "what is" to listOf("your", "the", "it"), "have" to listOf("a", "to", "been"),
        "nice" to listOf("to", "work", "day"), "going" to listOf("to", "home", "well"),
        "looking" to listOf("for", "forward", "good"), "on my" to listOf("way"),
        "let me" to listOf("know", "see", "help"), "can you" to listOf("please", "help", "send"),
        "please" to listOf("help", "send", "let"), "i will" to listOf("be", "do", "let"),
        "have a" to listOf("good", "great", "nice"), "good morning" to listOf("how", "everyone"),
        "in the" to listOf("morning", "world", "future"), "one of" to listOf("the", "my", "those")
    )

    fun loadConfig(context: Context): SmartTypingConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return runCatching {
            val mode = runCatching {
                AutocorrectMode.valueOf(p.getString("autocorrect_mode", "BALANCED") ?: "BALANCED")
            }.getOrDefault(AutocorrectMode.BALANCED)
            SmartTypingConfig(
                suggestionsEnabled = p.getBoolean("suggestions", true),
                autocorrectEnabled = p.getBoolean("autocorrect", true),
                nextWordEnabled = p.getBoolean("next_word", true),
                personalDictionaryEnabled = p.getBoolean("personal_dictionary", true),
                wordCompletionEnabled = p.getBoolean("word_completion", true),
                spellingCheckEnabled = p.getBoolean("spelling_check", true),
                personalizedLearningEnabled = p.getBoolean("personalized_learning", true),
                autocorrectMode = mode
            )
        }.getOrDefault(SmartTypingConfig())
    }

    fun saveConfig(context: Context, config: SmartTypingConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("suggestions", config.suggestionsEnabled)
            .putBoolean("autocorrect", config.autocorrectEnabled)
            .putBoolean("next_word", config.nextWordEnabled)
            .putBoolean("personal_dictionary", config.personalDictionaryEnabled)
            .putBoolean("word_completion", config.wordCompletionEnabled)
            .putBoolean("spelling_check", config.spellingCheckEnabled)
            .putBoolean("personalized_learning", config.personalizedLearningEnabled)
            .putString("autocorrect_mode", config.autocorrectMode.name)
            .apply()
    }

    /** Words ordered from most to least frequent, loaded once from assets. */
    private class Lexicon(val words: List<String>) {
        val rank = HashMap<String, Int>(words.size * 2).apply { words.forEachIndexed { i, w -> put(w, i) } }
        val sorted = words.sorted()
        val byLength = words.take(20_000).groupBy { it.length }
    }

    @Volatile private var loaded: Pair<String, Lexicon>? = null
    @Volatile private var loading: String? = null
    private val empty = Lexicon(emptyList())

    /** Never blocks typing: returns an empty list until the active language has loaded. */
    private fun lexicon(context: Context): Lexicon {
        val code = Languages.active(context)
        val version = Languages.version(context, code)
        loaded?.let { if (it.first == version) return it.second }
        synchronized(this) {
            if (loading != version) {
                loading = version
                val app = context.applicationContext
                Thread {
                    val next = Lexicon(Languages.words(app, code))
                    synchronized(this) {
                        if (loading == version) {
                            spatialGlideDecoder = GlideDecoder(next.words.take(60_000))
                            loaded = version to next
                        }
                    }
                }.start()
            }
        }
        return empty
    }

    fun warmUp(context: Context) { lexicon(context) }

    private fun english(context: Context) = Languages.active(context) == "en"

    private fun isKnown(context: Context, lower: String) =
        lower in lexicon(context).rank || (english(context) && lower in dictionary) ||
            loadWords(context).any { it.equals(lower, true) }

    fun suggestions(context: Context, prefix: String, previousWords: String = ""): List<String> {
        val config = loadConfig(context)
        if (!config.suggestionsEnabled) return emptyList()
        val personal = if (config.personalDictionaryEnabled) loadWords(context) else emptySet()
        val clean = prefix.trim()
        if (clean.isEmpty()) {
            if (!config.nextWordEnabled) return emptyList()
            if (!english(context)) return if (previousWords.isBlank()) emptyList()
                else loadNextWords(context, previousWords).take(3)
            if (previousWords.isBlank()) return listOf("I", "The", "Thanks")
            return (nextWordSuggestions(context, previousWords, personal) + listOf("the", "and", "to"))
                .distinct().take(3)
        }
        val learned = if (config.personalizedLearningEnabled) loadFrequencies(context) else emptyMap()
        val lex = lexicon(context)
        val lower = clean.lowercase()
        val out = linkedSetOf<String>()
        // What was typed stays first when space would change it.
        val fixed = autocorrect(context, clean)
        if (fixed != clean) { out.add(clean); out.add(fixed) }
        if (config.wordCompletionEnabled) {
            val start = lex.sorted.binarySearch(lower).let { if (it < 0) -it - 1 else it }
            val completions = generateSequence(start) { it + 1 }
                .takeWhile { it < lex.sorted.size && lex.sorted[it].startsWith(lower) }
                .map { lex.sorted[it] }
            val own = (personal.asSequence() + learned.keys.asSequence())
                .filter { it.startsWith(lower, ignoreCase = true) }
            (completions + own).filter { it.length > lower.length }.distinct()
                .sortedBy { (lex.rank[it] ?: 5_000) / (1 + 4 * (learned[it.lowercase()] ?: 0)) }
                .take(3).forEach { out.add(matchCase(clean, it)) }
        }
        if (clean.length >= 3) spellingCandidates(context, clean, 3).forEach { out.add(matchCase(clean, it)) }
        emojiSuggestions(clean).firstOrNull()?.let { return out.take(2) + it }
        return out.take(3)
    }

    /**
     * Converts the sequence of keys crossed by a glide into likely dictionary words.
     * Low-confidence paths are rejected instead of being inserted as random letters.
     */
    @Volatile private var spatialGlideDecoder: GlideDecoder? = null

    /** Decode a glide from real touch coordinates and the current rendered key geometry. */
    fun decodeGlidePath(
        context: Context,
        x: FloatArray,
        y: FloatArray,
        centers: Map<Char, Pair<Float, Float>>,
        keyWidth: Float
    ): List<String> {
        lexicon(context)
        val decoder = spatialGlideDecoder ?: return emptyList()
        val boosts = HashMap<String, Float>()
        if (loadConfig(context).personalDictionaryEnabled) {
            loadWords(context).forEach { boosts[it.lowercase()] = 2f }
        }
        if (loadConfig(context).personalizedLearningEnabled) {
            loadFrequencies(context)?.forEach { (word, count) ->
                boosts[word.lowercase()] = 0.5f * kotlin.math.ln(1f + count)
            }
        }
        return decoder.decode(x, y, centers, keyWidth, boosts)
    }

    fun decodeGlidePath(context: Context, rawPath: String): List<String> {
        if (!english(context)) return emptyList()
        val path = rawPath.lowercase().filter { it in 'a'..'z' }
            .fold(StringBuilder()) { out, ch ->
                if (out.isEmpty() || out.last() != ch) out.append(ch)
                out
            }.toString()
        if (path.length !in 2..18) return emptyList()

        val personal = loadWords(context)
        val learned = loadFrequencies(context)
        val candidates = (dictionary + personal + learned.keys)
            .asSequence()
            .filter { it.length in 2..16 }
            .distinct()
            .mapNotNull { word ->
                val cutoff = maxOf(2, path.length / 3)
                val distance = editDistance(path, word.lowercase(), cutoff)
                if (distance > cutoff) null
                else Triple(word, distance, learned[word.lowercase()] ?: 0)
            }
            .sortedWith(compareBy<Triple<String, Int, Int>> { it.second }
                .thenByDescending { it.third }
                .thenBy { it.first.length })
            .take(3)
            .toList()

        if (candidates.isEmpty()) return emptyList()
        val best = candidates.first()
        val maxDistance = maxOf(2, path.length / 3)
        // Avoid making confident-looking guesses from arbitrary finger movement.
        if (best.second > maxDistance || best.second.toFloat() / maxOf(path.length, best.first.length) > 0.38f) {
            return emptyList()
        }
        return candidates.map { it.first.replaceFirstChar { ch -> ch.uppercase() } }
    }

    fun emojiSuggestions(prefix: String): List<String> {
        val key = prefix.trim().lowercase()
        if (key.length < 3) return emptyList()
        val matches = mapOf(
            "happy" to "😊", "smile" to "😊", "love" to "❤️", "heart" to "❤️",
            "sad" to "😢", "cry" to "😭", "laugh" to "😂", "lol" to "😂",
            "fire" to "🔥", "cool" to "😎", "party" to "🎉", "thanks" to "🙏",
            "thank" to "🙏", "good" to "👍", "ok" to "👌", "okay" to "👌",
            "coffee" to "☕", "food" to "🍔", "cat" to "🐱", "dog" to "🐶",
            "sleep" to "😴", "wow" to "😮", "idea" to "💡", "warning" to "⚠️"
        )
        return matches.filterKeys { key == it || key.startsWith(it) }
            .values.distinct().take(2)
    }

    fun nextWordSuggestions(context: Context, previousWords: String, personal: Set<String> = emptySet()): List<String> {
        val config = loadConfig(context)
        if (!config.nextWordEnabled) return emptyList()
        val learned = if (config.personalizedLearningEnabled) loadNextWords(context, previousWords) else emptyList()
        val contextWords = previousWords.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (contextWords.isEmpty()) return emptyList()
        val fallback = nextWords[contextWords.takeLast(2).joinToString(" ")]
            ?: contextWords.lastOrNull()?.let { nextWords[it] }
            ?: emptyList()
        return (learned + fallback)
            .distinct()
            .filter { it !in contextWords }
            .sortedWith(compareByDescending<String> { learned.indexOf(it).let { i -> if (i < 0) 0 else 100 - i } }
                .thenBy { it.length })
            .take(3)
    }

    fun recordWord(context: Context, word: String, previousWords: String = "") {
        val config = loadConfig(context)
        if (!config.personalizedLearningEnabled || !learningDataIsValid(context)) return
        val clean = word.trim().lowercase()
        if (clean.length < 2 || clean.length > 40 || clean.any { !isWordChar(it) && it != '\'' && it != '-' }) return
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val frequencies = loadFrequencies(context).toMutableMap()
        frequencies[clean] = ((frequencies[clean] ?: 0) + 1).coerceAtMost(500)
        val sorted = frequencies.entries.sortedByDescending { it.value }.take(8000)
        val freqJson = JSONObject()
        sorted.forEach { (key, value) -> freqJson.put(key, value) }
        val previous = previousWords.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }.takeLast(2)
        val contextKey = previous.joinToString(" ")
        val nextJson = runCatching {
            JSONObject(p.getString(BIGRAMS, "{}") ?: "{}")
        }.getOrDefault(JSONObject())
        if (contextKey.isNotBlank()) {
            val list = runCatching { nextJson.optJSONArray(contextKey) ?: JSONArray() }.getOrDefault(JSONArray())
            val counts = JSONObject()
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                counts.put(item.optString("word"), item.optInt("count"))
            }
            counts.put(clean, counts.optInt(clean) + 1)
            val ranked = counts.keys().asSequence().map { it to counts.optInt(it) }
                .sortedByDescending { it.second }.take(12)
            val newList = JSONArray()
            ranked.forEach { (next, count) ->
                newList.put(JSONObject().put("word", next).put("count", count))
            }
            nextJson.put(contextKey, newList)
        }
        p.edit().putString(FREQUENCIES, freqJson.toString()).putString(BIGRAMS, nextJson.toString()).apply()
    }

    fun spellingCandidates(context: Context, word: String, limit: Int = 3): List<String> {
        if (!loadConfig(context).spellingCheckEnabled) return emptyList()
        val clean = word.trim().lowercase()
        if (clean.length < 3 || lexicon(context).words.isEmpty() || isKnown(context, clean)) return emptyList()
        val lex = lexicon(context)
        val max = if (clean.length <= 6) 1 else 2
        return (clean.length - max..clean.length + max).asSequence()
            .flatMap { lex.byLength[it].orEmpty().asSequence() }
            .map { it to editDistance(clean, it, max) }
            .filter { it.second <= max }
            // Fewest edits, then same first letter, then the more common word.
            .sortedWith(compareBy<Pair<String, Int>> { it.second }
                .thenBy { it.first.first() != clean.first() }
                .thenBy { lex.rank[it.first] ?: Int.MAX_VALUE })
            .take(limit).map { it.first }.toList()
    }

    fun autocorrect(context: Context, word: String): String {
        val config = loadConfig(context)
        if (!config.autocorrectEnabled || word.isBlank()) return word
        val lower = word.lowercase()
        if (loadWords(context).any { it.equals(lower, true) }) return word
        if (english(context) && lower == "i") return "I"
        corrections[lower]?.takeIf { english(context) }?.let { return matchCase(word, it) }
        // Acronyms and mixed-case names are left as typed.
        if (lower.length < 3 || word.drop(1).any { it.isUpperCase() } || isKnown(context, lower)) return word
        if (config.autocorrectMode == AutocorrectMode.CONSERVATIVE) return word
        if ((loadFrequencies(context)[lower] ?: 0) >= 2) return word
        if (config.autocorrectMode == AutocorrectMode.BALANCED && lower.length < 4 && lower != "teh") return word
        val best = spellingCandidates(context, lower, 1).firstOrNull() ?: return word
        return matchCase(word, best)
    }

    fun addWord(context: Context, word: String) {
        if (!personalWordsDataIsValid(context)) return
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 40 || clean.any { !isWordChar(it) && it != '\'' && it != '-' }) return
        val words = loadWords(context).toMutableSet()
        words.add(clean)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(WORDS, JSONArray(words.toList()).toString()).apply()
    }

    fun removeWord(context: Context, word: String) {
        if (!personalWordsDataIsValid(context)) return
        val words = loadWords(context).toMutableSet()
        words.removeAll { it.equals(word, true) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(WORDS, JSONArray(words.toList()).toString()).apply()
    }

    fun personalWords(context: Context): List<String> = loadWords(context).sorted()

    fun clearLearning(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(FREQUENCIES).remove(BIGRAMS).apply()
    }

    private fun personalWordsDataIsValid(context: Context): Boolean = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(WORDS, "[]") ?: "[]"
        val array = JSONArray(raw)
        if (array.length() > 5000) return false
        for (i in 0 until array.length()) {
            val word = array.optString(i)
            if (word.length !in 2..40 || word.any { !isWordChar(it) && it != '\'' && it != '-' }) return false
        }
        true
    }.getOrDefault(false)

    private fun learningDataIsValid(context: Context): Boolean = runCatching {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val frequencies = JSONObject(prefs.getString(FREQUENCIES, "{}") ?: "{}")
        if (frequencies.length() > 10000) return false
        val frequencyKeys = frequencies.keys()
        while (frequencyKeys.hasNext()) {
            val word = frequencyKeys.next()
            if (word.length !in 2..40 || frequencies.optInt(word, -1) !in 0..500) return false
        }

        val bigrams = JSONObject(prefs.getString(BIGRAMS, "{}") ?: "{}")
        if (bigrams.length() > 5000) return false
        val keys = bigrams.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.isBlank() || key.length > 90) return false
            val list = bigrams.optJSONArray(key) ?: return false
            if (list.length() > 12) return false
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: return false
                val word = item.optString("word")
                if (word.length !in 2..40 || item.optInt("count", -1) < 0) return false
            }
        }
        true
    }.getOrDefault(false)

    private fun loadNextWords(context: Context, previousWords: String): List<String> {
        val key = previousWords.trim().lowercase().split(Regex("\\s+"))
            .filter { it.isNotBlank() }.takeLast(2).joinToString(" ")
        if (key.isBlank()) return emptyList()
        return loadBigrams(context)[key].orEmpty()
    }

    private fun loadBigrams(context: Context): Map<String, List<String>> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(BIGRAMS, "{}") ?: "{}"
        if (cachedBigramsRaw == raw) return cachedBigrams
        val parsed = runCatching {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val list = json.optJSONArray(key) ?: continue
                    put(key, (0 until list.length()).mapNotNull { index ->
                        list.optJSONObject(index)?.optString("word")?.takeIf(String::isNotBlank)
                    })
                }
            }
        }.getOrDefault(emptyMap())
        synchronized(this) {
            if (cachedBigramsRaw != raw) {
                cachedBigrams = parsed
                cachedBigramsRaw = raw
            }
            return cachedBigrams
        }
    }

    private fun loadFrequencies(context: Context): Map<String, Int> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(FREQUENCIES, "{}") ?: "{}"
        if (cachedFrequenciesRaw == raw) return cachedFrequencies
        val parsed = runCatching {
            val json = JSONObject(raw)
            json.keys().asSequence().associateWith { json.optInt(it) }
        }.getOrDefault(emptyMap())
        synchronized(this) {
            if (cachedFrequenciesRaw != raw) {
                cachedFrequencies = parsed
                cachedFrequenciesRaw = raw
            }
            return cachedFrequencies
        }
    }

    private fun loadWords(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(WORDS, "[]") ?: "[]"
        if (cachedWordsRaw == raw) return cachedWords
        val parsed = runCatching {
            val json = JSONArray(raw)
            (0 until json.length()).mapNotNull { json.optString(it).takeIf(String::isNotBlank) }.toSet()
        }.getOrDefault(emptySet())
        synchronized(this) {
            if (cachedWordsRaw != raw) {
                cachedWords = parsed
                cachedWordsRaw = raw
            }
            return cachedWords
        }
    }

    private fun matchCase(source: String, candidate: String): String =
        if (source.firstOrNull()?.isUpperCase() == true) candidate.replaceFirstChar { it.uppercase() } else candidate

    private fun editDistance(a: String, b: String, cutoff: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > cutoff) return cutoff + 1
        var older = IntArray(b.length + 1)
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in a.indices) {
            current[0] = i + 1
            var low = i + 1
            for (j in b.indices) {
                var v = minOf(current[j] + 1, previous[j + 1] + 1, previous[j] + if (a[i] == b[j]) 0 else 1)
                if (i > 0 && j > 0 && a[i] == b[j - 1] && a[i - 1] == b[j]) v = minOf(v, older[j - 1] + 1)
                current[j + 1] = v
                low = minOf(low, v)
            }
            if (low > cutoff) return cutoff + 1
            val spare = older; older = previous; previous = current; current = spare
        }
        return previous[b.length]
    }
}
