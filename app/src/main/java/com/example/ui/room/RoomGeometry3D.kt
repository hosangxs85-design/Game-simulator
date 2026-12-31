package com.example.ui.room

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.model.Quat
import java.util.Arrays
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float)

internal data class CameraBasis(
    var posX: Float = 0f,
    var posY: Float = 1.56f,
    var posZ: Float = 1.65f,
    var fwdX: Float = 0f,
    var fwdY: Float = 0f,
    var fwdZ: Float = -1f,
    var rightX: Float = 1f,
    var rightY: Float = 0f,
    var rightZ: Float = 0f,
    var upX: Float = 0f,
    var upY: Float = 1f,
    var upZ: Float = 0f,
    var focal: Float = 600f,
    var cx: Float = 400f,
    var cy: Float = 240f,
) {
    fun update(
        px: Float, py: Float, pz: Float,
        yaw: Float, pitch: Float,
        width: Float, height: Float,
        fovBoost: Float,
    ) {
        posX = px; posY = py; posZ = pz
        val cp = cos(pitch)
        val sp = sin(pitch)
        val cyv = cos(yaw)
        val syv = sin(yaw)
        fwdX = syv * cp; fwdY = sp; fwdZ = -cyv * cp
        rightX = cyv; rightY = 0f; rightZ = syv
        upX = rightY * fwdZ - rightZ * fwdY
        upY = rightZ * fwdX - rightX * fwdZ
        upZ = rightX * fwdY - rightY * fwdX
        focal = (max(width, height) * (0.68f + fovBoost)).coerceAtLeast(320f)
        cx = width * 0.5f
        cy = height * 0.48f
    }

    fun forwardDepth(wx: Float, wy: Float, wz: Float): Float =
        (wx - posX) * fwdX + (wy - posY) * fwdY + (wz - posZ) * fwdZ
}

/**
 * Mutable pooled polygon slot — reused across frames for ZERO GC pressure at 60 FPS!
 */
internal class QuadSlot {
    var vertCount: Int = 0
    val coords = FloatArray(48) // up to 16 XYZ vertices
    var fillArgb: Int = 0
    var strokeArgb: Int = 0
    var strokeWidth: Float = 0f
    var layer: Int = 0
    var groupDepth: Float = 0f
    var localBias: Float = 0f

    fun setQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        fill: Int, stroke: Int, sw: Float,
        lay: Int, gd: Float, bias: Float,
    ) {
        vertCount = 4
        coords[0] = x0; coords[1] = y0; coords[2] = z0
        coords[3] = x1; coords[4] = y1; coords[5] = z1
        coords[6] = x2; coords[7] = y2; coords[8] = z2
        coords[9] = x3; coords[10] = y3; coords[11] = z3
        fillArgb = fill
        strokeArgb = stroke
        strokeWidth = sw
        layer = lay
        groupDepth = gd
        localBias = bias
    }

    fun setTri(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        fill: Int, stroke: Int, sw: Float,
        lay: Int, gd: Float, bias: Float,
    ) {
        vertCount = 3
        coords[0] = x0; coords[1] = y0; coords[2] = z0
        coords[3] = x1; coords[4] = y1; coords[5] = z1
        coords[6] = x2; coords[7] = y2; coords[8] = z2
        fillArgb = fill
        strokeArgb = stroke
        strokeWidth = sw
        layer = lay
        groupDepth = gd
        localBias = bias
    }
}

/**
 * Reusable zero-allocation polygon buffer + fast nativeCanvas renderer.
 * Eliminates the 27,000+ Path/List allocations/sec that previously caused lag and GC stalls.
 */
internal class QuadBuffer(initialCapacity: Int = 1024) {
    private var pool = Array(initialCapacity) { QuadSlot() }
    private var indices = IntArray(initialCapacity)
    var size: Int = 0
        private set

    private val scratchPath = Path()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val scratchMatrix = Matrix()
    val scratchSrc = FloatArray(8)
    val scratchDst = FloatArray(8)

    // Preallocated near-plane clipping buffers (max 24 verts)
    private val camX = FloatArray(24)
    private val camY = FloatArray(24)
    private val camZ = FloatArray(24)
    private val clipX = FloatArray(24)
    private val clipY = FloatArray(24)
    private val clipZ = FloatArray(24)

    fun reset() {
        size = 0
    }

    fun next(): QuadSlot {
        if (size >= pool.size) {
            val newCap = pool.size * 2
            val newPool = Array(newCap) { idx -> if (idx < pool.size) pool[idx] else QuadSlot() }
            pool = newPool
            indices = IntArray(newCap)
        }
        val slot = pool[size]
        indices[size] = size
        size++
        return slot
    }

    fun sortAndDraw(canvas: Canvas, cam: CameraBasis) {
        if (size == 0) return
        // Fast in-place insertion/merge-free TimSort via boxed-free quicksort on indices
        sortRange(0, size - 1)

        val focal = cam.focal
        val cx = cam.cx
        val cy = cam.cy
        val px = cam.posX; val py = cam.posY; val pz = cam.posZ
        val rx = cam.rightX; val ry = cam.rightY; val rz = cam.rightZ
        val ux = cam.upX; val uy = cam.upY; val uz = cam.upZ
        val fx = cam.fwdX; val fy = cam.fwdY; val fz = cam.fwdZ

        for (si in 0 until size) {
            val q = pool[indices[si]]
            val n = q.vertCount
            if (n < 3) continue
            val c = q.coords

            var allIn = true
            var allOut = true
            for (i in 0 until n) {
                val base = i * 3
                val dx = c[base] - px
                val dy = c[base + 1] - py
                val dz = c[base + 2] - pz
                val cz = dx * fx + dy * fy + dz * fz
                camX[i] = dx * rx + dy * ry + dz * rz
                camY[i] = dx * ux + dy * uy + dz * uz
                camZ[i] = cz
                if (cz >= NEAR_PLANE) allOut = false else allIn = false
            }
            if (allOut) continue

            val outCount: Int
            val ox: FloatArray
            val oy: FloatArray
            val oz: FloatArray

            if (allIn) {
                outCount = n
                ox = camX; oy = camY; oz = camZ
            } else {
                var oc = 0
                for (i in 0 until n) {
                    val prev = if (i == 0) n - 1 else i - 1
                    val curZ = camZ[i]
                    val prevZ = camZ[prev]
                    val curIn = curZ >= NEAR_PLANE
                    val prevIn = prevZ >= NEAR_PLANE
                    if (curIn != prevIn) {
                        val denom = curZ - prevZ
                        val t = if (abs(denom) < 1e-6f) 0f else (NEAR_PLANE - prevZ) / denom
                        clipX[oc] = camX[prev] + t * (camX[i] - camX[prev])
                        clipY[oc] = camY[prev] + t * (camY[i] - camY[prev])
                        clipZ[oc] = NEAR_PLANE
                        oc++
                        if (oc >= 24) break
                    }
                    if (curIn && oc < 24) {
                        clipX[oc] = camX[i]
                        clipY[oc] = camY[i]
                        clipZ[oc] = curZ
                        oc++
                    }
                }
                if (oc < 3) continue
                outCount = oc
                ox = clipX; oy = clipY; oz = clipZ
            }

            scratchPath.rewind()
            val z0 = max(oz[0], NEAR_PLANE)
            scratchPath.moveTo(
                (cx + (ox[0] / z0) * focal).coerceIn(-4000f, 8000f),
                (cy - (oy[0] / z0) * focal).coerceIn(-4000f, 8000f),
            )
            for (i in 1 until outCount) {
                val zi = max(oz[i], NEAR_PLANE)
                scratchPath.lineTo(
                    (cx + (ox[i] / zi) * focal).coerceIn(-4000f, 8000f),
                    (cy - (oy[i] / zi) * focal).coerceIn(-4000f, 8000f),
                )
            }
            scratchPath.close()

            if (q.fillArgb != 0) {
                fillPaint.color = q.fillArgb
                canvas.drawPath(scratchPath, fillPaint)
            }
            if (q.strokeArgb != 0 && q.strokeWidth > 0.05f) {
                strokePaint.color = q.strokeArgb
                strokePaint.strokeWidth = q.strokeWidth
                canvas.drawPath(scratchPath, strokePaint)
            }
        }
    }

    private fun compareSlots(aIdx: Int, bIdx: Int): Int {
        val a = pool[aIdx]
        val b = pool[bIdx]
        if (a.layer != b.layer) return a.layer - b.layer
        val gd = b.groupDepth.compareTo(a.groupDepth)
        if (gd != 0) return gd
        return b.localBias.compareTo(a.localBias)
    }

    private fun sortRange(lo: Int, hi: Int) {
        var left = lo
        var right = hi
        while (left < right) {
            if (right - left < 16) {
                for (i in (left + 1)..right) {
                    val key = indices[i]
                    var j = i - 1
                    while (j >= left && compareSlots(indices[j], key) > 0) {
                        indices[j + 1] = indices[j]
                        j--
                    }
                    indices[j + 1] = key
                }
                return
            }
            val mid = (left + right) ushr 1
            val pivot = indices[mid]
            var i = left
            var j = right
            while (i <= j) {
                while (compareSlots(indices[i], pivot) < 0) i++
                while (compareSlots(indices[j], pivot) > 0) j--
                if (i <= j) {
                    val tmp = indices[i]
                    indices[i] = indices[j]
                    indices[j] = tmp
                    i++; j--
                }
            }
            if (j - left < right - i) {
                if (left < j) sortRange(left, j)
                left = i
            } else {
                if (i < right) sortRange(i, right)
                right = j
            }
        }
    }
}

/**
 * Reusable zero-allocation local-to-world quaternion transform.
 */
internal class PropTransform {
    var ox = 0f; var oy = 0f; var oz = 0f
    var qx = 0f; var qy = 0f; var qz = 0f; var qw = 1f
    var pivotY = 0f

    // Cached rotation matrix (3x3) derived once per prop instead of per-vertex quaternion multiply!
    private var m00 = 1f; private var m01 = 0f; private var m02 = 0f
    private var m10 = 0f; private var m11 = 1f; private var m12 = 0f
    private var m20 = 0f; private var m21 = 0f; private var m22 = 1f

    // Scratch outputs to avoid Triple allocations
    var rx = 0f; var ry = 0f; var rz = 0f

    fun set(ox: Float, oy: Float, oz: Float, qx: Float, qy: Float, qz: Float, qw: Float, pivotY: Float) {
        this.ox = ox; this.oy = oy; this.oz = oz
        this.pivotY = pivotY
        val len = sqrt(qx * qx + qy * qy + qz * qz + qw * qw)
        if (len < 1e-6f) {
            this.qx = 0f; this.qy = 0f; this.qz = 0f; this.qw = 1f
        } else {
            val inv = 1f / len
            this.qx = qx * inv; this.qy = qy * inv; this.qz = qz * inv; this.qw = qw * inv
        }
        val xx = this.qx * this.qx; val yy = this.qy * this.qy; val zz = this.qz * this.qz
        val xy = this.qx * this.qy; val xz = this.qx * this.qz; val yz = this.qy * this.qz
        val wx = this.qw * this.qx; val wy = this.qw * this.qy; val wz = this.qw * this.qz
        m00 = 1f - 2f * (yy + zz); m01 = 2f * (xy - wz); m02 = 2f * (xz + wy)
        m10 = 2f * (xy + wz); m11 = 1f - 2f * (xx + zz); m12 = 2f * (yz - wx)
        m20 = 2f * (xz - wy); m21 = 2f * (yz + wx); m22 = 1f - 2f * (xx + yy)
    }

    fun wx(lx: Float, ly: Float, lz: Float): Float {
        val py = ly - pivotY
        return m00 * lx + m01 * py + m02 * lz + ox
    }

    fun wy(lx: Float, ly: Float, lz: Float): Float {
        val py = ly - pivotY
        return m10 * lx + m11 * py + m12 * lz + pivotY + oy
    }

    fun wz(lx: Float, ly: Float, lz: Float): Float {
        val py = ly - pivotY
        return m20 * lx + m21 * py + m22 * lz + oz
    }

    fun dirX(nx: Float, ny: Float, nz: Float): Float = m00 * nx + m01 * ny + m02 * nz
    fun dirY(nx: Float, ny: Float, nz: Float): Float = m10 * nx + m11 * ny + m12 * nz
    fun dirZ(nx: Float, ny: Float, nz: Float): Float = m20 * nx + m21 * ny + m22 * nz

    fun toWorld(lx: Float, ly: Float, lz: Float): Vec3 {
        val py = ly - pivotY
        return Vec3(
            m00 * lx + m01 * py + m02 * lz + ox,
            m10 * lx + m11 * py + m12 * lz + pivotY + oy,
            m20 * lx + m21 * py + m22 * lz + oz,
        )
    }

    fun cameraDepth(cam: CameraBasis): Float = cam.forwardDepth(ox, oy + pivotY, oz)
}

internal const val NEAR_PLANE = 0.08f

// Soft architectural studio key light direction (normalized upper-left window + ceiling)
private const val LIGHT_X = -0.42f
private const val LIGHT_Y = 0.78f
private const val LIGHT_Z = 0.46f

internal fun argb(r: Int, g: Int, b: Int, a: Int = 255): Int =
    ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

internal fun withAlphaArgb(baseArgb: Int, alpha: Float): Int {
    val a = (alpha.coerceIn(0f, 1f) * 255f).toInt()
    return (a shl 24) or (baseArgb and 0x00FFFFFF)
}

internal fun shadeArgb(baseArgb: Int, factor: Float): Int {
    val f = factor.coerceIn(0.22f, 1.12f)
    val a = (baseArgb ushr 24) and 0xFF
    val r = (((baseArgb ushr 16) and 0xFF) * f).toInt().coerceIn(0, 255)
    val g = (((baseArgb ushr 8) and 0xFF) * f).toInt().coerceIn(0, 255)
    val b = ((baseArgb and 0xFF) * f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

/**
 * Directional + hemisphere ambient + soft rim shading for sculpted continuous 3D look.
 */
internal fun litArgb(
    baseArgb: Int,
    nx: Float, ny: Float, nz: Float,
    lightFactor: Float,
    ambient: Float = 0.56f,
    diffuse: Float = 0.48f,
    rimBoost: Float = 0.06f,
): Int {
    val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
    val ux = nx / len; val uy = ny / len; val uz = nz / len
    val ndl = (ux * LIGHT_X + uy * LIGHT_Y + uz * LIGHT_Z).coerceIn(0f, 1f)
    val hemi = (uy * 0.5f + 0.5f) * 0.14f
    val backRim = ((-uz) * 0.5f + 0.5f) * rimBoost
    val f = ((ambient + hemi + ndl * diffuse + backRim) * lightFactor).coerceIn(0.20f, 1.12f)
    return shadeArgb(baseArgb, f)
}

internal fun hsvArgb(hueDeg: Float, sat: Float = 0.90f, valB: Float = 1.0f, alpha: Float = 1f): Int {
    val h = ((hueDeg % 360f) + 360f) % 360f
    val c = valB * sat
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = valB - c
    val r: Float; val g: Float; val b: Float
    when {
        h < 60f -> { r = c; g = x; b = 0f }
        h < 120f -> { r = x; g = c; b = 0f }
        h < 180f -> { r = 0f; g = c; b = x }
        h < 240f -> { r = 0f; g = x; b = c }
        h < 300f -> { r = x; g = 0f; b = c }
        else -> { r = c; g = 0f; b = x }
    }
    return argb(
        ((r + m) * 255f).toInt().coerceIn(0, 255),
        ((g + m) * 255f).toInt().coerceIn(0, 255),
        ((b + m) * 255f).toInt().coerceIn(0, 255),
        (alpha * 255f).toInt().coerceIn(0, 255),
    )
}

internal fun worldToCamera(p: Vec3, cam: CameraBasis): Vec3 {
    val dx = p.x - cam.posX
    val dy = p.y - cam.posY
    val dz = p.z - cam.posZ
    return Vec3(
        dx * cam.rightX + dy * cam.rightY + dz * cam.rightZ,
        dx * cam.upX + dy * cam.upY + dz * cam.upZ,
        dx * cam.fwdX + dy * cam.fwdY + dz * cam.fwdZ,
    )
}

internal fun projectCam(p: Vec3, cam: CameraBasis): Offset {
    val z = max(p.z, NEAR_PLANE)
    return Offset(
        (cam.cx + (p.x / z) * cam.focal).coerceIn(-4000f, 8000f),
        (cam.cy - (p.y / z) * cam.focal).coerceIn(-4000f, 8000f),
    )
}

internal fun isFrontFacingRaw(
    cx: Float, cy: Float, cz: Float,
    nx: Float, ny: Float, nz: Float,
    cam: CameraBasis,
): Boolean = ((cam.posX - cx) * nx + (cam.posY - cy) * ny + (cam.posZ - cz) * nz) > -0.0005f

internal fun QuadBuffer.addQuad(
    cam: CameraBasis,
    x0: Float, y0: Float, z0: Float,
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    x3: Float, y3: Float, z3: Float,
    fillArgb: Int,
    strokeArgb: Int = 0,
    strokeWidth: Float = 0f,
    layer: Int = 0,
    groupDepth: Float? = null,
    localBias: Float = 0f,
) {
    val gd = groupDepth ?: cam.forwardDepth(
        (x0 + x1 + x2 + x3) * 0.25f,
        (y0 + y1 + y2 + y3) * 0.25f,
        (z0 + z1 + z2 + z3) * 0.25f,
    )
    next().setQuad(x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, fillArgb, strokeArgb, strokeWidth, layer, gd, localBias)
}

internal fun QuadBuffer.addQuadT(
    cam: CameraBasis,
    tr: PropTransform,
    x0: Float, y0: Float, z0: Float,
    x1: Float, y1: Float, z1: Float,
    x2: Float, y2: Float, z2: Float,
    x3: Float, y3: Float, z3: Float,
    fillArgb: Int,
    strokeArgb: Int = 0,
    strokeWidth: Float = 0f,
    layer: Int = 3,
    groupDepth: Float = tr.cameraDepth(cam),
    localBias: Float = 0f,
    cullNx: Float = 0f, cullNy: Float = 0f, cullNz: Float = 0f,
    doCull: Boolean = false,
) {
    val wx0 = tr.wx(x0, y0, z0); val wy0 = tr.wy(x0, y0, z0); val wz0 = tr.wz(x0, y0, z0)
    val wx1 = tr.wx(x1, y1, z1); val wy1 = tr.wy(x1, y1, z1); val wz1 = tr.wz(x1, y1, z1)
    val wx2 = tr.wx(x2, y2, z2); val wy2 = tr.wy(x2, y2, z2); val wz2 = tr.wz(x2, y2, z2)
    val wx3 = tr.wx(x3, y3, z3); val wy3 = tr.wy(x3, y3, z3); val wz3 = tr.wz(x3, y3, z3)
    if (doCull) {
        val wnx = tr.dirX(cullNx, cullNy, cullNz)
        val wny = tr.dirY(cullNx, cullNy, cullNz)
        val wnz = tr.dirZ(cullNx, cullNy, cullNz)
        if (!isFrontFacingRaw((wx0 + wx2) * 0.5f, (wy0 + wy2) * 0.5f, (wz0 + wz2) * 0.5f, wnx, wny, wnz, cam)) return
    }
    next().setQuad(wx0, wy0, wz0, wx1, wy1, wz1, wx2, wy2, wz2, wx3, wy3, wz3, fillArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
}

internal fun QuadBuffer.addBox(
    cam: CameraBasis,
    minX: Float, minY: Float, minZ: Float,
    maxX: Float, maxY: Float, maxZ: Float,
    baseArgb: Int,
    lightFactor: Float,
    strokeArgb: Int = 0,
    strokeWidth: Float = 0f,
    layer: Int = 2,
    groupDepth: Float? = null,
    localBias: Float = 0f,
) {
    val gd = groupDepth ?: cam.forwardDepth((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f)
    // Top
    if (isFrontFacingRaw((minX + maxX) * 0.5f, maxY, (minZ + maxZ) * 0.5f, 0f, 1f, 0f, cam)) {
        next().setQuad(minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ, litArgb(baseArgb, 0f, 1f, 0f, lightFactor), strokeArgb, strokeWidth, layer, gd, localBias)
    }
    // Bottom
    if (isFrontFacingRaw((minX + maxX) * 0.5f, minY, (minZ + maxZ) * 0.5f, 0f, -1f, 0f, cam)) {
        next().setQuad(minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, litArgb(baseArgb, 0f, -1f, 0f, lightFactor), strokeArgb, strokeWidth, layer, gd, localBias)
    }
    // Front (+Z)
    if (isFrontFacingRaw((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, maxZ, 0f, 0f, 1f, cam)) {
        next().setQuad(minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, litArgb(baseArgb, 0f, 0f, 1f, lightFactor), strokeArgb, strokeWidth, layer, gd, localBias)
    }
    // Back (-Z)
    if (isFrontFacingRaw((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, minZ, 0f, 0f, -1f, cam)) {
        next().setQuad(minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ, litArgb(baseArgb, 0f, 0f, -1f, lightFactor), strokeArgb, strokeWidth, layer, gd, localBias)
    }
    // Left (-X)
    if (isFrontFacingRaw(minX, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f, -1f, 0f, 0f, cam)) {
        next().setQuad(minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, litArgb(baseArgb, -1f, 0f, 0f, lightFactor), strokeArgb, strokeWidth, layer, gd, localBias)
    }
    // Right (+X)
    if (isFrontFacingRaw(maxX, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f, 1f, 0f, 0f, cam)) {
        next().setQuad(maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, litArgb(baseArgb, 1f, 0f, 0f, lightFactor), strokeArgb, strokeWidth, layer, gd, localBias)
    }
}

internal fun QuadBuffer.addBoxT(
    cam: CameraBasis,
    tr: PropTransform,
    minX: Float, minY: Float, minZ: Float,
    maxX: Float, maxY: Float, maxZ: Float,
    topArgb: Int, frontArgb: Int, sideArgb: Int,
    strokeArgb: Int = 0, strokeWidth: Float = 0f,
    layer: Int = 3, groupDepth: Float = tr.cameraDepth(cam), localBias: Float = 0f,
    backArgb: Int = frontArgb, rightArgb: Int = sideArgb, bottomArgb: Int = sideArgb,
) {
    val p000x = tr.wx(minX, minY, minZ); val p000y = tr.wy(minX, minY, minZ); val p000z = tr.wz(minX, minY, minZ)
    val p100x = tr.wx(maxX, minY, minZ); val p100y = tr.wy(maxX, minY, minZ); val p100z = tr.wz(maxX, minY, minZ)
    val p101x = tr.wx(maxX, minY, maxZ); val p101y = tr.wy(maxX, minY, maxZ); val p101z = tr.wz(maxX, minY, maxZ)
    val p001x = tr.wx(minX, minY, maxZ); val p001y = tr.wy(minX, minY, maxZ); val p001z = tr.wz(minX, minY, maxZ)
    val p010x = tr.wx(minX, maxY, minZ); val p010y = tr.wy(minX, maxY, minZ); val p010z = tr.wz(minX, maxY, minZ)
    val p110x = tr.wx(maxX, maxY, minZ); val p110y = tr.wy(maxX, maxY, minZ); val p110z = tr.wz(maxX, maxY, minZ)
    val p111x = tr.wx(maxX, maxY, maxZ); val p111y = tr.wy(maxX, maxY, maxZ); val p111z = tr.wz(maxX, maxY, maxZ)
    val p011x = tr.wx(minX, maxY, maxZ); val p011y = tr.wy(minX, maxY, maxZ); val p011z = tr.wz(minX, maxY, maxZ)

    if (isFrontFacingRaw((p010x + p111x) * 0.5f, (p010y + p111y) * 0.5f, (p010z + p111z) * 0.5f, tr.dirX(0f, 1f, 0f), tr.dirY(0f, 1f, 0f), tr.dirZ(0f, 1f, 0f), cam)) {
        next().setQuad(p010x, p010y, p010z, p110x, p110y, p110z, p111x, p111y, p111z, p011x, p011y, p011z, topArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p000x + p101x) * 0.5f, (p000y + p101y) * 0.5f, (p000z + p101z) * 0.5f, tr.dirX(0f, -1f, 0f), tr.dirY(0f, -1f, 0f), tr.dirZ(0f, -1f, 0f), cam)) {
        next().setQuad(p000x, p000y, p000z, p100x, p100y, p100z, p101x, p101y, p101z, p001x, p001y, p001z, bottomArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p001x + p111x) * 0.5f, (p001y + p111y) * 0.5f, (p001z + p111z) * 0.5f, tr.dirX(0f, 0f, 1f), tr.dirY(0f, 0f, 1f), tr.dirZ(0f, 0f, 1f), cam)) {
        next().setQuad(p001x, p001y, p001z, p101x, p101y, p101z, p111x, p111y, p111z, p011x, p011y, p011z, frontArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p000x + p110x) * 0.5f, (p000y + p110y) * 0.5f, (p000z + p110z) * 0.5f, tr.dirX(0f, 0f, -1f), tr.dirY(0f, 0f, -1f), tr.dirZ(0f, 0f, -1f), cam)) {
        next().setQuad(p000x, p000y, p000z, p100x, p100y, p100z, p110x, p110y, p110z, p010x, p010y, p010z, backArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p000x + p011x) * 0.5f, (p000y + p011y) * 0.5f, (p000z + p011z) * 0.5f, tr.dirX(-1f, 0f, 0f), tr.dirY(-1f, 0f, 0f), tr.dirZ(-1f, 0f, 0f), cam)) {
        next().setQuad(p000x, p000y, p000z, p001x, p001y, p001z, p011x, p011y, p011z, p010x, p010y, p010z, sideArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p100x + p111x) * 0.5f, (p100y + p111y) * 0.5f, (p100z + p111z) * 0.5f, tr.dirX(1f, 0f, 0f), tr.dirY(1f, 0f, 0f), tr.dirZ(1f, 0f, 0f), cam)) {
        next().setQuad(p100x, p100y, p100z, p101x, p101y, p101z, p111x, p111y, p111z, p110x, p110y, p110z, rightArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
}

/**
 * Sculpted rounded-corner continuous extruded prism along local Y (like a beveled Blender subsurf solid!).
 * Eliminates harsh blocky rectangular edges without drawing ugly outline strokes.
 */
internal fun QuadBuffer.addRoundedBoxT(
    cam: CameraBasis,
    tr: PropTransform,
    cx: Float, cz: Float,
    y0: Float, y1: Float,
    halfW: Float, halfD: Float,
    cornerR: Float,
    baseArgb: Int,
    lightFactor: Float,
    bevelTop: Float = 0.0f,
    bevelBottom: Float = 0.0f,
    cornerSegs: Int = 2,
    layer: Int = 3,
    groupDepth: Float = tr.cameraDepth(cam),
    localBias: Float = 0f,
    highlightStrokeArgb: Int = 0,
    highlightStrokeW: Float = 0f,
) {
    val r = cornerR.coerceIn(0.002f, min(halfW, halfD) * 0.92f)
    val pts = cornerSegs * 4 + 4
    val ringX = FloatArray(pts)
    val ringZ = FloatArray(pts)
    val ringNx = FloatArray(pts)
    val ringNz = FloatArray(pts)

    var idx = 0
    val cornerCentersX = floatArrayOf(halfW - r, -halfW + r, -halfW + r, halfW - r)
    val cornerCentersZ = floatArrayOf(halfD - r, halfD - r, -halfD + r, -halfD + r)
    val startAngs = floatArrayOf(0f, PI.toFloat() * 0.5f, PI.toFloat(), PI.toFloat() * 1.5f)
    for (c in 0..3) {
        val ccx = cornerCentersX[c]; val ccz = cornerCentersZ[c]
        val sa = startAngs[c]
        for (s in 0..cornerSegs) {
            val a = sa + (s.toFloat() / cornerSegs) * (PI.toFloat() * 0.5f)
            val ca = cos(a); val sena = sin(a)
            ringX[idx] = cx + ccx + ca * r
            ringZ[idx] = cz + ccz + sena * r
            ringNx[idx] = ca
            ringNz[idx] = sena
            idx++
        }
    }

    val midY0 = y0 + bevelBottom
    val midY1 = y1 - bevelTop
    val topScaleX = if (bevelTop > 0.001f) ((halfW - bevelTop * 0.65f) / halfW).coerceIn(0.6f, 1f) else 1f
    val topScaleZ = if (bevelTop > 0.001f) ((halfD - bevelTop * 0.65f) / halfD).coerceIn(0.6f, 1f) else 1f
    val botScaleX = if (bevelBottom > 0.001f) ((halfW - bevelBottom * 0.65f) / halfW).coerceIn(0.6f, 1f) else 1f
    val botScaleZ = if (bevelBottom > 0.001f) ((halfD - bevelBottom * 0.65f) / halfD).coerceIn(0.6f, 1f) else 1f

    // Continuous smooth side wall
    for (i in 0 until pts) {
        val ni = (i + 1) % pts
        val lx0 = ringX[i]; val lz0 = ringZ[i]
        val lx1 = ringX[ni]; val lz1 = ringZ[ni]
        val nx = (ringNx[i] + ringNx[ni]) * 0.5f
        val nz = (ringNz[i] + ringNz[ni]) * 0.5f
        val wnx = tr.dirX(nx, 0f, nz); val wny = tr.dirY(nx, 0f, nz); val wnz = tr.dirZ(nx, 0f, nz)
        val b0x = tr.wx(lx0, midY0, lz0); val b0y = tr.wy(lx0, midY0, lz0); val b0z = tr.wz(lx0, midY0, lz0)
        val b1x = tr.wx(lx1, midY0, lz1); val b1y = tr.wy(lx1, midY0, lz1); val b1z = tr.wz(lx1, midY0, lz1)
        val t1x = tr.wx(lx1, midY1, lz1); val t1y = tr.wy(lx1, midY1, lz1); val t1z = tr.wz(lx1, midY1, lz1)
        val t0x = tr.wx(lx0, midY1, lz0); val t0y = tr.wy(lx0, midY1, lz0); val t0z = tr.wz(lx0, midY1, lz0)
        if (isFrontFacingRaw((b0x + t1x) * 0.5f, (b0y + t1y) * 0.5f, (b0z + t1z) * 0.5f, wnx, wny, wnz, cam)) {
            next().setQuad(
                b0x, b0y, b0z, b1x, b1y, b1z, t1x, t1y, t1z, t0x, t0y, t0z,
                litArgb(baseArgb, wnx, wny, wnz, lightFactor),
                0, 0f, layer, groupDepth, localBias,
            )
        }
        // Top beveled shoulder ring
        if (bevelTop > 0.001f) {
            val tlx0 = cx + (lx0 - cx) * topScaleX; val tlz0 = cz + (lz0 - cz) * topScaleZ
            val tlx1 = cx + (lx1 - cx) * topScaleX; val tlz1 = cz + (lz1 - cz) * topScaleZ
            val snx = tr.dirX(nx * 0.7f, 0.72f, nz * 0.7f)
            val sny = tr.dirY(nx * 0.7f, 0.72f, nz * 0.7f)
            val snz = tr.dirZ(nx * 0.7f, 0.72f, nz * 0.7f)
            val ub0x = tr.wx(tlx0, y1, tlz0); val ub0y = tr.wy(tlx0, y1, tlz0); val ub0z = tr.wz(tlx0, y1, tlz0)
            val ub1x = tr.wx(tlx1, y1, tlz1); val ub1y = tr.wy(tlx1, y1, tlz1); val ub1z = tr.wz(tlx1, y1, tlz1)
            if (isFrontFacingRaw((t0x + ub1x) * 0.5f, (t0y + ub1y) * 0.5f, (t0z + ub1z) * 0.5f, snx, sny, snz, cam)) {
                next().setQuad(
                    t0x, t0y, t0z, t1x, t1y, t1z, ub1x, ub1y, ub1z, ub0x, ub0y, ub0z,
                    litArgb(baseArgb, snx, sny, snz, lightFactor),
                    0, 0f, layer, groupDepth, localBias - 0.001f,
                )
            }
        }
        // Bottom beveled skirt ring
        if (bevelBottom > 0.001f) {
            val blx0 = cx + (lx0 - cx) * botScaleX; val blz0 = cz + (lz0 - cz) * botScaleZ
            val blx1 = cx + (lx1 - cx) * botScaleX; val blz1 = cz + (lz1 - cz) * botScaleZ
            val bnx = tr.dirX(nx * 0.7f, -0.72f, nz * 0.7f)
            val bny = tr.dirY(nx * 0.7f, -0.72f, nz * 0.7f)
            val bnz = tr.dirZ(nx * 0.7f, -0.72f, nz * 0.7f)
            val lb0x = tr.wx(blx0, y0, blz0); val lb0y = tr.wy(blx0, y0, blz0); val lb0z = tr.wz(blx0, y0, blz0)
            val lb1x = tr.wx(blx1, y0, blz1); val lb1y = tr.wy(blx1, y0, blz1); val lb1z = tr.wz(blx1, y0, blz1)
            if (isFrontFacingRaw((lb0x + b1x) * 0.5f, (lb0y + b1y) * 0.5f, (lb0z + b1z) * 0.5f, bnx, bny, bnz, cam)) {
                next().setQuad(
                    lb0x, lb0y, lb0z, lb1x, lb1y, lb1z, b1x, b1y, b1z, b0x, b0y, b0z,
                    litArgb(baseArgb, bnx, bny, bnz, lightFactor),
                    0, 0f, layer, groupDepth, localBias,
                )
            }
        }
    }

    // Top cap
    val tnx = tr.dirX(0f, 1f, 0f); val tny = tr.dirY(0f, 1f, 0f); val tnz = tr.dirZ(0f, 1f, 0f)
    if (isFrontFacingRaw(tr.wx(cx, y1, cz), tr.wy(cx, y1, cz), tr.wz(cx, y1, cz), tnx, tny, tnz, cam)) {
        val slot = next()
        val capPts = min(pts, 16)
        slot.vertCount = capPts
        for (i in 0 until capPts) {
            val lx = cx + (ringX[i] - cx) * topScaleX
            val lz = cz + (ringZ[i] - cz) * topScaleZ
            val b = i * 3
            slot.coords[b] = tr.wx(lx, y1, lz)
            slot.coords[b + 1] = tr.wy(lx, y1, lz)
            slot.coords[b + 2] = tr.wz(lx, y1, lz)
        }
        slot.fillArgb = litArgb(baseArgb, tnx, tny, tnz, lightFactor)
        slot.strokeArgb = highlightStrokeArgb
        slot.strokeWidth = highlightStrokeW
        slot.layer = layer
        slot.groupDepth = groupDepth
        slot.localBias = localBias - 0.002f
    }

    // Bottom cap
    val dnx = tr.dirX(0f, -1f, 0f); val dny = tr.dirY(0f, -1f, 0f); val dnz = tr.dirZ(0f, -1f, 0f)
    if (isFrontFacingRaw(tr.wx(cx, y0, cz), tr.wy(cx, y0, cz), tr.wz(cx, y0, cz), dnx, dny, dnz, cam)) {
        val slot = next()
        val capPts = min(pts, 16)
        slot.vertCount = capPts
        for (i in 0 until capPts) {
            val lx = cx + (ringX[i] - cx) * botScaleX
            val lz = cz + (ringZ[i] - cz) * botScaleZ
            val b = i * 3
            slot.coords[b] = tr.wx(lx, y0, lz)
            slot.coords[b + 1] = tr.wy(lx, y0, lz)
            slot.coords[b + 2] = tr.wz(lx, y0, lz)
        }
        slot.fillArgb = litArgb(baseArgb, dnx, dny, dnz, lightFactor)
        slot.strokeArgb = 0
        slot.strokeWidth = 0f
        slot.layer = layer
        slot.groupDepth = groupDepth
        slot.localBias = localBias + 0.002f
    }
}

/**
 * Smooth sculpted rounded dome / organic shell (ideal for ergonomic wireless mouse, planter leaves, lamp domes).
 */
internal fun QuadBuffer.addSmoothDomeT(
    cam: CameraBasis,
    tr: PropTransform,
    cx: Float, cy: Float, cz: Float,
    rx: Float, ry: Float, rz: Float,
    baseArgb: Int,
    lightFactor: Float,
    rings: Int = 3,
    segments: Int = 10,
    layer: Int = 3,
    groupDepth: Float = tr.cameraDepth(cam),
    localBias: Float = 0f,
    highlightStrokeArgb: Int = 0,
    highlightStrokeW: Float = 0f,
) {
    for (r in 0 until rings) {
        val phi0 = (r.toFloat() / rings) * (PI.toFloat() * 0.5f)
        val phi1 = ((r + 1).toFloat() / rings) * (PI.toFloat() * 0.5f)
        val cp0 = cos(phi0); val sp0 = sin(phi0)
        val cp1 = cos(phi1); val sp1 = sin(phi1)
        for (s in 0 until segments) {
            val th0 = (s.toFloat() / segments) * 2f * PI.toFloat()
            val th1 = ((s + 1).toFloat() / segments) * 2f * PI.toFloat()
            val ct0 = cos(th0); val st0 = sin(th0)
            val ct1 = cos(th1); val st1 = sin(th1)

            val p0x = tr.wx(cx + ct0 * cp0 * rx, cy + sp0 * ry, cz + st0 * cp0 * rz)
            val p0y = tr.wy(cx + ct0 * cp0 * rx, cy + sp0 * ry, cz + st0 * cp0 * rz)
            val p0z = tr.wz(cx + ct0 * cp0 * rx, cy + sp0 * ry, cz + st0 * cp0 * rz)

            val p1x = tr.wx(cx + ct1 * cp0 * rx, cy + sp0 * ry, cz + st1 * cp0 * rz)
            val p1y = tr.wy(cx + ct1 * cp0 * rx, cy + sp0 * ry, cz + st1 * cp0 * rz)
            val p1z = tr.wz(cx + ct1 * cp0 * rx, cy + sp0 * ry, cz + st1 * cp0 * rz)

            val p2x = tr.wx(cx + ct1 * cp1 * rx, cy + sp1 * ry, cz + st1 * cp1 * rz)
            val p2y = tr.wy(cx + ct1 * cp1 * rx, cy + sp1 * ry, cz + st1 * cp1 * rz)
            val p2z = tr.wz(cx + ct1 * cp1 * rx, cy + sp1 * ry, cz + st1 * cp1 * rz)

            val p3x = tr.wx(cx + ct0 * cp1 * rx, cy + sp1 * ry, cz + st0 * cp1 * rz)
            val p3y = tr.wy(cx + ct0 * cp1 * rx, cy + sp1 * ry, cz + st0 * cp1 * rz)
            val p3z = tr.wz(cx + ct0 * cp1 * rx, cy + sp1 * ry, cz + st0 * cp1 * rz)

            val midTh = (th0 + th1) * 0.5f
            val midPh = (phi0 + phi1) * 0.5f
            val wnx = tr.dirX(cos(midTh) * cos(midPh), sin(midPh), sin(midTh) * cos(midPh))
            val wny = tr.dirY(cos(midTh) * cos(midPh), sin(midPh), sin(midTh) * cos(midPh))
            val wnz = tr.dirZ(cos(midTh) * cos(midPh), sin(midPh), sin(midTh) * cos(midPh))
            if (isFrontFacingRaw((p0x + p2x) * 0.5f, (p0y + p2y) * 0.5f, (p0z + p2z) * 0.5f, wnx, wny, wnz, cam)) {
                next().setQuad(
                    p0x, p0y, p0z, p1x, p1y, p1z, p2x, p2y, p2z, p3x, p3y, p3z,
                    litArgb(baseArgb, wnx, wny, wnz, lightFactor, ambient = 0.58f, diffuse = 0.45f, rimBoost = 0.12f),
                    if (r == 0) highlightStrokeArgb else 0,
                    if (r == 0) highlightStrokeW else 0f,
                    layer, groupDepth, localBias - r * 0.001f,
                )
            }
        }
    }
}

/**
 * Smooth catenary/arc cable rendered as a continuous multi-segment tubular ribbon in world space.
 */
internal fun QuadBuffer.addCurvedCableWorld(
    cam: CameraBasis,
    x0: Float, y0: Float, z0: Float,
    cx: Float, cy: Float, cz: Float,
    x1: Float, y1: Float, z1: Float,
    halfWidth: Float,
    colorArgb: Int,
    segments: Int = 8,
    layer: Int = 2,
    localBias: Float = 0.15f,
) {
    var prevX = x0; var prevY = y0; var prevZ = z0
    for (i in 1..segments) {
        val t = i.toFloat() / segments
        val inv = 1f - t
        val nx = inv * inv * x0 + 2f * inv * t * cx + t * t * x1
        val ny = inv * inv * y0 + 2f * inv * t * cy + t * t * y1
        val nz = inv * inv * z0 + 2f * inv * t * cz + t * t * z1
        val gd = cam.forwardDepth((prevX + nx) * 0.5f, (prevY + ny) * 0.5f, (prevZ + nz) * 0.5f)
        next().setQuad(
            prevX - halfWidth, prevY, prevZ,
            prevX + halfWidth, prevY + halfWidth * 0.8f, prevZ,
            nx + halfWidth, ny + halfWidth * 0.8f, nz,
            nx - halfWidth, ny, nz,
            colorArgb, 0, 0f, layer, gd, localBias,
        )
        prevX = nx; prevY = ny; prevZ = nz
    }
}

internal fun QuadBuffer.addTaperedBoxT(
    cam: CameraBasis,
    tr: PropTransform,
    cx: Float, cz: Float,
    y0: Float, w0: Float, d0: Float,
    y1: Float, w1: Float, d1: Float,
    topArgb: Int, frontArgb: Int, sideArgb: Int,
    strokeArgb: Int = 0, strokeWidth: Float = 0f,
    layer: Int = 3, groupDepth: Float = tr.cameraDepth(cam), localBias: Float = 0f,
    backArgb: Int = frontArgb, rightArgb: Int = sideArgb, bottomArgb: Int = sideArgb,
) {
    val hw0 = w0 * 0.5f; val hd0 = d0 * 0.5f
    val hw1 = w1 * 0.5f; val hd1 = d1 * 0.5f
    val p000x = tr.wx(cx - hw0, y0, cz - hd0); val p000y = tr.wy(cx - hw0, y0, cz - hd0); val p000z = tr.wz(cx - hw0, y0, cz - hd0)
    val p100x = tr.wx(cx + hw0, y0, cz - hd0); val p100y = tr.wy(cx + hw0, y0, cz - hd0); val p100z = tr.wz(cx + hw0, y0, cz - hd0)
    val p101x = tr.wx(cx + hw0, y0, cz + hd0); val p101y = tr.wy(cx + hw0, y0, cz + hd0); val p101z = tr.wz(cx + hw0, y0, cz + hd0)
    val p001x = tr.wx(cx - hw0, y0, cz + hd0); val p001y = tr.wy(cx - hw0, y0, cz + hd0); val p001z = tr.wz(cx - hw0, y0, cz + hd0)
    val p010x = tr.wx(cx - hw1, y1, cz - hd1); val p010y = tr.wy(cx - hw1, y1, cz - hd1); val p010z = tr.wz(cx - hw1, y1, cz - hd1)
    val p110x = tr.wx(cx + hw1, y1, cz - hd1); val p110y = tr.wy(cx + hw1, y1, cz - hd1); val p110z = tr.wz(cx + hw1, y1, cz - hd1)
    val p111x = tr.wx(cx + hw1, y1, cz + hd1); val p111y = tr.wy(cx + hw1, y1, cz + hd1); val p111z = tr.wz(cx + hw1, y1, cz + hd1)
    val p011x = tr.wx(cx - hw1, y1, cz + hd1); val p011y = tr.wy(cx - hw1, y1, cz + hd1); val p011z = tr.wz(cx - hw1, y1, cz + hd1)

    if (isFrontFacingRaw((p010x + p111x) * 0.5f, (p010y + p111y) * 0.5f, (p010z + p111z) * 0.5f, tr.dirX(0f, 1f, 0f), tr.dirY(0f, 1f, 0f), tr.dirZ(0f, 1f, 0f), cam)) {
        next().setQuad(p010x, p010y, p010z, p110x, p110y, p110z, p111x, p111y, p111z, p011x, p011y, p011z, topArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p000x + p101x) * 0.5f, (p000y + p101y) * 0.5f, (p000z + p101z) * 0.5f, tr.dirX(0f, -1f, 0f), tr.dirY(0f, -1f, 0f), tr.dirZ(0f, -1f, 0f), cam)) {
        next().setQuad(p000x, p000y, p000z, p100x, p100y, p100z, p101x, p101y, p101z, p001x, p001y, p001z, bottomArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p001x + p111x) * 0.5f, (p001y + p111y) * 0.5f, (p001z + p111z) * 0.5f, tr.dirX(0f, 0.2f, 0.98f), tr.dirY(0f, 0.2f, 0.98f), tr.dirZ(0f, 0.2f, 0.98f), cam)) {
        next().setQuad(p001x, p001y, p001z, p101x, p101y, p101z, p111x, p111y, p111z, p011x, p011y, p011z, frontArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p000x + p110x) * 0.5f, (p000y + p110y) * 0.5f, (p000z + p110z) * 0.5f, tr.dirX(0f, 0.2f, -0.98f), tr.dirY(0f, 0.2f, -0.98f), tr.dirZ(0f, 0.2f, -0.98f), cam)) {
        next().setQuad(p000x, p000y, p000z, p100x, p100y, p100z, p110x, p110y, p110z, p010x, p010y, p010z, backArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p000x + p011x) * 0.5f, (p000y + p011y) * 0.5f, (p000z + p011z) * 0.5f, tr.dirX(-0.98f, 0.2f, 0f), tr.dirY(-0.98f, 0.2f, 0f), tr.dirZ(-0.98f, 0.2f, 0f), cam)) {
        next().setQuad(p000x, p000y, p000z, p001x, p001y, p001z, p011x, p011y, p011z, p010x, p010y, p010z, sideArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
    if (isFrontFacingRaw((p100x + p111x) * 0.5f, (p100y + p111y) * 0.5f, (p100z + p111z) * 0.5f, tr.dirX(0.98f, 0.2f, 0f), tr.dirY(0.98f, 0.2f, 0f), tr.dirZ(0.98f, 0.2f, 0f), cam)) {
        next().setQuad(p100x, p100y, p100z, p101x, p101y, p101z, p111x, p111y, p111z, p110x, p110y, p110z, rightArgb, strokeArgb, strokeWidth, layer, groupDepth, localBias)
    }
}

internal fun QuadBuffer.addCylinderYT(
    cam: CameraBasis,
    tr: PropTransform,
    cx: Float, cz: Float,
    y0: Float, y1: Float,
    r0: Float, r1: Float = r0,
    segments: Int = 10,
    sideArgb: Int,
    capArgb: Int = sideArgb,
    lightFactor: Float = 1f,
    layer: Int = 3,
    groupDepth: Float = tr.cameraDepth(cam),
    localBias: Float = 0f,
) {
    val segs = min(segments, 14)
    val step = (2f * PI.toFloat()) / segs
    val capSlot = next()
    capSlot.vertCount = 0
    for (i in 0 until segs) {
        val a0 = i * step
        val a1 = (i + 1) * step
        val cos0 = cos(a0); val sin0 = sin(a0)
        val cos1 = cos(a1); val sin1 = sin(a1)
        val b0x = tr.wx(cx + cos0 * r0, y0, cz + sin0 * r0)
        val b0y = tr.wy(cx + cos0 * r0, y0, cz + sin0 * r0)
        val b0z = tr.wz(cx + cos0 * r0, y0, cz + sin0 * r0)
        val b1x = tr.wx(cx + cos1 * r0, y0, cz + sin1 * r0)
        val b1y = tr.wy(cx + cos1 * r0, y0, cz + sin1 * r0)
        val b1z = tr.wz(cx + cos1 * r0, y0, cz + sin1 * r0)
        val t1x = tr.wx(cx + cos1 * r1, y1, cz + sin1 * r1)
        val t1y = tr.wy(cx + cos1 * r1, y1, cz + sin1 * r1)
        val t1z = tr.wz(cx + cos1 * r1, y1, cz + sin1 * r1)
        val t0x = tr.wx(cx + cos0 * r1, y1, cz + sin0 * r1)
        val t0y = tr.wy(cx + cos0 * r1, y1, cz + sin0 * r1)
        val t0z = tr.wz(cx + cos0 * r1, y1, cz + sin0 * r1)
        val b = i * 3
        capSlot.coords[b] = t0x; capSlot.coords[b + 1] = t0y; capSlot.coords[b + 2] = t0z

        val midA = a0 + step * 0.5f
        val wnx = tr.dirX(cos(midA), 0f, sin(midA))
        val wny = tr.dirY(cos(midA), 0f, sin(midA))
        val wnz = tr.dirZ(cos(midA), 0f, sin(midA))
        if (isFrontFacingRaw((b0x + t1x) * 0.5f, (b0y + t1y) * 0.5f, (b0z + t1z) * 0.5f, wnx, wny, wnz, cam)) {
            next().setQuad(b0x, b0y, b0z, b1x, b1y, b1z, t1x, t1y, t1z, t0x, t0y, t0z, litArgb(sideArgb, wnx, wny, wnz, lightFactor), 0, 0f, layer, groupDepth, localBias)
        }
    }
    val tnx = tr.dirX(0f, 1f, 0f); val tny = tr.dirY(0f, 1f, 0f); val tnz = tr.dirZ(0f, 1f, 0f)
    if (isFrontFacingRaw(tr.wx(cx, y1, cz), tr.wy(cx, y1, cz), tr.wz(cx, y1, cz), tnx, tny, tnz, cam)) {
        capSlot.vertCount = segs
        capSlot.fillArgb = litArgb(capArgb, tnx, tny, tnz, lightFactor)
        capSlot.strokeArgb = 0
        capSlot.strokeWidth = 0f
        capSlot.layer = layer
        capSlot.groupDepth = groupDepth
        capSlot.localBias = localBias - 0.002f
    }
}

internal fun QuadBuffer.addBeamT(
    cam: CameraBasis,
    tr: PropTransform,
    x0: Float, y0: Float, z0: Float,
    x1: Float, y1: Float, z1: Float,
    halfW: Float, halfH: Float,
    topArgb: Int, sideArgb: Int,
    layer: Int = 3, groupDepth: Float = tr.cameraDepth(cam), localBias: Float = 0f,
) {
    val dx = x1 - x0; val dz = z1 - z0
    val len = sqrt(dx * dx + dz * dz).coerceAtLeast(1e-4f)
    val px = -dz / len * halfW
    val pz = dx / len * halfW

    val a0x = tr.wx(x0 + px, y0 + halfH, z0 + pz); val a0y = tr.wy(x0 + px, y0 + halfH, z0 + pz); val a0z = tr.wz(x0 + px, y0 + halfH, z0 + pz)
    val b0x = tr.wx(x0 - px, y0 + halfH, z0 - pz); val b0y = tr.wy(x0 - px, y0 + halfH, z0 - pz); val b0z = tr.wz(x0 - px, y0 + halfH, z0 - pz)
    val c0x = tr.wx(x1 - px, y1 + halfH, z1 - pz); val c0y = tr.wy(x1 - px, y1 + halfH, z1 - pz); val c0z = tr.wz(x1 - px, y1 + halfH, z1 - pz)
    val d0x = tr.wx(x1 + px, y1 + halfH, z1 + pz); val d0y = tr.wy(x1 + px, y1 + halfH, z1 + pz); val d0z = tr.wz(x1 + px, y1 + halfH, z1 + pz)

    val a1x = tr.wx(x0 + px, y0 - halfH, z0 + pz); val a1y = tr.wy(x0 + px, y0 - halfH, z0 + pz); val a1z = tr.wz(x0 + px, y0 - halfH, z0 + pz)
    val b1x = tr.wx(x0 - px, y0 - halfH, z0 - pz); val b1y = tr.wy(x0 - px, y0 - halfH, z0 - pz); val b1z = tr.wz(x0 - px, y0 - halfH, z0 - pz)
    val c1x = tr.wx(x1 - px, y1 - halfH, z1 - pz); val c1y = tr.wy(x1 - px, y1 - halfH, z1 - pz); val c1z = tr.wz(x1 - px, y1 - halfH, z1 - pz)
    val d1x = tr.wx(x1 + px, y1 - halfH, z1 + pz); val d1y = tr.wy(x1 + px, y1 - halfH, z1 + pz); val d1z = tr.wz(x1 + px, y1 - halfH, z1 + pz)

    next().setQuad(a0x, a0y, a0z, b0x, b0y, b0z, c0x, c0y, c0z, d0x, d0y, d0z, topArgb, 0, 0f, layer, groupDepth, localBias)
    next().setQuad(a0x, a0y, a0z, d0x, d0y, d0z, d1x, d1y, d1z, a1x, a1y, a1z, sideArgb, 0, 0f, layer, groupDepth, localBias)
    next().setQuad(b0x, b0y, b0z, c0x, c0y, c0z, c1x, c1y, c1z, b1x, b1y, b1z, sideArgb, 0, 0f, layer, groupDepth, localBias)
    next().setQuad(d0x, d0y, d0z, c0x, c0y, c0z, c1x, c1y, c1z, d1x, d1y, d1z, sideArgb, 0, 0f, layer, groupDepth, localBias)
}

internal fun QuadBuffer.addSpinningFanZ(
    cam: CameraBasis,
    tr: PropTransform,
    cx: Float, cy: Float, z: Float,
    radius: Float,
    angle: Float,
    bladeArgb: Int,
    ringArgb: Int,
    hubArgb: Int,
    groupDepth: Float,
    localBias: Float,
) {
    val wnx = tr.dirX(0f, 0f, 1f); val wny = tr.dirY(0f, 0f, 1f); val wnz = tr.dirZ(0f, 0f, 1f)
    if (!isFrontFacingRaw(tr.wx(cx, cy, z), tr.wy(cx, cy, z), tr.wz(cx, cy, z), wnx, wny, wnz, cam)) return

    val segs = 12
    val rIn = radius * 0.80f
    for (i in 0 until segs) {
        val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
        val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
        val c0 = cos(a0); val s0 = sin(a0); val c1 = cos(a1); val s1 = sin(a1)
        addQuadT(
            cam, tr,
            cx + c0 * rIn, cy + s0 * rIn, z,
            cx + c0 * radius, cy + s0 * radius, z,
            cx + c1 * radius, cy + s1 * radius, z,
            cx + c1 * rIn, cy + s1 * rIn, z,
            ringArgb, layer = 3, groupDepth = groupDepth, localBias = localBias - 0.01f,
        )
    }
    val bIn = radius * 0.22f
    val bOut = radius * 0.77f
    for (b in 0 until 7) {
        val a = angle + b * (2f * PI.toFloat() / 7f)
        val ae = a + 0.36f
        addQuadT(
            cam, tr,
            cx + cos(a) * bIn, cy + sin(a) * bIn, z - 0.002f,
            cx + cos(a) * bOut, cy + sin(a) * bOut, z - 0.002f,
            cx + cos(ae) * bOut, cy + sin(ae) * bOut, z - 0.002f,
            cx + cos(ae) * bIn, cy + sin(ae) * bIn, z - 0.002f,
            bladeArgb, layer = 3, groupDepth = groupDepth, localBias = localBias,
        )
    }
    val hr = radius * 0.23f
    addQuadT(
        cam, tr,
        cx - hr, cy - hr, z + 0.001f,
        cx + hr, cy - hr, z + 0.001f,
        cx + hr, cy + hr, z + 0.001f,
        cx - hr, cy + hr, z + 0.001f,
        hubArgb, layer = 3, groupDepth = groupDepth, localBias = localBias - 0.015f,
    )
}

internal fun QuadBuffer.addSpinningFanX(
    cam: CameraBasis,
    tr: PropTransform,
    x: Float, cy: Float, cz: Float,
    radius: Float,
    angle: Float,
    bladeArgb: Int,
    ringArgb: Int,
    hubArgb: Int,
    groupDepth: Float,
    localBias: Float,
) {
    val wnx = tr.dirX(-1f, 0f, 0f); val wny = tr.dirY(-1f, 0f, 0f); val wnz = tr.dirZ(-1f, 0f, 0f)
    if (!isFrontFacingRaw(tr.wx(x, cy, cz), tr.wy(x, cy, cz), tr.wz(x, cy, cz), wnx, wny, wnz, cam)) return

    val segs = 12
    val rIn = radius * 0.80f
    for (i in 0 until segs) {
        val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
        val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
        val c0 = cos(a0); val s0 = sin(a0); val c1 = cos(a1); val s1 = sin(a1)
        addQuadT(
            cam, tr,
            x, cy + s0 * rIn, cz + c0 * rIn,
            x, cy + s0 * radius, cz + c0 * radius,
            x, cy + s1 * radius, cz + c1 * radius,
            x, cy + s1 * rIn, cz + c1 * rIn,
            ringArgb, layer = 3, groupDepth = groupDepth, localBias = localBias - 0.01f,
        )
    }
    val bIn = radius * 0.22f
    val bOut = radius * 0.77f
    for (b in 0 until 7) {
        val a = angle + b * (2f * PI.toFloat() / 7f)
        val ae = a + 0.36f
        addQuadT(
            cam, tr,
            x + 0.002f, cy + sin(a) * bIn, cz + cos(a) * bIn,
            x + 0.002f, cy + sin(a) * bOut, cz + cos(a) * bOut,
            x + 0.002f, cy + sin(ae) * bOut, cz + cos(ae) * bOut,
            x + 0.002f, cy + sin(ae) * bIn, cz + cos(ae) * bIn,
            bladeArgb, layer = 3, groupDepth = groupDepth, localBias = localBias,
        )
    }
    val hr = radius * 0.22f
    addQuadT(
        cam, tr,
        x - 0.001f, cy - hr, cz - hr,
        x - 0.001f, cy - hr, cz + hr,
        x - 0.001f, cy + hr, cz + hr,
        x - 0.001f, cy + hr, cz - hr,
        hubArgb, layer = 3, groupDepth = groupDepth, localBias = localBias - 0.015f,
    )
}
