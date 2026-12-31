package com.keycraft.keyboard

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device regression checks and a repeatable, non-gating suggestion latency sample.
 *
 * The benchmark logs median/p95 elapsed time for warmed calls on the device running the
 * instrumentation test. It intentionally does not assert a device-independent threshold.
 */
@RunWith(AndroidJUnit4::class)
class SmartTypingPerformanceTest {
    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun prepare() {
        context.getSharedPreferences("keycraft_languages", 0).edit()
            .putStringSet("enabled", setOf("en"))
            .putString("active", "en")
            .commit()
        context.getSharedPreferences("keycraft_smart_typing", 0).edit().clear().commit()
        SmartTypingEngine.saveConfig(context, SmartTypingConfig())
    }

    @After
    fun cleanup() {
        context.getSharedPreferences("keycraft_smart_typing", 0).edit().clear().commit()
    }

    @Test
    fun autocorrectHandlesKnownCommonTyposAndRespectsDisabledSetting() {
        assertEquals("the", SmartTypingEngine.autocorrect(context, "teh"))
        assertEquals("Because", SmartTypingEngine.autocorrect(context, "Becuase"))

        SmartTypingEngine.saveConfig(context, SmartTypingConfig(autocorrectEnabled = false))
        assertEquals("teh", SmartTypingEngine.autocorrect(context, "teh"))
    }

    @Test
    fun suggestionsKeepTypedPrefixAndOfferKnownCorrection() {
        val result = SmartTypingEngine.suggestions(context, "teh")
        assertTrue("Suggestions should retain the typed text", result.contains("teh"))
        assertTrue("Suggestions should include the correction", result.contains("the"))
    }

    @Test
    fun personalDictionaryWordIsPreservedByAutocorrect() {
        SmartTypingEngine.addWord(context, "KeyCraft")
        assertTrue(SmartTypingEngine.personalWords(context).any { it.equals("KeyCraft", true) })
        assertEquals("KeyCraft", SmartTypingEngine.autocorrect(context, "KeyCraft"))
    }

    @Test
    fun suggestionsCanBeDisabled() {
        SmartTypingEngine.saveConfig(context, SmartTypingConfig(suggestionsEnabled = false))
        assertTrue(SmartTypingEngine.suggestions(context, "hel").isEmpty())
    }

    @Test
    fun warmedSuggestionLatencyIsMeasuredAndReported() {
        SmartTypingEngine.warmUp(context)
        // Allow the asynchronous language lexicon warm-up to settle before sampling.
        val warmupDeadline = SystemClock.elapsedRealtime() + 5_000L
        while (SystemClock.elapsedRealtime() < warmupDeadline) {
            val sample = SmartTypingEngine.suggestions(context, "hel")
            if (sample.isNotEmpty()) break
            SystemClock.sleep(25L)
        }
        repeat(30) { SmartTypingEngine.suggestions(context, "hel", "how are") }

        val samples = LongArray(300) {
            val start = SystemClock.elapsedRealtimeNanos()
            SmartTypingEngine.suggestions(context, "hel", "how are")
            SystemClock.elapsedRealtimeNanos() - start
        }.sorted()

        val medianMs = samples[samples.size / 2] / 1_000_000.0
        val p95Ms = samples[(samples.size * 95 / 100).coerceAtMost(samples.lastIndex)] / 1_000_000.0
        android.util.Log.i(
            "KeyCraftBenchmark",
            "suggestions warmed n=${samples.size}, median=${"%.3f".format(medianMs)}ms, p95=${"%.3f".format(p95Ms)}ms"
        )
        assertTrue("Benchmark should collect samples", samples.isNotEmpty())
    }
}
