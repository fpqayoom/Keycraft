package com.keycraft.keyboard

/**
 * Built-in universal keyboard layouts.
 * Each token is a key output; letter tokens may use "letter:swipe-output".
 * Physical navigation/function keys use the pc: prefix.
 */
object KeyboardTemplates {
    private const val BOTTOM = "@symbols @tab , @space . @enter @switch_layout"
    private const val DEFAULT_BOTTOM = "@symbols . @space . @enter @switch_layout"

    private val rows = linkedMapOf(
        "QWERTY" to listOf(
            "1 2 3 4 5 6 7 8 9 0",
            "q:1 w:2 e:3 r:4 t:5 y:6 u:7 i:8 o:9 p:0",
            "a:@ s:# d:$ f:& g:- h:+ j:= k:( l:)",
            "@shift z:* x:\\ c:' v:: b:; n:! m:? @backspace",
            DEFAULT_BOTTOM
        ),
        "Directional" to listOf(
            "1 2 3 4 5 6 7 8 9 0",
            "q w e r t y u i o p",
            "a s d f g h j k l",
            "@shift z x c v b n m @backspace",
            "pc:DPAD_LEFT pc:DPAD_DOWN pc:DPAD_UP pc:DPAD_RIGHT",
            BOTTOM
        ),
        "Programmer" to listOf(
            "pc:ESC pc:TAB { } [ ] ( ) < >",
            "pc:F1 pc:F2 pc:F3 pc:F4 pc:F5 pc:F6 pc:F7 pc:F8 pc:F9 pc:F10 pc:F11 pc:F12",
            "q:1 w:2 e:3 r:4 t:5 y:6 u:7 i:8 o:9 p:0",
            "a:@ s:# d:$ f:_ g:- h:+ j:= k:/ l:\\\\",
            "@shift z:* x:\\ c:' v:` b:; n:! m:? @backspace",
            "ctrl alt pc:HOME pc:DPAD_LEFT pc:DPAD_DOWN pc:DPAD_UP pc:DPAD_RIGHT pc:MOVE_END",
            "pc:INSERT pc:PAGE_UP pc:PAGE_DOWN pc:FORWARD_DEL @space @enter",
            "pc:CAPS pc:SCROLL_LOCK pc:NUM pc:SYSRQ pc:BREAK",
            "pc:NUM7 pc:NUM8 pc:NUM9 pc:NUM_DIV pc:NUM4 pc:NUM5 pc:NUM6 pc:NUM_MUL",
            "pc:NUM1 pc:NUM2 pc:NUM3 pc:NUM_SUB pc:NUM0 pc:NUM_DOT pc:NUM_ENTER pc:NUM_ADD"
        ),
        "Compact" to listOf(
            "q:1 w:2 e:3 r:4 t:5 y:6 u:7 i:8 o:9 p:0",
            "a:@ s:# d:$ f:& g:- h:+ j:= k:( l:)",
            "@shift z:* x:\\ c:' v:: b:; n:! m:? @backspace",
            "pc:DPAD_LEFT pc:DPAD_DOWN pc:DPAD_UP pc:DPAD_RIGHT",
            BOTTOM
        )
    )

    val names: List<String> = rows.keys.toList()

    fun description(name: String): String = when (name) {
        "QWERTY" -> "Everyday typing with number flicks and a dedicated arrow cluster."
        "Directional" -> "A gesture-first layout with eight-way actions ready for customization."
        "Programmer" -> "Symbols, brackets, function keys, modifiers and cursor navigation."
        "Compact" -> "A shorter layout with essential directional controls."
        else -> "A universal editable keyboard layout."
    }

    private val labels = mapOf(
        "@shift" to "⇧", "@backspace" to "⌫", "@enter" to "↵", "@space" to "space",
        "@symbols" to "?123", "@switch_layout" to "🌐", "@tab" to "⇥", "@escape" to "Esc",
        "pc:ESC" to "Esc", "pc:TAB" to "Tab", "pc:DPAD_LEFT" to "←",
        "pc:DPAD_RIGHT" to "→", "pc:DPAD_UP" to "↑", "pc:DPAD_DOWN" to "↓",
        "pc:HOME" to "Home", "pc:MOVE_END" to "End", "pc:PAGE_UP" to "PgUp",
        "pc:PAGE_DOWN" to "PgDn", "pc:FORWARD_DEL" to "Del", "pc:INSERT" to "Ins",
        "pc:CAPS" to "Caps", "pc:SCROLL_LOCK" to "ScrLk", "pc:NUM" to "Num",
        "pc:SYSRQ" to "PrtSc", "pc:BREAK" to "Break"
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
        "es" -> latin("q:1 w:2 e:é r:4 t:5 y:6 u:7 i:í o:ó p:0", "a:á s d f g h j k l ñ", "z x c v:¿ b:¡ n m")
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
                // A pc: prefix is a physical key, not a directional-output separator.
                val at = token.indexOf(':', 1)
                val split = at > 0 && at < token.lastIndex && !token.startsWith("pc:", ignoreCase = true)
                val main = if (split) token.substring(0, at) else token
                val extra = if (split) token.substring(at + 1) else null
                val directions = when {
                    extra != null -> mapOf(UnifiedSwipeDirection.UP_RIGHT to LegacyKeyOutputCodec.decode(extra))
                    name == "Directional" && main.length == 1 && main[0].isLetter() -> {
                        val index = "qwertyuiopasdfghjklzxcvbnm".indexOf(main.lowercase()).coerceAtLeast(0)
                        val values = listOf("1", "2", "3", "4", "5", "6", "7", "8")
                        mapOf(
                            UnifiedSwipeDirection.UP to LegacyKeyOutputCodec.decode(values[index % 8]),
                            UnifiedSwipeDirection.UP_RIGHT to LegacyKeyOutputCodec.decode("@"),
                            UnifiedSwipeDirection.RIGHT to LegacyKeyOutputCodec.decode("#"),
                            UnifiedSwipeDirection.DOWN_RIGHT to LegacyKeyOutputCodec.decode("$"),
                            UnifiedSwipeDirection.DOWN to LegacyKeyOutputCodec.decode("&"),
                            UnifiedSwipeDirection.DOWN_LEFT to LegacyKeyOutputCodec.decode("-"),
                            UnifiedSwipeDirection.LEFT to LegacyKeyOutputCodec.decode("+"),
                            UnifiedSwipeDirection.UP_LEFT to LegacyKeyOutputCodec.decode("=")
                        )
                    }
                    else -> emptyMap()
                }
                UnifiedKey(
                    id = "$id-$r-$i",
                    label = labels[main] ?: if (main.startsWith("pc:F")) main.removePrefix("pc:") else main,
                    output = LegacyKeyOutputCodec.decode(main),
                    role = when {
                        main.startsWith("pc:F") -> UnifiedKeyRole.FUNCTION
                        main.startsWith("pc:DPAD") || main.startsWith("pc:HOME") || main.startsWith("pc:MOVE") || main.startsWith("pc:PAGE") -> UnifiedKeyRole.NAVIGATION
                        main.startsWith("pc:") || main in setOf("ctrl", "alt") -> UnifiedKeyRole.MODIFIER
                        main.startsWith("@") -> UnifiedKeyRole.ACTION
                        else -> UnifiedKeyRole.CHARACTER
                    },
                    widthWeight = when (main) {
                        "@space" -> 4f
                        "@shift", "@backspace", "@enter", "@symbols" -> 1.5f
                        else -> if (main.startsWith("pc:F")) 0.85f else 1f
                    },
                    directionalOutputs = directions,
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