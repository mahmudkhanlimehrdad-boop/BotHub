package com.example.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.gl.Math3D.clamp
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private class GlLayer(
    val rest: FloatArray,
    val baseCol: FloatArray,
    val litCol: FloatArray,
    val count: Int,
    val pointSize: Float,
    val baseOpacity: Float
) {
    val off = FloatArray(rest.size)
    val curPos = rest.copyOf()
    val curCol = baseCol.copyOf()

    val posBuf: FloatBuffer = allocateDirectFloatBuffer(curPos.size)
    val colBuf: FloatBuffer = allocateDirectFloatBuffer(curCol.size)

    var posVboId = 0
    var colVboId = 0
    var colDirty = true

    init {
        posBuf.put(curPos).position(0)
        colBuf.put(curCol).position(0)
    }

    fun initVbo() {
        val vbos = IntArray(2)
        GLES20.glGenBuffers(2, vbos, 0)
        posVboId = vbos[0]
        colVboId = vbos[1]

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, curPos.size * 4, posBuf, GLES20.GL_DYNAMIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, colVboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, curCol.size * 4, colBuf, GLES20.GL_DYNAMIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun uploadPositions() {
        posBuf.clear()
        posBuf.put(curPos)
        posBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVboId)
        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, curPos.size * 4, posBuf)
    }

    fun uploadColorsIfDirty() {
        if (!colDirty) return
        colDirty = false
        colBuf.clear()
        colBuf.put(curCol)
        colBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, colVboId)
        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, curCol.size * 4, colBuf)
    }
}

private class GlLines(
    val pairs: IntArray,
    val baseCol: FloatArray,
    val litCol: FloatArray
) {
    val vertexCount = pairs.size
    val curPos = FloatArray(vertexCount * 3)
    val curCol = baseCol.copyOf()

    val posBuf: FloatBuffer = allocateDirectFloatBuffer(curPos.size)
    val colBuf: FloatBuffer = allocateDirectFloatBuffer(curCol.size)

    var posVboId = 0
    var colVboId = 0
    var colDirty = true

    init {
        colBuf.put(curCol).position(0)
    }

    fun initVbo() {
        val vbos = IntArray(2)
        GLES20.glGenBuffers(2, vbos, 0)
        posVboId = vbos[0]
        colVboId = vbos[1]

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, curPos.size * 4, posBuf, GLES20.GL_DYNAMIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, colVboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, curCol.size * 4, colBuf, GLES20.GL_DYNAMIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun syncFromSynapses(synPos: FloatArray) {
        for (k in pairs.indices) {
            val j = pairs[k] * 3
            curPos[k * 3] = synPos[j]
            curPos[k * 3 + 1] = synPos[j + 1]
            curPos[k * 3 + 2] = synPos[j + 2]
        }
        posBuf.clear()
        posBuf.put(curPos)
        posBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, posVboId)
        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, curPos.size * 4, posBuf)
    }

    fun uploadColorsIfDirty() {
        if (!colDirty) return
        colDirty = false
        colBuf.clear()
        colBuf.put(curCol)
        colBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, colVboId)
        GLES20.glBufferSubData(GLES20.GL_ARRAY_BUFFER, 0, curCol.size * 4, colBuf)
    }
}

private class GlForm(
    val pts: GlLayer,
    val syn: GlLayer,
    val lines: GlLines,
    val config: SynapseFormConfig
) {
    var rotX = config.rx0
    var rotY = config.ry0
    var scale = 0.1f
    var lit = -1f
}

private data class FormStage(
    val opacity: Float,
    val scale: Float,
    val visible: Boolean,
    val lit: Float
)

private fun allocateDirectFloatBuffer(floatCount: Int): FloatBuffer =
    ByteBuffer.allocateDirect(floatCount.coerceAtLeast(1) * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

class ParticleSceneRenderer : GLSurfaceView.Renderer {

    @Volatile
    var targetScrollProgress: Float = 0f

    @Volatile
    var pointerNx: Float = 0f

    @Volatile
    var pointerNy: Float = 0f

    @Volatile
    var pointerActive: Boolean = false

    private val pendingUploads = ConcurrentLinkedQueue<() -> Unit>()

    private var faceLayer: GlLayer? = null
    private var brainForm: GlForm? = null
    private var boneForm: GlForm? = null
    private var skullForm: GlForm? = null
    private var dustLayer: GlLayer? = null
    private var dustBase: FloatArray? = null
    private var dustColorSets: Array<FloatArray>? = null
    private val dustNoise = PerlinNoise(777)

    private var pointProgram = 0
    private var lineProgram = 0

    // Point shader locations
    private var pMvpLoc = 0
    private var pMvLoc = 0
    private var pPointScaleLoc = 0
    private var pOpacityLoc = 0
    private var pBoostLoc = 0
    private var pTexLoc = 0
    private var pPosAttr = 0
    private var pColAttr = 0

    // Line shader locations
    private var lMvpLoc = 0
    private var lOpacityLoc = 0
    private var lPosAttr = 0
    private var lColAttr = 0

    private var dotTexId = 0
    private var glowTexId = 0

    private var viewportW = 1
    private var viewportH = 1
    private var camZ = 24f

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val invVpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val invModelMatrix = FloatArray(16)
    private val mvMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var smoothedN = 0f
    private var lastDustN = -9f
    private var dustRotY = 0f
    private var faceRotX = 0f
    private var faceRotY = 0f

    private var tgtX = -9999f
    private var tgtY = -9999f
    private var tgtZ = -9999f

    private var startNanos = System.nanoTime()
    private var glReady = false

    fun setFaceData(data: ParticleLayerData) {
        val task = {
            val layer = GlLayer(data.restPositions, data.baseColors, data.litColors, data.count, 0.16f, 0.9f)
            layer.initVbo()
            faceLayer = layer
        }
        if (glReady) pendingUploads.add(task) else taskQueuePreGl.add(task)
    }

    fun setDustData(data: DustData) {
        val task = {
            dustBase = data.basePositions
            dustColorSets = data.colorSets
            val layer = GlLayer(
                data.basePositions.copyOf(),
                data.colorSets[0],
                data.colorSets[0],
                data.count,
                0.26f,
                0.95f
            )
            layer.initVbo()
            dustLayer = layer
        }
        if (glReady) pendingUploads.add(task) else taskQueuePreGl.add(task)
    }

    fun setBrainData(data: FormData) {
        val task = { brainForm = createGlForm(data) }
        if (glReady) pendingUploads.add(task) else taskQueuePreGl.add(task)
    }

    fun setBoneData(data: FormData) {
        val task = { boneForm = createGlForm(data) }
        if (glReady) pendingUploads.add(task) else taskQueuePreGl.add(task)
    }

    fun setSkullData(data: FormData) {
        val task = { skullForm = createGlForm(data) }
        if (glReady) pendingUploads.add(task) else taskQueuePreGl.add(task)
    }

    private val taskQueuePreGl = ConcurrentLinkedQueue<() -> Unit>()

    private fun createGlForm(data: FormData): GlForm {
        val pts = GlLayer(
            data.points.restPositions,
            data.points.baseColors,
            data.points.litColors,
            data.points.count,
            0.11f,
            data.config.pointOpacityMult
        )
        pts.initVbo()

        val syn = GlLayer(
            data.synapses.restPositions,
            data.synapses.baseColors,
            data.synapses.litColors,
            data.synapses.count,
            0.42f,
            1f
        )
        syn.initVbo()

        val lines = GlLines(data.linePairs, data.lineBaseColors, data.lineLitColors)
        lines.initVbo()

        return GlForm(pts, syn, lines, data.config)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(1f / 255f, 0f, 1f / 255f, 1f)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)

        pointProgram = createProgram(POINT_VERTEX_SHADER, POINT_FRAGMENT_SHADER)
        pMvpLoc = GLES20.glGetUniformLocation(pointProgram, "uMvp")
        pMvLoc = GLES20.glGetUniformLocation(pointProgram, "uMv")
        pPointScaleLoc = GLES20.glGetUniformLocation(pointProgram, "uPointScale")
        pOpacityLoc = GLES20.glGetUniformLocation(pointProgram, "uOpacity")
        pBoostLoc = GLES20.glGetUniformLocation(pointProgram, "uBoost")
        pTexLoc = GLES20.glGetUniformLocation(pointProgram, "uTex")
        pPosAttr = GLES20.glGetAttribLocation(pointProgram, "aPos")
        pColAttr = GLES20.glGetAttribLocation(pointProgram, "aCol")

        lineProgram = createProgram(LINE_VERTEX_SHADER, LINE_FRAGMENT_SHADER)
        lMvpLoc = GLES20.glGetUniformLocation(lineProgram, "uMvp")
        lOpacityLoc = GLES20.glGetUniformLocation(lineProgram, "uOpacity")
        lPosAttr = GLES20.glGetAttribLocation(lineProgram, "aPos")
        lColAttr = GLES20.glGetAttribLocation(lineProgram, "aCol")

        dotTexId = createSpriteTexture(isGlow = false)
        glowTexId = createSpriteTexture(isGlow = true)

        glReady = true
        while (true) {
            val task = taskQueuePreGl.poll() ?: break
            task()
        }
        startNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)

        val aspect = viewportW.toFloat() / viewportH.toFloat()
        camZ = if (aspect < 0.6f) 26.5f else 24f

        Matrix.perspectiveM(projMatrix, 0, 60f, aspect, 0.1f, 120f)
        Matrix.setLookAtM(viewMatrix, 0, 0f, 0f, camZ, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.invertM(invVpMatrix, 0, vpMatrix, 0)
    }

    override fun onDrawFrame(gl: GL10?) {
        while (true) {
            val task = pendingUploads.poll() ?: break
            task()
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        val t = (System.nanoTime() - startNanos) / 1_000_000_000f
        val p = targetScrollProgress
        smoothedN += (p - smoothedN) * 0.08f
        val n = smoothedN

        // Unproject active pointer onto z = 0 plane
        val active = pointerActive
        val px = if (active) pointerNx else 0f
        val py = if (active) pointerNy else 0f

        if (active) {
            val worldHit = unprojectToZZero(px, py)
            tgtX += (worldHit[0] - tgtX) * 0.1f
            tgtY += (worldHit[1] - tgtY) * 0.1f
            tgtZ += (worldHit[2] - tgtZ) * 0.1f
        } else {
            tgtX += (-9999f - tgtX) * 0.1f
            tgtY += (-9999f - tgtY) * 0.1f
            tgtZ += (-9999f - tgtZ) * 0.1f
        }

        // 1. Cosmic Dust (always visible)
        dustLayer?.let { dust ->
            val sc = 1f + n * 1.6f
            dustRotY += 0.001f
            val base = dustBase
            if (base != null) {
                val rest = dust.rest
                val s = 0.085f
                var i = 0
                while (i < rest.size) {
                    val x = base[i] * sc
                    val y = base[i + 1] * sc
                    val z = base[i + 2] * sc
                    rest[i] = x + dustNoise.sample(x * s, y * s, t * 0.25f) * 0.35f
                    rest[i + 1] = y + dustNoise.sample(x * s + 31.4f, y * s, t * 0.25f * 1.15f) * 0.35f
                    rest[i + 2] = z + dustNoise.sample(x * s, y * s + 59.2f, t * 0.25f * 0.9f + 7f) * 0.35f
                    i += 3
                }
            }
            updateDustColor(dust, n)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(dustRotY.toDouble()).toFloat(), 0f, 1f, 0f)
            val localTgt = worldToLocal(modelMatrix, tgtX, tgtY, tgtZ)
            repel(dust, localTgt[0], localTgt[1], localTgt[2], t, 9f, 7.5f, 0.55f, 5f, 3f, 0.08f)
            drawPoints(dust, modelMatrix, glowTexId, 0.95f, boost = 1.15f)
        }

        // 2. Face (N < 0.26)
        if (n < 0.26f) {
            faceLayer?.let { face ->
                val fScale = 1f + min(1f, n / 0.2f) * 6.5f
                val fOpacity = 0.9f * (1f - clamp((n - 0.1f) / 0.14f))
                faceRotX += (-py * 0.22f - faceRotX) * 0.06f
                faceRotY += (px * 0.22f - faceRotY) * 0.06f

                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.rotateM(modelMatrix, 0, Math.toDegrees(faceRotY.toDouble()).toFloat(), 0f, 1f, 0f)
                Matrix.rotateM(modelMatrix, 0, Math.toDegrees(faceRotX.toDouble()).toFloat(), 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, fScale, fScale, fScale)

                val localTgt = worldToLocal(modelMatrix, tgtX, tgtY, tgtZ)
                repel(face, localTgt[0], localTgt[1], localTgt[2], t, 6f, 3.2f, 0.35f, 7.5f, 4f, 0.12f)
                drawPoints(face, modelMatrix, dotTexId, fOpacity, boost = 1.25f)
            }
        }

        // 3. Brain (0.26 .. 0.64)
        brainForm?.let { form ->
            updateAndDrawForm(form, stage(n, 0.26f, 0.44f, 0.52f, 0.64f, 1.75f), px, py, t)
        }

        // 4. Bone (0.62 .. 0.92)
        boneForm?.let { form ->
            updateAndDrawForm(form, stage(n, 0.62f, 0.78f, 0.84f, 0.92f, 1.65f), px, py, t)
        }

        // 5. Skull (0.90 .. 1.0)
        skullForm?.let { form ->
            updateAndDrawForm(form, stage(n, 0.90f, 0.98f, 10f, 10f, 1.7f), px, py, t)
        }
    }

    private fun stage(n: Float, a: Float, b: Float, c: Float, d: Float, sh: Float): FormStage {
        var o = 0f
        var s = 0.1f
        if (n >= a && n < b) {
            o = (n - a) / (b - a)
            s = 0.1f + (sh - 0.1f) * o
        } else if (n >= b && n < c) {
            o = 1f
            s = sh
        } else if (n >= c && n < d) {
            val t = (n - c) / (d - c)
            o = 1f - t
            s = sh + 4.5f * t
        } else if (n >= d) {
            s = sh + 4.5f
        }
        return FormStage(o, s, n >= a && n < d, clamp((n - a) / (b - a)))
    }

    private fun updateAndDrawForm(form: GlForm, s: FormStage, px: Float, py: Float, t: Float) {
        if (!s.visible || s.opacity <= 0.001f) return
        form.scale = s.scale
        form.rotY += (form.config.ryTarget + px * form.config.tiltStrength - form.rotY) * 0.06f
        form.rotX += (form.config.rxTarget - py * form.config.tiltStrength - form.rotX) * 0.06f

        if (abs(s.lit - form.lit) > 0.001f) {
            form.lit = s.lit
            lerpColors(form.pts, s.lit)
            lerpColors(form.syn, s.lit)
            lerpLineColors(form.lines, s.lit)
        }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(form.rotY.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(form.rotX.toDouble()).toFloat(), 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, form.scale, form.scale, form.scale)

        val localTgt = worldToLocal(modelMatrix, tgtX, tgtY, tgtZ)
        repel(form.pts, localTgt[0], localTgt[1], localTgt[2], t, 6f, 3.2f, 0.35f, 7.5f, 4f, 0.12f)
        repel(form.syn, localTgt[0], localTgt[1], localTgt[2], t, 6f, 3.2f, 0.35f, 7.5f, 4f, 0.12f)

        drawLines(form.lines, form.syn.curPos, modelMatrix, 0.55f * s.opacity)
        drawPoints(form.pts, modelMatrix, dotTexId, form.config.pointOpacityMult * s.opacity, boost = 1.2f)
        drawPoints(form.syn, modelMatrix, glowTexId, s.opacity, boost = 1.35f)
    }

    private fun lerpColors(layer: GlLayer, t: Float) {
        val c = layer.curCol
        val b = layer.baseCol
        val l = layer.litCol
        for (i in c.indices) {
            c[i] = b[i] + (l[i] - b[i]) * t
        }
        layer.colDirty = true
    }

    private fun lerpLineColors(lines: GlLines, t: Float) {
        val c = lines.curCol
        val b = lines.baseCol
        val l = lines.litCol
        for (i in c.indices) {
            c[i] = b[i] + (l[i] - b[i]) * t
        }
        lines.colDirty = true
    }

    private fun updateDustColor(dust: GlLayer, n: Float) {
        if (abs(n - lastDustN) < 0.001f) return
        lastDustN = n
        val sets = dustColorSets ?: return
        var a = 0
        var b = 0
        var t = 0f
        when {
            n < 0.3f -> {}
            n < 0.45f -> {
                b = 1
                t = (n - 0.3f) / 0.15f
            }
            n < 0.62f -> {
                a = 1; b = 1
            }
            n < 0.82f -> {
                a = 1; b = 2
                t = (n - 0.62f) / 0.2f
            }
            n < 0.9f -> {
                a = 2; b = 2
            }
            n < 0.98f -> {
                a = 2; b = 3
                t = (n - 0.9f) / 0.08f
            }
            else -> {
                a = 3; b = 3
            }
        }
        val c = dust.curCol
        val setA = sets[a]
        val setB = sets[b]
        for (i in c.indices) {
            c[i] = setA[i] + (setB[i] - setA[i]) * t
        }
        dust.colDirty = true
    }

    private fun repel(
        layer: GlLayer,
        tx: Float,
        ty: Float,
        tz: Float,
        t: Float,
        rad: Float,
        aStrength: Float,
        bStrength: Float,
        freq: Float,
        waveFreq: Float,
        ease: Float
    ) {
        val r = layer.rest
        val o = layer.off
        val p = layer.curPos
        val radSq = rad * rad
        var i = 0
        val total = layer.count * 3
        while (i < total) {
            val dx = r[i] - tx
            val dy = r[i + 1] - ty
            val dz = r[i + 2] - tz
            val dSq = dx * dx + dy * dy + dz * dz
            var fx = 0f
            var fy = 0f
            var fz = 0f
            if (dSq < radSq && dSq > 1e-8f) {
                val d = sqrt(dSq)
                val k = 1f - d / rad
                val force = (k * k * aStrength + sin(t * freq + d * waveFreq) * bStrength * k) / d
                fx = dx * force
                fy = dy * force
                fz = dz * force
            }
            o[i] += (fx - o[i]) * ease
            o[i + 1] += (fy - o[i + 1]) * ease
            o[i + 2] += (fz - o[i + 2]) * ease
            p[i] = r[i] + o[i]
            p[i + 1] = r[i + 1] + o[i + 1]
            p[i + 2] = r[i + 2] + o[i + 2]
            i += 3
        }
    }

    private fun unprojectToZZero(ndcX: Float, ndcY: Float): FloatArray {
        val nearClip = floatArrayOf(ndcX, ndcY, -1f, 1f)
        val farClip = floatArrayOf(ndcX, ndcY, 1f, 1f)
        val nearWorld = FloatArray(4)
        val farWorld = FloatArray(4)
        Matrix.multiplyMV(nearWorld, 0, invVpMatrix, 0, nearClip, 0)
        Matrix.multiplyMV(farWorld, 0, invVpMatrix, 0, farClip, 0)

        val nw = if (abs(nearWorld[3]) > 1e-6f) nearWorld[3] else 1f
        val fw = if (abs(farWorld[3]) > 1e-6f) farWorld[3] else 1f

        val nx = nearWorld[0] / nw
        val ny = nearWorld[1] / nw
        val nz = nearWorld[2] / nw
        val fx = farWorld[0] / fw
        val fy = farWorld[1] / fw
        val fz = farWorld[2] / fw

        val dz = fz - nz
        val t = if (abs(dz) > 1e-6f) -nz / dz else 0f
        return floatArrayOf(nx + (fx - nx) * t, ny + (fy - ny) * t, 0f)
    }

    private fun worldToLocal(m: FloatArray, wx: Float, wy: Float, wz: Float): FloatArray {
        if (!Matrix.invertM(invModelMatrix, 0, m, 0)) {
            return floatArrayOf(wx, wy, wz)
        }
        val worldVec = floatArrayOf(wx, wy, wz, 1f)
        val localVec = FloatArray(4)
        Matrix.multiplyMV(localVec, 0, invModelMatrix, 0, worldVec, 0)
        return floatArrayOf(localVec[0], localVec[1], localVec[2])
    }

    private fun drawPoints(
        layer: GlLayer,
        model: FloatArray,
        texId: Int,
        opacity: Float,
        boost: Float
    ) {
        if (opacity <= 0.001f || layer.count == 0) return

        Matrix.multiplyMM(mvMatrix, 0, viewMatrix, 0, model, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, mvMatrix, 0)

        layer.uploadPositions()
        layer.uploadColorsIfDirty()

        GLES20.glUseProgram(pointProgram)
        GLES20.glUniformMatrix4fv(pMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(pMvLoc, 1, false, mvMatrix, 0)
        // Perspective attenuation matching Three.js PointsMaterial at fov=60
        val pointScale = layer.pointSize * (viewportH * 0.5f * 1.7320508f)
        GLES20.glUniform1f(pPointScaleLoc, pointScale)
        GLES20.glUniform1f(pOpacityLoc, opacity)
        GLES20.glUniform1f(pBoostLoc, boost)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(pTexLoc, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, layer.posVboId)
        GLES20.glEnableVertexAttribArray(pPosAttr)
        GLES20.glVertexAttribPointer(pPosAttr, 3, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, layer.colVboId)
        GLES20.glEnableVertexAttribArray(pColAttr)
        GLES20.glVertexAttribPointer(pColAttr, 3, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, layer.count)

        GLES20.glDisableVertexAttribArray(pPosAttr)
        GLES20.glDisableVertexAttribArray(pColAttr)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun drawLines(
        lines: GlLines,
        synPos: FloatArray,
        model: FloatArray,
        opacity: Float
    ) {
        if (opacity <= 0.001f || lines.vertexCount == 0) return

        Matrix.multiplyMM(mvMatrix, 0, viewMatrix, 0, model, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, mvMatrix, 0)

        lines.syncFromSynapses(synPos)
        lines.uploadColorsIfDirty()

        GLES20.glUseProgram(lineProgram)
        GLES20.glUniformMatrix4fv(lMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniform1f(lOpacityLoc, opacity)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, lines.posVboId)
        GLES20.glEnableVertexAttribArray(lPosAttr)
        GLES20.glVertexAttribPointer(lPosAttr, 3, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, lines.colVboId)
        GLES20.glEnableVertexAttribArray(lColAttr)
        GLES20.glVertexAttribPointer(lColAttr, 3, GLES20.GL_FLOAT, false, 0, 0)

        GLES20.glDrawArrays(GLES20.GL_LINES, 0, lines.vertexCount)

        GLES20.glDisableVertexAttribArray(lPosAttr)
        GLES20.glDisableVertexAttribArray(lColAttr)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun createSpriteTexture(isGlow: Boolean): Int {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val stops = if (!isGlow) {
            floatArrayOf(0f, 0.3f, 0.7f, 1f) to intArrayOf(
                0xFFFFFFFF.toInt(),
                0xCC00FFF0.toInt(),
                0x590096FF.toInt(),
                0x00000000
            )
        } else {
            floatArrayOf(0f, 0.25f, 0.5f, 0.8f, 1f) to intArrayOf(
                0xFFFFFFFF.toInt(),
                0xF2FFFFFF.toInt(),
                0x9900FFE6.toInt(),
                0x330064FF,
                0x00000000
            )
        }

        val grad = RadialGradient(32f, 32f, 32f, stops.second, stops.first, Shader.TileMode.CLAMP)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = grad
            style = Paint.Style.FILL
        }

        val outerPath = Path()
        if (!isGlow) {
            outerPath.moveTo(32f, 6f)
            outerPath.lineTo(58f, 32f)
            outerPath.lineTo(32f, 58f)
            outerPath.lineTo(6f, 32f)
            outerPath.close()
        } else {
            outerPath.moveTo(32f, 4f)
            outerPath.lineTo(60f, 32f)
            outerPath.lineTo(32f, 60f)
            outerPath.lineTo(4f, 32f)
            outerPath.close()
        }
        canvas.drawPath(outerPath, fillPaint)

        if (!isGlow) {
            val innerPath = Path().apply {
                moveTo(32f, 14f)
                lineTo(50f, 32f)
                lineTo(32f, 50f)
                lineTo(14f, 32f)
                close()
            }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xE6FFFFFF.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }
            canvas.drawPath(innerPath, strokePaint)
        }

        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return texIds[0]
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val POINT_VERTEX_SHADER = """
            uniform mat4 uMvp;
            uniform mat4 uMv;
            uniform float uPointScale;
            attribute vec3 aPos;
            attribute vec3 aCol;
            varying vec3 vCol;
            void main() {
                vCol = aCol;
                vec4 mvPos = uMv * vec4(aPos, 1.0);
                gl_Position = uMvp * vec4(aPos, 1.0);
                float dist = max(0.5, -mvPos.z);
                gl_PointSize = clamp(uPointScale / dist, 1.5, 96.0);
            }
        """

        private const val POINT_FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTex;
            uniform float uOpacity;
            uniform float uBoost;
            varying vec3 vCol;
            void main() {
                vec4 tex = texture2D(uTex, gl_PointCoord);
                if (tex.a < 0.01) discard;
                gl_FragColor = vec4(vCol * tex.rgb * uBoost, tex.a * uOpacity);
            }
        """

        private const val LINE_VERTEX_SHADER = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec3 aCol;
            varying vec3 vCol;
            void main() {
                vCol = aCol;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val LINE_FRAGMENT_SHADER = """
            precision mediump float;
            uniform float uOpacity;
            varying vec3 vCol;
            void main() {
                gl_FragColor = vec4(vCol, uOpacity);
            }
        """
    }
}
