package com.example.gl

import com.example.gl.Math3D.PIF
import com.example.gl.Math3D.gaussian
import com.example.gl.Math3D.hexRgb
import com.example.gl.Math3D.hyp
import com.example.gl.Math3D.lerpRgb
import com.example.gl.Math3D.smax
import com.example.gl.Math3D.smin
import com.example.gl.Math3D.weightedColor
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class ParticleLayerData(
    val restPositions: FloatArray,
    val baseColors: FloatArray,
    val litColors: FloatArray,
    val count: Int
)

data class SynapseFormConfig(
    val numSynapses: Int,
    val kNeighbors: Int,
    val maxRadius: Float,
    val rx0: Float,
    val ry0: Float,
    val rxTarget: Float,
    val ryTarget: Float,
    val tiltStrength: Float,
    val pointOpacityMult: Float
)

data class FormData(
    val points: ParticleLayerData,
    val synapses: ParticleLayerData,
    val linePairs: IntArray,
    val lineBaseColors: FloatArray,
    val lineLitColors: FloatArray,
    val config: SynapseFormConfig
)

data class DustData(
    val basePositions: FloatArray,
    val colorSets: Array<FloatArray>,
    val count: Int
)

private class FloatBufferBuilder(initialCapacity: Int) {
    var data = FloatArray(initialCapacity)
        private set
    var size = 0
        private set

    fun push3(x: Float, y: Float, z: Float) {
        if (size + 3 > data.size) {
            data = data.copyOf(data.size * 2)
        }
        data[size++] = x
        data[size++] = y
        data[size++] = z
    }

    fun pushColor(c: FloatArray) {
        push3(c[0], c[1], c[2])
    }

    fun toFloatArray(): FloatArray = data.copyOf(size)
}

object ParticleGenerators {

    fun generateFace(): ParticleLayerData {
        val rng = Random(101)
        val pos = FloatBufferBuilder(8100 * 3)
        val col = FloatBufferBuilder(8100 * 3)

        val cWhite = hexRgb(0xFFFEFF)
        val cCyan = hexRgb(0x00FEFE)
        val cTealEdge = hexRgb(0x01A391)
        val cMint = hexRgb(0x00FFD0)
        val cSky = hexRgb(0x01AAFF)

        for (r in 0 until 90) {
            for (q in 0 until 90) {
                val v = r / 89f * 2f - 1f
                val u = q / 89f * 2f - 1f
                val a = u * PIF / 2.6f
                val b = v * PIF / 2.8f
                val rr = 4f * (1.05f - 0.12f * v * v)
                var x = rr * sin(a)
                val y = 5f * sin(b)
                var z = rr * cos(a) * 0.72f

                if (v < -0.2f) x *= 1f - abs(v + 0.2f) * 0.45f
                var nose = false
                if (abs(a) < 0.26f && v > -0.25f && v < 0.45f) {
                    val k = cos((v - 0.1f) / 0.35f * PIF / 2f)
                    if (k > 0f) {
                        z += 1.15f * (1f - abs(a) / 0.26f) * k
                        nose = true
                    }
                }
                if (v > 0.5f) {
                    val t = (v - 0.5f) / 0.5f
                    z -= t * t * 0.45f
                }
                var ed = 9f
                for (s in intArrayOf(-1, 1)) {
                    ed = min(ed, hyp((u - 0.42f * s) / 0.22f, (v - 0.22f) / 0.14f))
                }
                if (ed < 0.85f) continue
                if (hyp(u / 0.34f, (v + 0.42f) / 0.06f) < 0.7f) continue

                if (v > -0.55f && v < -0.3f && abs(a) < 0.4f) {
                    z += (1f - abs(a) / 0.4f) * 0.25f * sin((v + 0.42f) * 10f)
                }

                pos.push3(
                    x + (rng.nextFloat() - 0.5f) * 0.015f,
                    y + (rng.nextFloat() - 0.5f) * 0.015f,
                    z + (rng.nextFloat() - 0.5f) * 0.015f
                )

                val c = when {
                    ed < 1.1f -> cWhite
                    nose -> cCyan
                    abs(u) > 0.85f || abs(v) > 0.85f -> cTealEdge
                    else -> weightedColor(rng, 0.35f to cMint, 0.35f to cCyan, 0.30f to cSky)
                }
                col.pushColor(c)
            }
        }
        val posArr = pos.toFloatArray()
        val colArr = col.toFloatArray()
        return ParticleLayerData(posArr, colArr, colArr, posArr.size / 3)
    }

    fun generateBrain(): FormData {
        val rng = Random(202)
        val nz = PerlinNoise(202)
        val pos = FloatBufferBuilder(21000 * 3)
        val baseCol = FloatBufferBuilder(21000 * 3)
        val litCol = FloatBufferBuilder(21000 * 3)

        val c00ffea = hexRgb(0x00FFEA)
        val ca7fefe = hexRgb(0xA7FEFE)
        val cfffeff = hexRgb(0xFFFEFF)
        val ceaffff = hexRgb(0xEAFFFF)
        val c01a2ff = hexRgb(0x01A2FF)
        val c00fefe = hexRgb(0x00FEFE)
        val cb6f7fe = hexRgb(0xB6F7FE)
        val c6bfcff = hexRgb(0x6BFCFF)
        val c0051fe = hexRgb(0x0051FE)
        val c0026b3 = hexRgb(0x0026B3)
        val c0189fe = hexRgb(0x0189FE)
        val ce9ccff = hexRgb(0xE9CCFF)
        val c1a3dfc = hexRgb(0x1A3DFC)
        val c01fedb = hexRgb(0x01FEDB)
        val ca0fef0 = hexRgb(0xA0FEF0)
        val c0163ff = hexRgb(0x0163FF)
        val cbafdfe = hexRgb(0xBAFDFE)
        val c01aeff = hexRgb(0x01AEFF)
        val c0055fe = hexRgb(0x0055FE)
        val c9ff4fe = hexRgb(0x9FF4FE)
        val ce0cdff = hexRgb(0xE0CDFF)

        fun gLobe(x: Float, y: Float, cx: Float, cy: Float, wx: Float, wy: Float, a: Float): Float {
            val dx = abs(x - cx) / wx
            val dy = abs(y - cy) / wy
            return if (dx < 1f && dy < 1f) a * cos(dx * PIF / 2f) * cos(dy * PIF / 2f) else 0f
        }

        fun warpX(x: Float, y: Float): Float {
            val s = y / 3f
            return 0.95f * x * (if (s < 0f) 1f + 0.42f * s else 1f - 0.12f * s * s)
        }

        fun warpZ(xWarped: Float, y: Float, z: Float): Float {
            var zz = 0.95f * z
            if (z > 0f) {
                zz += gLobe(xWarped, y, 0f, 0.2f, 0.65f, 0.6f, 1.85f) +
                    gLobe(xWarped, y, 0.85f, 0.9f, 0.5f, 0.5f, -0.55f) +
                    gLobe(xWarped, y, -0.85f, 0.9f, 0.5f, 0.5f, -0.55f) +
                    gLobe(xWarped, y, 0f, 0.9f, 1.5f, 0.4f, 0.45f) +
                    gLobe(xWarped, y, 0f, -1.5f, 0.6f, 0.5f, 0.65f) +
                    gLobe(xWarped, y, 1.25f, -0.1f, 0.5f, 0.5f, 0.35f) +
                    gLobe(xWarped, y, -1.25f, -0.1f, 0.5f, 0.5f, 0.35f)
            }
            return zz
        }

        val goldenAngle = PIF * (1f + sqrt(5f))

        // 15,000 Cortex points
        val nCortex = 15000
        for (i in 0 until nCortex) {
            val th = acos(1f - 2f * i / nCortex)
            val ph = goldenAngle * i
            var x = 3.3f * sin(th) * cos(ph)
            var y = 2.4f * cos(th) + 0.35f
            val z = 3.8f * sin(th) * sin(ph)
            if (z > 0f) {
                x *= 1f - z / 3.8f * 0.14f
                y *= 1f - z / 3.8f * 0.08f
            }
            if (z < -0.3f && y < 0.4f) {
                y += min(1f, (z + 0.3f) / -2.5f) * 0.95f
            }
            if (abs(x) > 0.8f && y > -0.6f && y < 0.8f && z > -0.8f && z < 1.4f) {
                x -= sign(x) * 0.12f * exp(-2f * (y - 0.1f) * (y - 0.1f))
            }
            x *= 1f - 0.28f * exp(-6f * x * x)

            var wx = warpX(x, y)
            var wy = y
            var wz = warpZ(wx, y, z)
            val len = hyp(wx, wy - 0.35f, wz).coerceAtLeast(1e-4f)
            val g = sin(nz.sample(0.55f * wx, 0.55f * wy, 0.55f * wz) * 13f +
                nz.sample(1.5f * wx, 1.5f * wy, 1.5f * wz) * 4.5f) * 0.28f
            wx += wx / len * g + (rng.nextFloat() - 0.5f) * 0.02f
            wy += (wy - 0.35f) / len * g + (rng.nextFloat() - 0.5f) * 0.02f
            wz += wz / len * g + (rng.nextFloat() - 0.5f) * 0.02f

            pos.push3(wx, wy, wz)
            if (g > 0.08f) {
                baseCol.pushColor(weightedColor(rng, 0.6f to c00ffea, 0.4f to ca7fefe))
                litCol.pushColor(weightedColor(rng, 0.7f to cfffeff, 0.3f to ceaffff))
            } else if (g > -0.05f) {
                baseCol.pushColor(weightedColor(rng, 0.5f to c01a2ff, 0.5f to c00fefe))
                litCol.pushColor(weightedColor(rng, 0.5f to cb6f7fe, 0.5f to c6bfcff))
            } else {
                baseCol.pushColor(weightedColor(rng, 0.6f to c0051fe, 0.4f to c0026b3))
                litCol.pushColor(weightedColor(rng, 0.5f to c0189fe, 0.3f to ce9ccff, 0.2f to c1a3dfc))
            }
        }

        // 4,000 Cerebellum points
        val nCereb = 4000
        for (i in 0 until nCereb) {
            val th = acos(1f - 2f * i / nCereb)
            val ph = goldenAngle * i
            val x = 1.85f * sin(th) * cos(ph)
            val y = 0.95f * cos(th) - 0.7f
            val z = 1.45f * sin(th) * sin(ph) - 1.4f
            var wx = warpX(x, y)
            var wy = y
            var wz = warpZ(wx, y, z)
            val f = sin(45f * wy + 1.8f * nz.sample(1.5f * wx, 3.5f * wy, 1.5f * wz)) * 0.08f
            val len = hyp(wx, wy + 0.7f, wz + 1.4f).coerceAtLeast(1e-4f)
            wx += wx / len * f
            wy += (wy + 0.7f) / len * f
            wz += (wz + 1.4f) / len * f
            pos.push3(wx, wy, wz)
            if (f > 0.02f) {
                baseCol.pushColor(c01fedb)
                litCol.pushColor(weightedColor(rng, 0.6f to cfffeff, 0.4f to ca0fef0))
            } else {
                baseCol.pushColor(c0163ff)
                litCol.pushColor(weightedColor(rng, 0.5f to c01a2ff, 0.5f to cbafdfe))
            }
        }

        // 2,000 Brainstem points
        val nStem = 2000
        for (i in 0 until nStem) {
            val lFrac = i / 2000f
            var a = rng.nextFloat() * 2f * PIF
            if (rng.nextFloat() < 0.85f) {
                a = round(a / (PIF / 3f)) * (PIF / 3f)
            }
            val r = 0.45f * (1f - 0.95f * lFrac) + sin(6f * a) * 0.04f
            pos.push3(r * cos(a), -0.9f - 2.2f * lFrac, r * sin(a) - 0.15f * lFrac)
            baseCol.pushColor(weightedColor(rng, 0.4f to c01aeff, 0.4f to c0055fe, 0.2f to c00ffea))
            litCol.pushColor(weightedColor(rng, 0.4f to cfffeff, 0.4f to c9ff4fe, 0.2f to ce0cdff))
        }

        val pts = ParticleLayerData(
            pos.toFloatArray(),
            baseCol.toFloatArray(),
            litCol.toFloatArray(),
            pos.size / 3
        )

        val cfg = SynapseFormConfig(
            numSynapses = 280,
            kNeighbors = 3,
            maxRadius = 2.1f,
            rx0 = 0.15f,
            ry0 = PIF / 4.5f,
            rxTarget = 0.08f,
            ryTarget = -PIF / 4.5f,
            tiltStrength = 0.3f,
            pointOpacityMult = 0.9f
        )

        val c9bf6ff = hexRgb(0x9BF6FF)
        val cb7feff = hexRgb(0xB7FEFF)
        val cf2d9fe = hexRgb(0xF2D9FE)
        val cfed1fe = hexRgb(0xFED1FE)

        return buildFormData(
            rng = rng,
            pts = pts,
            cfg = cfg,
            synBase = { cfffeff },
            synLit = { weightedColor(rng, 0.6f to cfffeff, 0.2f to cb7feff, 0.2f to cf2d9fe) },
            lineBase = { c00fefe to c0055fe },
            lineLit = {
                val r = rng.nextFloat()
                when {
                    r < 0.4f -> cfffeff to c9bf6ff
                    r < 0.7f -> c9bf6ff to cfed1fe
                    else -> c01a2ff to cfffeff
                }
            }
        )
    }

    private fun boneSdf(x: Float, y: Float, z: Float): Float {
        val ay = min(abs(y), 3.8f)
        val t = ay / 3.8f
        val t2 = t * t
        val t6 = t2 * t2 * t2
        var d = hyp(x, z, y - sign(y) * ay) - (0.48f + 0.12f * t2 + 0.3f * t6)
        for (sx in floatArrayOf(-0.6f, 0.6f)) {
            for (sy in floatArrayOf(-3.7f, 3.7f)) {
                d = smin(d, hyp(x - sx, y - sy, z) - 0.78f, 0.65f)
            }
        }
        return d
    }

    fun generateBone(): FormData {
        val rng = Random(303)
        val nz = PerlinNoise(303)
        val pos = FloatBufferBuilder(12000 * 3)
        val baseCol = FloatBufferBuilder(12000 * 3)
        val litCol = FloatBufferBuilder(12000 * 3)

        val cfe1b40 = hexRgb(0xFE1B40)
        val cff002d = hexRgb(0xFF002D)
        val cfe4c6c = hexRgb(0xFE4C6C)
        val cff0123 = hexRgb(0xFF0123)
        val cfe3354 = hexRgb(0xFE3354)
        val cfffeff = hexRgb(0xFFFEFF)
        val cfe8192 = hexRgb(0xFE8192)
        val cff0000 = hexRgb(0xFF0000)

        val eps = 0.005f
        for (i in 0 until 12000) {
            var x: Float
            var y: Float
            var z: Float
            val r = rng.nextFloat()
            if (r < 0.5f) {
                y = (rng.nextFloat() * 2f - 1f) * 3.4f
                val t = abs(y) / 3.8f
                val t2 = t * t
                val t6 = t2 * t2 * t2
                val rad = 0.48f + 0.12f * t2 + 0.3f * t6
                val a = rng.nextFloat() * 2f * PIF
                x = rad * cos(a)
                z = rad * sin(a)
            } else {
                val th = rng.nextFloat() * 2f * PIF
                val ph = acos(2f * rng.nextFloat() - 1f)
                x = (if (rng.nextFloat() < 0.5f) -0.6f else 0.6f) + 0.78f * sin(ph) * cos(th)
                y = (if (r < 0.75f) 3.7f else -3.7f) + 0.78f * cos(ph)
                z = 0.78f * sin(ph) * sin(th)
            }
            val tg = -0.12f + nz.sample(x * 0.9f, y * 0.9f, z * 0.9f) * 0.18f
            for (k in 0 until 2) {
                val d = boneSdf(x, y, z)
                val gx = boneSdf(x + eps, y, z) - boneSdf(x - eps, y, z)
                val gy = boneSdf(x, y + eps, z) - boneSdf(x, y - eps, z)
                val gz = boneSdf(x, y, z + eps) - boneSdf(x, y, z - eps)
                val gl = hyp(gx, gy, gz).coerceAtLeast(1e-5f)
                val step = d - tg
                x -= (gx / gl) * step
                y -= (gy / gl) * step
                z -= (gz / gl) * step
            }
            pos.push3(x, y, z)
            baseCol.pushColor(weightedColor(rng, 0.4f to cfe1b40, 0.4f to cff002d, 0.2f to cfe4c6c))
            litCol.pushColor(weightedColor(rng, 0.5f to cff0123, 0.3f to cfe3354, 0.2f to cfffeff))
        }

        val pts = ParticleLayerData(
            pos.toFloatArray(),
            baseCol.toFloatArray(),
            litCol.toFloatArray(),
            12000
        )

        val cfg = SynapseFormConfig(
            numSynapses = 180,
            kNeighbors = 3,
            maxRadius = 2.4f,
            rx0 = 0.1f,
            ry0 = PIF / 6f,
            rxTarget = 0.1f,
            ryTarget = PIF / 6f,
            tiltStrength = 0.35f,
            pointOpacityMult = 0.95f
        )

        return buildFormData(
            rng = rng,
            pts = pts,
            cfg = cfg,
            synBase = { cfe1b40 },
            synLit = { weightedColor(rng, 0.5f to cfffeff, 0.35f to cfe1b40, 0.15f to cfe8192) },
            lineBase = { cff002d to cfe3354 },
            lineLit = { if (rng.nextFloat() < 0.5f) cfffeff to cff0000 else cfe1b40 to cfe8192 }
        )
    }

    private fun skullSdf(x: Float, y: Float, z: Float): Float {
        var d = smin(
            hyp(1.15f * x, y - 1.25f, 0.95f * z) - 3.25f,
            hyp(1.35f * x, y + 0.15f, z - 0.95f) - 1.95f,
            0.8f
        )
        val v = 1f - maxOf(0f, (-y - 0.8f) * 0.18f)
        d = smin(d, hyp(1.4f * x / v, y + 1.85f, z - 0.65f) - 1.6f, 0.85f)
        d = smin(d, hyp(abs(x) - 1.8f, y - 0.05f, z - 0.7f) - 0.75f, 0.55f)
        d = smax(d, -(hyp((abs(x) - 1.1f) / 1.1f, (y - 0.55f) / 1.35f, z - 1.8f) - 0.85f), 0.25f)
        return smax(d, -(hyp(x / 2.1f, (y + 0.35f) / 1.25f, z - 1.9f) - 0.55f), 0.18f)
    }

    private fun eyeMask(x: Float, y: Float, z: Float): Float =
        hyp(abs(x) - 1.05f, 1.1401754f * (y - 0.6f), z - 1.8f) // sqrt(1.3) = 1.1401754

    private fun noseMask(x: Float, y: Float, z: Float): Float =
        hyp(1.3416408f * x, 1.0488088f * (y + 0.35f), z - 1.9f) // sqrt(1.8), sqrt(1.1)

    fun generateSkull(): FormData {
        val rng = Random(404)
        val nz = PerlinNoise(404)
        val pos = FloatBufferBuilder(12000 * 3)
        val baseCol = FloatBufferBuilder(12000 * 3)
        val litCol = FloatBufferBuilder(12000 * 3)

        val cf0ebdd = hexRgb(0xF0EBDD)
        val cfffeff = hexRgb(0xFFFEFF)
        val c9d4edd = hexRgb(0x9D4EDD)
        val cc67dfe = hexRgb(0xC67DFE)
        val ce1aaff = hexRgb(0xE1AAFF)
        val cfe01a0 = hexRgb(0xFE01A0)
        val cfe5c8b = hexRgb(0xFE5C8B)
        val cff017e = hexRgb(0xFF017E)
        val cff80df = hexRgb(0xFF80DF)
        val c7a2dbe = hexRgb(0x7A2DBE)

        val eps = 0.005f
        var it = 0
        while (pos.size < 36000 && it++ < 600000) {
            var x = (rng.nextFloat() * 2f - 1f) * 3.75f
            var y = -3.2f + rng.nextFloat() * 7.4f
            var z = (rng.nextFloat() * 2f - 1f) * 3.25f

            if (eyeMask(x, y, z) < 0.82f ||
                noseMask(x, y, z) < 0.52f ||
                (rng.nextFloat() < 0.6f && z > 1.2f && y > -1.7f && y < -1.4f && abs(x) < 1.3f)
            ) continue
            if (skullSdf(x, y, z) >= 0.85f) continue

            val tg = -0.12f + nz.sample(x, y, z) * 0.16f
            for (k in 0 until 4) {
                val d = skullSdf(x, y, z)
                val gx = skullSdf(x + eps, y, z) - skullSdf(x - eps, y, z)
                val gy = skullSdf(x, y + eps, z) - skullSdf(x, y - eps, z)
                val gz = skullSdf(x, y, z + eps) - skullSdf(x, y, z - eps)
                val gl = hyp(gx, gy, gz).coerceAtLeast(1e-5f)
                val step = (d - tg) * 0.85f
                x -= (gx / gl) * step
                y -= (gy / gl) * step
                z -= (gz / gl) * step
            }
            if (eyeMask(x, y, z) < 0.55f || noseMask(x, y, z) < 0.35f) continue

            pos.push3(x, y, z)
            if (z > 1.25f && y > -1.75f && y < -0.95f && abs(x) < 1.35f) {
                baseCol.pushColor(cf0ebdd)
                litCol.pushColor(cfffeff)
            } else {
                baseCol.pushColor(weightedColor(rng, 0.45f to c9d4edd, 0.35f to cc67dfe, 0.20f to ce1aaff))
                litCol.pushColor(weightedColor(rng, 0.50f to cfe01a0, 0.35f to cfe5c8b, 0.15f to cfffeff))
            }
        }

        val pts = ParticleLayerData(
            pos.toFloatArray(),
            baseCol.toFloatArray(),
            litCol.toFloatArray(),
            pos.size / 3
        )

        val cfg = SynapseFormConfig(
            numSynapses = 220,
            kNeighbors = 2,
            maxRadius = 1.95f,
            rx0 = 0.05f,
            ry0 = -PIF / 6f,
            rxTarget = 0.05f,
            ryTarget = -PIF / 6f,
            tiltStrength = 0.35f,
            pointOpacityMult = 0.95f
        )

        return buildFormData(
            rng = rng,
            pts = pts,
            cfg = cfg,
            synBase = { c9d4edd },
            synLit = { weightedColor(rng, 0.4f to cfffeff, 0.3f to cff017e, 0.3f to cff80df) },
            lineBase = { c7a2dbe to c9d4edd },
            lineLit = { if (rng.nextFloat() < 0.5f) cfffeff to cff017e else ce1aaff to cfe5c8b }
        )
    }

    private fun buildFormData(
        rng: Random,
        pts: ParticleLayerData,
        cfg: SynapseFormConfig,
        synBase: () -> FloatArray,
        synLit: () -> FloatArray,
        lineBase: () -> Pair<FloatArray, FloatArray>,
        lineLit: () -> Pair<FloatArray, FloatArray>
    ): FormData {
        val ns = cfg.numSynapses
        val synPos = FloatArray(ns * 3)
        val synBaseCol = FloatArray(ns * 3)
        val synLitCol = FloatArray(ns * 3)
        val n = pts.count

        for (i in 0 until ns) {
            val j = rng.nextInt(n)
            synPos[i * 3] = pts.restPositions[j * 3]
            synPos[i * 3 + 1] = pts.restPositions[j * 3 + 1]
            synPos[i * 3 + 2] = pts.restPositions[j * 3 + 2]
            val sb = synBase()
            synBaseCol[i * 3] = sb[0]
            synBaseCol[i * 3 + 1] = sb[1]
            synBaseCol[i * 3 + 2] = sb[2]
            val sl = synLit()
            synLitCol[i * 3] = sl[0]
            synLitCol[i * 3 + 1] = sl[1]
            synLitCol[i * 3 + 2] = sl[2]
        }

        val pairsList = ArrayList<Int>(ns * cfg.kNeighbors * 2)
        val candidates = ArrayList<Pair<Float, Int>>(32)
        for (i in 0 until ns) {
            candidates.clear()
            val xi = synPos[i * 3]
            val yi = synPos[i * 3 + 1]
            val zi = synPos[i * 3 + 2]
            for (j in 0 until ns) {
                if (j != i) {
                    val d = hyp(xi - synPos[j * 3], yi - synPos[j * 3 + 1], zi - synPos[j * 3 + 2])
                    if (d < cfg.maxRadius) {
                        candidates.add(d to j)
                    }
                }
            }
            candidates.sortBy { it.first }
            val limit = min(cfg.kNeighbors, candidates.size)
            for (m in 0 until limit) {
                pairsList.add(i)
                pairsList.add(candidates[m].second)
            }
        }

        val pairs = pairsList.toIntArray()
        val lb = FloatArray(pairs.size * 3)
        val ll = FloatArray(pairs.size * 3)
        for (k in pairs.indices step 2) {
            val (b1, b2) = lineBase()
            lb[k * 3] = b1[0]; lb[k * 3 + 1] = b1[1]; lb[k * 3 + 2] = b1[2]
            lb[(k + 1) * 3] = b2[0]; lb[(k + 1) * 3 + 1] = b2[1]; lb[(k + 1) * 3 + 2] = b2[2]

            val (l1, l2) = lineLit()
            ll[k * 3] = l1[0]; ll[k * 3 + 1] = l1[1]; ll[k * 3 + 2] = l1[2]
            ll[(k + 1) * 3] = l2[0]; ll[(k + 1) * 3 + 1] = l2[1]; ll[(k + 1) * 3 + 2] = l2[2]
        }

        return FormData(
            points = pts,
            synapses = ParticleLayerData(synPos, synBaseCol, synLitCol, ns),
            linePairs = pairs,
            lineBaseColors = lb,
            lineLitColors = ll,
            config = cfg
        )
    }

    fun generateDust(): DustData {
        val rng = Random(505)
        val dn = 14000
        val dbase = FloatArray(dn * 3)
        val sets = Array(4) { FloatArray(dn * 3) }

        val c1 = hexRgb(0x00FEC9)
        val c2 = hexRgb(0x072D30)
        val mid = lerpRgb(c1, c2, 0.45f)

        val cWhite = hexRgb(0xFFFEFF)
        val qPalettes = arrayOf(
            arrayOf(hexRgb(0xC9FAFF), hexRgb(0x00FFD4), hexRgb(0xE9CCFF), hexRgb(0x031C25)),
            arrayOf(hexRgb(0xFE4C6C), hexRgb(0xFE003C), hexRgb(0xCD0101), hexRgb(0x1A0102)),
            arrayOf(hexRgb(0xE1AAFF), hexRgb(0x9D4EDD), hexRgb(0xFF00AB), hexRgb(0x10011A))
        )

        for (i in 0 until dn) {
            val th = rng.nextFloat() * 2f * PIF
            val ph = acos(2f * rng.nextFloat() - 1f)
            var r = if (rng.nextFloat() < 0.55f) {
                15f * (0.55f + gaussian(rng) * 0.08f)
            } else {
                4.9f + (15f - 4.9f) * rng.nextFloat().pow(1.5f)
            }
            if (r < 4.9f) r = 4.9f

            dbase[i * 3] = r * sin(ph) * cos(th)
            dbase[i * 3 + 1] = r * cos(ph)
            dbase[i * 3 + 2] = r * sin(ph) * sin(th)

            val t = min(r / 15f, 1f)
            val c = if (t < 0.45f) lerpRgb(c1, mid, t / 0.45f) else lerpRgb(mid, c2, (t - 0.45f) / 0.55f)
            sets[0][i * 3] = (c[0] + (rng.nextFloat() - 0.5f) * 0.03f).coerceIn(0f, 1f)
            sets[0][i * 3 + 1] = (c[1] + (rng.nextFloat() - 0.5f) * 0.03f).coerceIn(0f, 1f)
            sets[0][i * 3 + 2] = (c[2] + (rng.nextFloat() - 0.5f) * 0.03f).coerceIn(0f, 1f)

            for (k in 0 until 3) {
                val q = qPalettes[k]
                val qc = weightedColor(
                    rng,
                    0.10f to cWhite,
                    0.30f to q[0],
                    0.30f to q[1],
                    0.15f to q[2],
                    0.15f to q[3]
                )
                sets[k + 1][i * 3] = qc[0]
                sets[k + 1][i * 3 + 1] = qc[1]
                sets[k + 1][i * 3 + 2] = qc[2]
            }
        }

        return DustData(dbase, sets, dn)
    }
}
