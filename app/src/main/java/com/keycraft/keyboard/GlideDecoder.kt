package com.keycraft.keyboard

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/**
 * Spatial shape-writing decoder. It compares a sampled finger path with ideal
 * paths through real letter-key centers, then ranks candidates by word frequency.
 * Coordinates are normalized by key width, making scoring density-independent.
 */
class GlideDecoder(words: List<String>) {
    private class Entry(val word: String, val keys: String, val prior: Float)

    private fun entry(word: String, rank: Int): Entry? {
        val keys = StringBuilder()
        for (c in word.lowercase()) {
            if (c in 'a'..'z') {
                if (keys.isEmpty() || keys.last() != c) keys.append(c)
            } else if (c != '\'' && c != '-') return null
        }
        // The current built-in lexicon is alphabetically ordered, not frequency-ranked.
        // Keep its prior neutral; personal and learned-word boosts supply user-specific ranking.
        return if (keys.isEmpty()) null else Entry(word, keys.toString(), 0f)
    }

    private val entries = words.mapIndexedNotNull { rank, word -> entry(word, rank) }
    private val byFirst = entries.groupBy { it.keys.first() }
    private val known = entries.associateBy { it.word }

    fun decode(
        x: FloatArray,
        y: FloatArray,
        centers: Map<Char, Pair<Float, Float>>,
        keyWidth: Float,
        boosts: Map<String, Float> = emptyMap(),
        limit: Int = 4
    ): List<String> {
        if (x.size < 2 || x.size != y.size || keyWidth <= 0f) return emptyList()
        val gx = FloatArray(x.size) { x[it] / keyWidth }
        val gy = FloatArray(y.size) { y[it] / keyWidth }
        val length = pathLength(gx, gy)
        if (length < 0.6f) return emptyList()

        val keyX = FloatArray(26) { Float.NaN }
        val keyY = FloatArray(26) { Float.NaN }
        centers.forEach { (c, p) ->
            if (c in 'a'..'z') {
                keyX[c - 'a'] = p.first / keyWidth
                keyY[c - 'a'] = p.second / keyWidth
            }
        }
        val gesture = resample(gx, gy)
        val shape = normalize(gesture)
        val dense = resample(gx, gy, DENSE)

        fun near(c: Char, px: Float, py: Float, radius: Float): Boolean {
            val i = c - 'a'
            return !keyX[i].isNaN() && hypot(keyX[i] - px, keyY[i] - py) <= radius
        }

        val starts = ('a'..'z').filter { near(it, gx.first(), gy.first(), 1.4f) }
        val extra = boosts.keys.filter { it !in known }.mapNotNull { entry(it, 8000) }
        val candidates = starts.asSequence().flatMap { byFirst[it].orEmpty().asSequence() } +
            extra.asSequence().filter { it.keys.first() in starts }

        val best = ArrayList<Pair<String, Float>>()
        var worst = -Float.MAX_VALUE
        for (e in candidates) {
            val keys = e.keys
            if (keys.length < 2 || !near(keys.last(), gx.last(), gy.last(), 1.7f)) continue
            if (keys.any { keyX[it - 'a'].isNaN() }) continue
            val tx = FloatArray(keys.length) { keyX[keys[it] - 'a'] }
            val ty = FloatArray(keys.length) { keyY[keys[it] - 'a'] }
            val ideal = pathLength(tx, ty)
            if (ideal > length * 1.5f + 1.5f || ideal < length * 0.55f - 1.5f) continue

            val language = (boosts[e.word] ?: 0f) - LANGUAGE_WEIGHT * e.prior
            if (best.size == limit && language <= worst) continue

            val template = resample(tx, ty)
            var location = 0f
            var weight = 0f
            for (i in 0 until N) {
                val w = 1f + abs(i - (N - 1) / 2f) / N
                location += w * hypot(
                    gesture[2 * i] - template[2 * i],
                    gesture[2 * i + 1] - template[2 * i + 1]
                )
                weight += w
            }
            location /= weight
            var score = language - location * location / (2 * 0.55f * 0.55f)
            if (best.size == limit && score <= worst) continue

            val normalized = normalize(template)
            var form = 0f
            for (i in 0 until N) {
                form += hypot(
                    shape[2 * i] - normalized[2 * i],
                    shape[2 * i + 1] - normalized[2 * i + 1]
                )
            }
            form /= N
            score -= form * form / (2 * 0.14f * 0.14f)
            score -= MISS_WEIGHT * missed(dense, tx, ty)
            score -= 0.35f * (
                hypot(gx.first() - tx.first(), gy.first() - ty.first()) +
                    hypot(gx.last() - tx.last(), gy.last() - ty.last())
                )
            if (best.size < limit || score > worst) {
                best.removeAll { it.first == e.word }
                val at = best.indexOfFirst { it.second < score }
                best.add(if (at < 0) best.size else at, e.word to score)
                if (best.size > limit) best.removeAt(best.lastIndex)
                if (best.size == limit) worst = best.last().second
            }
        }

        val top = best.firstOrNull() ?: return emptyList()
        return if (top.second < MIN_SCORE) emptyList() else best.map { it.first }
    }

    /** Each successive letter must be visited later along the path. */
    private fun missed(dense: FloatArray, tx: FloatArray, ty: FloatArray): Float {
        var from = 0
        var total = 0f
        for (k in tx.indices) {
            var closest = Float.MAX_VALUE
            var at = from
            var i = from
            while (i < DENSE) {
                val d = hypot(dense[2 * i] - tx[k], dense[2 * i + 1] - ty[k])
                if (d < closest) {
                    closest = d
                    at = i
                }
                if (closest < 0.5f && d > closest + 0.6f) break
                i++
            }
            val over = max(0f, closest - 0.45f)
            total += min(over * over, 4f)
            from = (at + 1).coerceAtMost(DENSE - 1)
        }
        return total
    }

    private fun pathLength(x: FloatArray, y: FloatArray): Float {
        var sum = 0f
        for (i in 1 until x.size) sum += hypot(x[i] - x[i - 1], y[i] - y[i - 1])
        return sum
    }

    private fun resample(x: FloatArray, y: FloatArray, count: Int = N): FloatArray {
        val out = FloatArray(count * 2)
        val step = pathLength(x, y) / (count - 1)
        var segment = 1
        var before = 0f
        for (i in 0 until count) {
            val target = step * i
            var size = if (segment < x.size) {
                hypot(x[segment] - x[segment - 1], y[segment] - y[segment - 1])
            } else 0f
            while (segment < x.size - 1 && before + size < target) {
                before += size
                segment++
                size = hypot(x[segment] - x[segment - 1], y[segment] - y[segment - 1])
            }
            val a = min(segment - 1, x.size - 1)
            val b = min(segment, x.size - 1)
            val t = if (size > 0f) ((target - before) / size).coerceIn(0f, 1f) else 0f
            out[2 * i] = x[a] + (x[b] - x[a]) * t
            out[2 * i + 1] = y[a] + (y[b] - y[a]) * t
        }
        return out
    }

    private fun normalize(p: FloatArray): FloatArray {
        var minX = p[0]
        var maxX = p[0]
        var minY = p[1]
        var maxY = p[1]
        var cx = 0f
        var cy = 0f
        for (i in 0 until p.size / 2) {
            minX = min(minX, p[2 * i])
            maxX = max(maxX, p[2 * i])
            minY = min(minY, p[2 * i + 1])
            maxY = max(maxY, p[2 * i + 1])
            cx += p[2 * i]
            cy += p[2 * i + 1]
        }
        cx /= p.size / 2
        cy /= p.size / 2
        val scale = max(max(maxX - minX, maxY - minY), 1f)
        return FloatArray(p.size) {
            (p[it] - if (it % 2 == 0) cx else cy) / scale
        }
    }

    private companion object {
        const val N = 40
        const val DENSE = 96
        const val LANGUAGE_WEIGHT = 0.5f
        const val MISS_WEIGHT = 3f
        const val MIN_SCORE = -22f
    }
}
