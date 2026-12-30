package com.keycraft.keyboard

/** Complete, ready-to-type layouts. A key is "x" or "x:y", where y is its corner flick. */
object KeyboardTemplates {
    private const val BOTTOM = "@symbols @switch_layout , @space . @enter"

    private val rows = mapOf(
        "QWERTY Pro" to listOf(
            "1 2 3 4 5 6 7 8 9 0", "q:% w:^ e:~ r:| t:[ y:] u:< i:> o:{ p:}",
            "a:@ s:# d:$ f:& g:- h:+ j:= k:( l:)", "@shift z:* x:\" c:' v:: b:; n:! m:? @backspace", BOTTOM
        ),
        "Corner Compact" to listOf(
            "q:1 w:2 e:3 r:4 t:5 y:6 u:7 i:8 o:9 p:0", "a:@ s:# d:$ f:& g:- h:+ j:= k:( l:)",
            "@shift z:* x:\" c:' v:: b:; n:! m:? @backspace", BOTTOM
        ),
        "Developer" to listOf(
            "@escape @tab { } [ ] ( ) < >", "q:1 w:2 e:3 r:4 t:5 y:6 u:7 i:8 o:9 p:0",
            "a:@ s:# d:$ f:_ g:- h:+ j:= k:/ l:\\", "@shift z:* x:\" c:' v:` b:; n:! m:? @backspace",
            "@symbols ; = @space . | @enter"
        ),
        "AZERTY Pro" to listOf(
            "a:1 z:2 e:3 r:4 t:5 y:6 u:7 i:8 o:9 p:0", "q:@ s:# d:€ f:& g:- h:+ j:= k:( l:) m:/",
            "@shift w:* x:\" c:' v:: b:; n:! @backspace", BOTTOM
        )
    )

    val names = rows.keys.toList()

    private val labels = mapOf(
        "@shift" to "⇧", "@backspace" to "⌫", "@enter" to "↵", "@space" to "space",
        "@symbols" to "?123", "@switch_layout" to "🌐", "@tab" to "⇥", "@escape" to "Esc"
    )

    fun create(name: String): UnifiedKeyboardLayout? = rows[name]?.let { build(name, "en", it) }

    private val languageCache = HashMap<String, UnifiedKeyboardLayout>()

    /** Null for English, which keeps the user's own layout. */
    fun forLanguage(code: String): UnifiedKeyboardLayout? {
        if (code == "en") return null
        return languageCache.getOrPut(code) {
            build(Languages.all[code] ?: code, code, languageRows(code))
        }
    }

    private fun latin(top: String, middle: String, low: String) =
        listOf(top, middle, "@shift $low @backspace", BOTTOM)

    private fun plain(vararg lines: String) =
        lines.dropLast(1) + "${lines.last()} @backspace" + BOTTOM

    private const val TOP = "q:1 w:2 e:3 r:4 t:5 y:6 u:7 i:8 o:9 p:0"
    private const val MIDDLE = "a s d f g h j k l"
    private const val LOW = "z x c v b n m"

    private fun languageRows(code: String): List<String> = when (code) {
        "es" -> latin("q:1 w:2 e:é r:4 t:5 y:6 u:ú i:í o:ó p:0", "a:á s d f g h j k l ñ", "z x c v:¿ b:¡ n m")
        "fr" -> latin("a:à z:2 e:é r:è t:ê y:6 u:ù i:î o:ô p:0", "q s d f g h j k l m", "w x c:ç v:’ b n")
        "de" -> latin("q:1 w:2 e:3 r:4 t:5 z:6 u:7 i:8 o:9 p:0 ü", "a s:ß d f g h j k l ö ä", "y x c v b n m")
        "pt" -> latin("q:1 w:2 e:é r:ê t:5 y:6 u:ú i:í o:ó p:ô", "a:á s:ã d:â f:à g h j k l", "z x c:ç v:õ b n m")
        "it" -> latin("q:1 w:2 e:è r:é t:5 y:6 u:ù i:ì o:ò p:0", "a:à s d f g h j k l", LOW)
        "tr" -> latin("q w e r t y u ı o p ğ ü", "a s d f g h j k l ş i", "z x c v b n m ö ç")
        "pl" -> latin("q:1 w:2 e:ę r:4 t:5 y:6 u:7 i:8 o:ó p:0", "a:ą s:ś d f g h j k l:ł", "z:ż x:ź c:ć v b n:ń m")
        "sv", "fi" -> latin("$TOP å", "$MIDDLE ö ä", LOW)
        "no" -> latin("$TOP å", "$MIDDLE ø æ", LOW)
        "da" -> latin("$TOP å", "$MIDDLE æ ø", LOW)
        "ru" -> plain("й ц у к е н г ш щ з х", "ф ы в а п р о л д ж э", "@shift я ч с м и т ь:ъ б ю")
        "uk" -> plain("й ц у к е н г ш щ з х ї", "ф і в а п р о л д ж є", "@shift я ч с м и т ь б ю:ґ")
        "bg" -> plain("я в е р т ъ у и о п ч", "а с д ф г х й к л ш щ", "@shift з ь ц ж б н м ю")
        "el" -> plain("ς ε:έ ρ τ υ:ύ θ ι:ί ο:ό π", "α:ά σ δ φ γ η:ή ξ κ λ", "@shift ζ χ ψ ω:ώ β ν μ")
        "he" -> plain("ק ר א ט ו ן ם פ", "ש ד ג כ ע י ח ל ך ף", "ז ס ב ה נ מ צ ת ץ")
        "ar" -> plain("ض ص ث ق ف غ ع ه خ ح ج", "ش س ي:ئ ب ل ا:أ ت ن م ك ط", "ذ ء ؤ ر ى:إ ة و ز ظ د")
        "fa" -> plain("ض ص ث ق ف غ ع ه خ ح ج چ", "ش س ی ب ل ا:آ ت ن م ک گ", "ظ ط ز ر ذ د پ و ژ")
        "ur" -> plain("ق و:ؤ ع ر:ڑ ت:ٹ ے ء ی:ئ ہ:ۃ پ", "ا:آ س:ص د:ڈ ف گ:غ ح:ھ ج:ض ک:خ ل", "ز:ذ ش:ژ چ:ث ط:ظ ب ن:ں م")
        "hi" -> plain("ौ:औ ै:ऐ ा:आ ी:ई ू:ऊ ब:भ ह:ङ ग:घ द:ध ज:झ ड:ढ", "ो:ओ े:ए ्:अ ि:इ ु:उ प:फ र:ऱ क:ख त:थ च:छ ट:ठ", "ं:ँ म:ण न:ञ व:ऴ ल:ळ स:श य:य़ ष:ऋ ृ:़")
        "bn" -> plain("ৌ:ঔ ৈ:ঐ া:আ ী:ঈ ূ:ঊ ব:ভ হ:ঙ গ:ঘ দ:ধ জ:ঝ ড:ঢ", "ো:ও ে:এ ্:অ ি:ই ু:উ প:ফ র:ৃ ক:খ ত:থ চ:ছ ট:ঠ", "ং:ঁ ম:ণ ন:ঞ ল স:শ য:য় ষ:ঋ")
        else -> latin(TOP, MIDDLE, LOW)
    }

    private fun build(name: String, language: String, definition: List<String>): UnifiedKeyboardLayout {
        val id = "builtin-" + name.lowercase().replace(' ', '-')
        val keys = definition.mapIndexed { r, line ->
            line.split(' ').mapIndexed { i, token ->
                // Some letters are two code points (base plus mark), so split at the colon.
                val at = token.indexOf(':', 1)
                val split = at > 0 && at < token.lastIndex
                val main = if (split) token.substring(0, at) else token
                UnifiedKey(
                    id = "$id-$r-$i",
                    label = labels[main] ?: main,
                    output = LegacyKeyOutputCodec.decode(main),
                    widthWeight = when (main) {
                        "@space" -> 4f
                        "@shift", "@backspace", "@enter", "@symbols" -> 1.5f
                        else -> 1f
                    },
                    directionalOutputs = if (split) mapOf(
                        UnifiedSwipeDirection.UP_RIGHT to LegacyKeyOutputCodec.decode(token.substring(at + 1))
                    ) else emptyMap(),
                    repeatPolicy = if (main.startsWith("@") && main != "@backspace" && main != "@space")
                        KeyRepeatPolicy.NEVER else KeyRepeatPolicy.DELAYED_REPEAT
                )
            }
        }
        return UnifiedKeyboardLayout(
            id = id, name = name, formFactor = KeyboardFormFactor.UNIVERSAL,
            layers = listOf(UnifiedKeyboardLayer("main", "Main", keys)), defaultLayerId = "main",
            languageTag = language, builtIn = true
        )
    }
}
