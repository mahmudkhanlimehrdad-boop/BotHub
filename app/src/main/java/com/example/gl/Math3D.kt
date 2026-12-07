package com.example.gl

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

class PerlinNoise(seed: Int = 42) {
    private val p = IntArray(512)

    init {
        val rng = Random(seed)
        val b = IntArray(256) { it }
        for (i in 255 downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = b[i]
            b[i] = b[j]
            b[j] = tmp
        }
        for (i in 0 until 512) {
            p[i] = b[i and 255]
        }
    }

    private fun fade(t: Float): Float = t * t * t * (t * (t * 6f - 15f) + 10f)

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun hash(i: Int, j: Int, k: Int): Float {
        return p[p[p[i and 255] + (j and 255)] + (k and 255)] / 127.5f - 1f
    }

    fun sample(xIn: Float, yIn: Float, zIn: Float): Float {
        val i = floor(xIn).toInt()
        val j = floor(yIn).toInt()
        val k = floor(zIn).toInt()
        val x = xIn - i
        val y = yIn - j
        val z = zIn - k
        val u = fade(x)
        val v = fade(y)
        val w = fade(z)
        return lerp(
            lerp(
                lerp(hash(i, j, k), hash(i + 1, j, k), u),
                lerp(hash(i, j + 1, k), hash(i + 1, j + 1, k), u),
                v
            ),
            lerp(
                lerp(hash(i, j, k + 1), hash(i + 1, j, k + 1), u),
                lerp(hash(i, j + 1, k + 1), hash(i + 1, j + 1, k + 1), u),
                v
            ),
            w
        )
    }
}

object Math3D {
    const val PIF = PI.toFloat()

    fun clamp(x: Float, a: Float = 0f, b: Float = 1f): Float = min(b, max(a, x))

    fun hyp(x: Float, y: Float): Float = sqrt(x * x + y * y)

    fun hyp(x: Float, y: Float, z: Float): Float = sqrt(x * x + y * y + z * z)

    fun smin(a: Float, b: Float, k: Float): Float {
        val h = max(k - abs(a - b), 0f) / k
        return min(a, b) - h * h * h * k / 6f
    }

    fun smax(a: Float, b: Float, k: Float): Float = -smin(-a, -b, k)

    fun hexRgb(hex: Int): FloatArray {
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        return floatArrayOf(r, g, b)
    }

    fun lerpRgb(a: FloatArray, b: FloatArray, t: Float): FloatArray = floatArrayOf(
        a[0] + (b[0] - a[0]) * t,
        a[1] + (b[1] - a[1]) * t,
        a[2] + (b[2] - a[2]) * t
    )

    fun weightedColor(rng: Random, vararg stops: Pair<Float, FloatArray>): FloatArray {
        var r = rng.nextFloat()
        for ((p, c) in stops) {
            r -= p
            if (r < 0f) return c
        }
        return stops.last().second
    }

    fun gaussian(rng: Random): Float {
        val u1 = rng.nextFloat() + 1e-9f
        val u2 = rng.nextFloat()
        return sqrt(-2f * ln(u1)) * cos(2f * PIF * u2)
    }
}
