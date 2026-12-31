package com.example.ui.room

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.example.model.AcState
import com.example.model.FloorFinish
import com.example.model.LightMood
import com.example.model.MovablePropState
import com.example.model.Quat
import com.example.model.RoomCustomConfig
import com.example.model.RoomInteractable
import com.example.model.RoomPlayerState
import com.example.model.WindowState
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Reusable zero-allocation rendering scratch buffers kept alive across 60fps frames.
 */
internal class RoomRenderCache {
    val quads = QuadBuffer(1280)
    val cam = CameraBasis()
    val tr = PropTransform()
    val monTr = PropTransform()
    var cachedPosterAndroid: Bitmap? = null
    var cachedPosterRef: ImageBitmap? = null
    var cachedScreenAndroid: Bitmap? = null
    var cachedScreenRef: ImageBitmap? = null
    val clipPath = android.graphics.Path()
}

object RoomBounds {
    const val MIN_X = -3.2f
    const val MAX_X = 3.2f
    const val MIN_Z = -2.7f
    const val MAX_Z = 2.7f
    const val CEILING_Y = 3.05f
    const val PLAYER_RADIUS = 0.34f

    const val DESK_MIN_X = -1.36f
    const val DESK_MAX_X = 1.16f
    const val DESK_MIN_Z = -2.42f
    const val DESK_MAX_Z = -1.58f
    const val DESK_TOP_Y = 0.75f

    const val CHAIR_RADIUS = 0.28f

    fun propPivotY(id: RoomInteractable): Float = when (id) {
        RoomInteractable.PC_WORKSTATION -> 0.34f
        RoomInteractable.PC_TOWER -> 0.28f
        RoomInteractable.KEYBOARD -> 0.015f
        RoomInteractable.MOUSE -> 0.02f
        RoomInteractable.PHONE -> 0.007f
        RoomInteractable.WIFI_ROUTER -> 0.045f
        RoomInteractable.POWER_STRIP -> 0.021f
        RoomInteractable.AC_REMOTE -> 0.011f
        RoomInteractable.OFFICE_CHAIR -> 0.50f
        RoomInteractable.AC_UNIT -> 0.14f
        RoomInteractable.LIGHT_SWITCH -> 0.055f
        RoomInteractable.WALL_POSTER -> 0.44f
    }

    fun lowestRotatedOffsetY(p: MovablePropState, q: Quat, pivotY: Float): Float {
        val hw = p.halfW
        val hd = p.halfD
        var minY = Float.POSITIVE_INFINITY
        for (sx in -1..1 step 2) {
            val lx = sx * hw
            for (sy in 0..1) {
                val ly = (if (sy == 0) 0f else p.height) - pivotY
                for (sz in -1..1 step 2) {
                    val lz = sz * hd
                    val wy = q.rotate(lx, ly, lz).second + pivotY
                    if (wy < minY) minY = wy
                }
            }
        }
        return minY
    }

    private fun highestRotatedOffsetY(p: MovablePropState, q: Quat, pivotY: Float): Float {
        val hw = p.halfW
        val hd = p.halfD
        var maxY = Float.NEGATIVE_INFINITY
        for (sx in -1..1 step 2) {
            val lx = sx * hw
            for (sy in 0..1) {
                val ly = (if (sy == 0) 0f else p.height) - pivotY
                for (sz in -1..1 step 2) {
                    val lz = sz * hd
                    val wy = q.rotate(lx, ly, lz).second + pivotY
                    if (wy > maxY) maxY = wy
                }
            }
        }
        return maxY
    }

    private fun rotatedHalfExtentsXZ(p: MovablePropState, q: Quat, pivotY: Float): Pair<Float, Float> {
        val hw = p.halfW
        val hd = p.halfD
        var maxX = 0.05f
        var maxZ = 0.05f
        for (sx in -1..1 step 2) {
            val lx = sx * hw
            for (sy in 0..1) {
                val ly = (if (sy == 0) 0f else p.height) - pivotY
                for (sz in -1..1 step 2) {
                    val lz = sz * hd
                    val r = q.rotate(lx, ly, lz)
                    maxX = max(maxX, abs(r.first))
                    maxZ = max(maxZ, abs(r.third))
                }
            }
        }
        return maxX to maxZ
    }

    fun resolveMovement(
        curX: Float,
        curZ: Float,
        targetX: Float,
        targetZ: Float,
        chairPos: MovablePropState?,
    ): Pair<Float, Float> {
        var nx = targetX.coerceIn(MIN_X + PLAYER_RADIUS, MAX_X - PLAYER_RADIUS)
        var nz = targetZ.coerceIn(MIN_Z + PLAYER_RADIUS, MAX_Z - PLAYER_RADIUS)
        if (isBlocked(nx, curZ, chairPos)) nx = curX
        if (isBlocked(nx, nz, chairPos)) nz = curZ
        return nx to nz
    }

    private fun isBlocked(x: Float, z: Float, chairPos: MovablePropState?): Boolean {
        val r = PLAYER_RADIUS
        if (x + r > DESK_MIN_X && x - r < DESK_MAX_X && z + r > DESK_MIN_Z && z - r < DESK_MAX_Z) {
            return true
        }
        if (chairPos != null && !chairPos.isHeld && chairPos.y < 0.35f) {
            val dx = x - chairPos.x
            val dz = z - chairPos.z
            if (sqrt(dx * dx + dz * dz) < CHAIR_RADIUS) return true
        }
        return false
    }

    fun isOverDesk(x: Float, z: Float, margin: Float = 0.04f): Boolean =
        x in (DESK_MIN_X - margin)..(DESK_MAX_X + margin) &&
            z in (DESK_MIN_Z - margin)..(DESK_MAX_Z + margin)

    fun supportSurfaceY(x: Float, z: Float, bottomWorldY: Float): Float =
        if (isOverDesk(x, z) && bottomWorldY >= DESK_TOP_Y - 0.16f) DESK_TOP_Y else 0f

    fun detectFocusedProp(
        x: Float,
        z: Float,
        yaw: Float,
        pitch: Float,
        isSeated: Boolean,
        props: Map<RoomInteractable, MovablePropState>,
        inventoryItems: Set<String>,
    ): RoomInteractable? {
        val eyeY = if (isSeated) 1.18f else 1.56f
        val dir = forwardVector(yaw, pitch)

        var best: Pair<RoomInteractable, Float>? = null
        for ((id, prop) in props) {
            if (prop.isHeld) continue
            if (id.name in inventoryItems) continue
            val tx = prop.x
            val ty = prop.y + prop.focusHeight
            val tz = prop.z
            val vx = tx - x
            val vy = ty - eyeY
            val vz = tz - z
            val dist = sqrt(vx * vx + vy * vy + vz * vz)
            val maxDist = when (id) {
                RoomInteractable.PC_WORKSTATION -> 3.2f
                RoomInteractable.AC_UNIT -> 4.6f
                RoomInteractable.LIGHT_SWITCH -> 3.2f
                RoomInteractable.WALL_POSTER -> 4.2f
                RoomInteractable.POWER_STRIP -> 3.1f
                else -> 2.75f
            }
            if (dist > maxDist || dist < 0.1f) continue
            val dot = (vx * dir.x + vy * dir.y + vz * dir.z) / dist
            val minCos = cos(atan((prop.hitRadius / dist).toDouble())).toFloat().coerceAtLeast(0.84f)
            if (dot >= minCos) {
                val boost = when (id) {
                    RoomInteractable.PHONE -> 0.08f
                    RoomInteractable.MOUSE, RoomInteractable.KEYBOARD, RoomInteractable.AC_REMOTE -> 0.05f
                    RoomInteractable.LIGHT_SWITCH, RoomInteractable.WIFI_ROUTER, RoomInteractable.POWER_STRIP -> 0.04f
                    RoomInteractable.WALL_POSTER -> 0.03f
                    else -> 0f
                }
                val score = dot * 2.4f - dist * 0.13f + boost
                if (best == null || score > best.second) best = id to score
            }
        }
        return best?.first
    }

    /**
     * In-place rigid-body quaternion physics step (avoids allocating a brand new Map every frame).
     */
    fun stepPropPhysicsInPlace(
        props: MutableMap<RoomInteractable, MovablePropState>,
        playerX: Float,
        playerZ: Float,
        playerYaw: Float,
        playerPitch: Float,
        isSeated: Boolean,
        inventoryItems: Set<String>,
        dt: Float,
    ): Boolean {
        val eyeY = if (isSeated) 1.18f else 1.56f
        val dir = forwardVector(playerYaw, playerPitch)
        var anyMoving = false

        for (id in RoomInteractable.entries) {
            val p = props[id] ?: continue
            if (!p.canGrab || id.name in inventoryItems) continue
            val pivotY = propPivotY(id)
            val q = p.quat()

            if (p.isHeld) {
                anyMoving = true
                val (extX, extZ) = rotatedHalfExtentsXZ(p, q, pivotY)
                val tx = (playerX + dir.x * p.holdDist).coerceIn(MIN_X + extX + 0.04f, MAX_X - extX - 0.04f)
                val tz = (playerZ + dir.z * p.holdDist).coerceIn(MIN_Z + extZ + 0.04f, MAX_Z - extZ - 0.04f)
                val minOff = lowestRotatedOffsetY(p, q, pivotY)
                val maxOff = highestRotatedOffsetY(p, q, pivotY)
                val rawTy = eyeY + dir.y * p.holdDist - pivotY * 0.72f
                val surfaceBelow = if (isOverDesk(tx, tz, -0.02f) && (p.y + minOff) >= DESK_TOP_Y - 0.10f) {
                    DESK_TOP_Y + 0.02f
                } else {
                    0.02f
                }
                val minTy = surfaceBelow - minOff
                val maxTy = (CEILING_Y - 0.06f) - maxOff
                val ty = if (minTy <= maxTy) rawTy.coerceIn(minTy, maxTy) else minTy
                val follow = (dt * 18f).coerceIn(0.16f, 0.96f)
                props[id] = p.copy(
                    x = p.x + (tx - p.x) * follow,
                    y = p.y + (ty - p.y) * follow,
                    z = p.z + (tz - p.z) * follow,
                    vx = (tx - p.x) * 4.2f,
                    vy = (ty - p.y) * 4.2f,
                    vz = (tz - p.z) * 4.2f,
                    wx = 0f, wy = 0f, wz = 0f,
                )
            } else {
                val minOffNow = lowestRotatedOffsetY(p, q, pivotY)
                val bottomWorldNow = p.y + minOffNow
                val supportY = supportSurfaceY(p.x, p.z, bottomWorldNow)
                val speedSq = p.vx * p.vx + p.vy * p.vy + p.vz * p.vz
                val angSq = p.wx * p.wx + p.wy * p.wy + p.wz * p.wz
                val aboveSurface = bottomWorldNow > supportY + 0.005f

                if (!aboveSurface && speedSq < 0.0005f && angSq < 0.0012f) {
                    val settledY = supportY - minOffNow
                    if (abs(p.y - settledY) > 0.0015f || speedSq > 0f || angSq > 0f) {
                        props[id] = p.copy(y = settledY, vx = 0f, vy = 0f, vz = 0f, wx = 0f, wy = 0f, wz = 0f)
                        anyMoving = true
                    }
                    continue
                }

                anyMoving = true
                var nvx = p.vx
                var nvy = p.vy - 9.8f * dt
                var nvz = p.vz
                var nwx = p.wx
                var nwy = p.wy
                var nwz = p.wz

                val nq = q.integrateAngularVelocity(nwx, nwy, nwz, dt)
                val minOff = lowestRotatedOffsetY(p, nq, pivotY)
                val maxOff = highestRotatedOffsetY(p, nq, pivotY)
                val (padX, padZ) = rotatedHalfExtentsXZ(p, nq, pivotY)

                var nx = p.x + nvx * dt
                var ny = p.y + nvy * dt
                var nz = p.z + nvz * dt

                if (nx < MIN_X + padX + 0.03f) {
                    nx = MIN_X + padX + 0.03f; nvx = abs(nvx) * 0.42f; nwy *= 0.62f; nwz *= 0.55f
                } else if (nx > MAX_X - padX - 0.03f) {
                    nx = MAX_X - padX - 0.03f; nvx = -abs(nvx) * 0.42f; nwy *= 0.62f; nwz *= 0.55f
                }
                if (nz < MIN_Z + padZ + 0.03f) {
                    nz = MIN_Z + padZ + 0.03f; nvz = abs(nvz) * 0.42f; nwx *= 0.55f; nwy *= 0.62f
                } else if (nz > MAX_Z - padZ - 0.03f) {
                    nz = MAX_Z - padZ - 0.03f; nvz = -abs(nvz) * 0.42f; nwx *= 0.55f; nwy *= 0.62f
                }
                if (ny + maxOff > CEILING_Y - 0.04f) {
                    ny = (CEILING_Y - 0.04f) - maxOff; nvy = -abs(nvy) * 0.32f; nwx *= 0.6f; nwz *= 0.6f
                }

                val targetSurface = supportSurfaceY(nx, nz, p.y + minOff)
                if (ny + minOff <= targetSurface) {
                    ny = targetSurface - minOff
                    if (nvy < -1.05f) {
                        val bounce = (0.28f - p.mass * 0.03f).coerceIn(0.14f, 0.30f)
                        nvy = -nvy * bounce
                        nvx *= 0.70f; nvz *= 0.70f
                        nwx *= 0.52f; nwy *= 0.62f; nwz *= 0.52f
                    } else {
                        nvy = 0f
                        val linDamp = (1f - 8.0f * dt).coerceIn(0f, 1f)
                        val angDamp = (1f - 7.5f * dt).coerceIn(0f, 1f)
                        nvx *= linDamp; nvz *= linDamp
                        nwx *= angDamp; nwy *= angDamp; nwz *= angDamp
                        if (abs(nvx) < 0.02f) nvx = 0f
                        if (abs(nvz) < 0.02f) nvz = 0f
                        if (abs(nwx) < 0.04f) nwx = 0f
                        if (abs(nwy) < 0.04f) nwy = 0f
                        if (abs(nwz) < 0.04f) nwz = 0f
                    }
                } else {
                    val airLin = (1f - 0.32f * dt).coerceIn(0f, 1f)
                    val airAng = (1f - 0.25f * dt).coerceIn(0f, 1f)
                    nvx *= airLin; nvz *= airLin
                    nwx *= airAng; nwy *= airAng; nwz *= airAng
                }

                props[id] = p.copy(
                    x = nx, y = ny, z = nz,
                    qx = nq.x, qy = nq.y, qz = nq.z, qw = nq.w,
                    vx = nvx, vy = nvy, vz = nvz,
                    wx = nwx, wy = nwy, wz = nwz,
                )
            }
        }
        return anyMoving
    }

    fun currentEyeHeight(player: RoomPlayerState): Float =
        if (player.isSeated) 1.18f else 1.56f

    fun forwardVector(yaw: Float, pitch: Float): Vec3 {
        val cp = cos(pitch)
        return Vec3(sin(yaw) * cp, sin(pitch), -cos(yaw) * cp)
    }

    fun rightVector(yaw: Float): Vec3 = Vec3(cos(yaw), 0f, sin(yaw))

    fun upVector(yaw: Float, pitch: Float): Vec3 {
        val f = forwardVector(yaw, pitch)
        val r = rightVector(yaw)
        return Vec3(
            x = r.y * f.z - r.z * f.y,
            y = r.z * f.x - r.x * f.z,
            z = r.x * f.y - r.y * f.x,
        )
    }
}

internal fun DrawScope.renderMinimalistStudioRoom(
    cache: RoomRenderCache,
    playerX: Float,
    playerZ: Float,
    playerYaw: Float,
    playerPitch: Float,
    isSeated: Boolean,
    walkBobPhase: Float,
    focusedId: RoomInteractable?,
    propsMap: Map<RoomInteractable, MovablePropState>,
    roomConfig: RoomCustomConfig,
    acState: AcState,
    wifiOn: Boolean,
    wifiSignalBars: Int,
    pcPowerOn: Boolean,
    isOsDarkTheme: Boolean,
    openWindows: List<WindowState>,
    pcScreenSnapshot: ImageBitmap?,
    customPosterBitmap: ImageBitmap?,
    animTimeSec: Float,
    enterPcProgress: Float,
) {
    val monitorProp = propsMap[RoomInteractable.PC_WORKSTATION] ?: return
    val towerProp = propsMap[RoomInteractable.PC_TOWER] ?: return
    val kbProp = propsMap[RoomInteractable.KEYBOARD] ?: return
    val mouseProp = propsMap[RoomInteractable.MOUSE] ?: return
    val phoneProp = propsMap[RoomInteractable.PHONE]
    val routerProp = propsMap[RoomInteractable.WIFI_ROUTER] ?: return
    val stripProp = propsMap[RoomInteractable.POWER_STRIP]
    val chairProp = propsMap[RoomInteractable.OFFICE_CHAIR] ?: return
    val remoteProp = propsMap[RoomInteractable.AC_REMOTE]
    val acProp = propsMap[RoomInteractable.AC_UNIT]
    val switchProp = propsMap[RoomInteractable.LIGHT_SWITCH]

    val inv = roomConfig.inventoryItems
    val masterOn = roomConfig.powerStripOn
    val effectivePcOn = pcPowerOn && masterOn
    val effectiveWifiOn = wifiOn && masterOn

    val lightFactor = if (roomConfig.lightsOn) {
        val blindMul = if (roomConfig.windowBlindsClosed) 0.88f else 1.0f
        ((0.56f + 0.44f * roomConfig.lightBrightness) * blindMul).coerceIn(0.42f, 1.04f)
    } else {
        if (roomConfig.windowBlindsClosed) 0.24f else 0.34f
    }

    val monPivot = RoomBounds.propPivotY(RoomInteractable.PC_WORKSTATION)
    val monTr = cache.monTr
    monTr.set(monitorProp.x, monitorProp.y, monitorProp.z, monitorProp.qx, monitorProp.qy, monitorProp.qz, monitorProp.qw, monPivot)

    val baseEyeY = (if (isSeated) 1.18f else 1.56f) + sin(walkBobPhase) * 0.022f
    val monFrontX = monTr.dirX(0f, 0f, 1f)
    val monFrontY = monTr.dirY(0f, 0f, 1f)
    val monFrontZ = monTr.dirZ(0f, 0f, 1f)
    val screenCenter = monTr.toWorld(0f, 0.43f, 0.06f)
    val targetX = screenCenter.x + monFrontX * 0.86f
    val targetY = screenCenter.y + monFrontY * 0.86f
    val targetZ = screenCenter.z + monFrontZ * 0.86f
    val lookBackYaw = atan2(-monFrontX, monFrontZ)
    val lookBackPitch = atan2(-monFrontY, sqrt(monFrontX * monFrontX + monFrontZ * monFrontZ))

    val t = enterPcProgress.coerceIn(0f, 1f)
    val ease = t * t * (3f - 2f * t)
    var dyaw = lookBackYaw - playerYaw
    while (dyaw > Math.PI) dyaw -= (2 * Math.PI).toFloat()
    while (dyaw < -Math.PI) dyaw += (2 * Math.PI).toFloat()

    val cam = cache.cam
    cam.update(
        px = playerX + (targetX - playerX) * ease,
        py = baseEyeY + (targetY - baseEyeY) * ease,
        pz = playerZ + (targetZ - playerZ) * ease,
        yaw = playerYaw + dyaw * ease,
        pitch = playerPitch * (1f - ease) + lookBackPitch * ease,
        width = size.width,
        height = size.height,
        fovBoost = ease * 0.42f,
    )

    val wallBack = shadeArgb(roomConfig.wallTheme.backHex.toInt(), lightFactor)
    val wallSide = shadeArgb(roomConfig.wallTheme.sideHex.toInt(), lightFactor)
    val wallLeft = shadeArgb(roomConfig.wallTheme.sideHex.toInt(), lightFactor * 0.94f)
    val ceilingCol = shadeArgb(roomConfig.wallTheme.ceilingHex.toInt(), lightFactor)
    val floorCol = shadeArgb(roomConfig.floorFinish.baseHex.toInt(), lightFactor)
    val seamCol = shadeArgb(roomConfig.floorFinish.seamHex.toInt(), lightFactor)
    drawRect(Color(wallSide))

    val scene = cache.quads
    scene.reset()
    val tr = cache.tr

    val minX = RoomBounds.MIN_X
    val maxX = RoomBounds.MAX_X
    val minZ = RoomBounds.MIN_Z
    val maxZ = RoomBounds.MAX_Z
    val ceilY = RoomBounds.CEILING_Y

    // ---- 1. ARCHITECTURAL STUDIO SHELL (layer = 0) ----
    scene.addQuad(cam, minX, ceilY, minZ, maxX, ceilY, minZ, maxX, ceilY, maxZ, minX, ceilY, maxZ, ceilingCol, layer = 0, localBias = 40f)
    scene.addQuad(cam, minX, 0f, minZ, maxX, 0f, minZ, maxX, 0f, maxZ, minX, 0f, maxZ, floorCol, layer = 0, localBias = 39f)
    scene.addQuad(cam, minX, 0f, minZ, maxX, 0f, minZ, maxX, ceilY, minZ, minX, ceilY, minZ, wallBack, layer = 0, localBias = 37f)
    scene.addQuad(cam, maxX, 0f, minZ, maxX, 0f, maxZ, maxX, ceilY, maxZ, maxX, ceilY, minZ, wallSide, layer = 0, localBias = 37f)
    scene.addQuad(cam, minX, 0f, minZ, minX, 0f, maxZ, minX, ceilY, maxZ, minX, ceilY, minZ, wallLeft, layer = 0, localBias = 37f)
    scene.addQuad(cam, minX, 0f, maxZ, maxX, 0f, maxZ, maxX, ceilY, maxZ, minX, ceilY, maxZ, wallSide, layer = 0, localBias = 37f)

    // Floor seams
    when (roomConfig.floorFinish) {
        FloorFinish.WARM_PARQUET -> {
            val s65 = withAlphaArgb(seamCol, 0.58f)
            val s40 = withAlphaArgb(seamCol, 0.36f)
            for (xi in -10..10) {
                val xf = xi * 0.30f
                scene.addQuad(cam, xf, 0.002f, minZ, xf + 0.008f, 0.002f, minZ, xf + 0.008f, 0.002f, maxZ, xf, 0.002f, maxZ, s65, layer = 0, localBias = 34f)
            }
            for (zi in -2..2) {
                val zf = zi * 1.15f
                scene.addQuad(cam, minX, 0.002f, zf, maxX, 0.002f, zf, maxX, 0.002f, zf + 0.007f, minX, 0.002f, zf + 0.007f, s40, layer = 0, localBias = 34f)
            }
        }
        FloorFinish.MICRO_CEMENT, FloorFinish.DARK_SLATE -> {
            for (xi in -2..2) {
                val xf = xi * 1.15f
                scene.addQuad(cam, xf, 0.002f, minZ, xf + 0.012f, 0.002f, minZ, xf + 0.012f, 0.002f, maxZ, xf, 0.002f, maxZ, seamCol, layer = 0, localBias = 34f)
            }
            for (zi in -1..1) {
                val zf = zi * 1.35f
                scene.addQuad(cam, minX, 0.002f, zf, maxX, 0.002f, zf, maxX, 0.002f, zf + 0.012f, minX, 0.002f, zf + 0.012f, seamCol, layer = 0, localBias = 34f)
            }
        }
    }

    // Soft daylight wash from left window (dimmed when blinds are closed)
    if (!roomConfig.windowBlindsClosed) {
        val windowGlowAlpha = if (roomConfig.lightsOn) 0.22f else 0.11f
        scene.addQuad(cam, minX + 0.1f, 0.004f, -1.6f, 0.45f, 0.004f, -1.6f, 1.15f, 0.004f, 0.9f, minX + 0.1f, 0.004f, 1.1f, withAlphaArgb(0xFFFFFFFF.toInt(), windowGlowAlpha), layer = 0, localBias = 32f)
    }

    // Minimalist rounded studio rug
    tr.set(0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    scene.addRoundedBoxT(cam, tr, -0.10f, -1.08f, 0.001f, 0.007f, 1.45f, 0.94f, 0.12f, 0xFF9EA6B2.toInt(), lightFactor * 0.92f, cornerSegs = 2, layer = 0, groupDepth = cam.forwardDepth(-0.10f, 0.004f, -1.08f), localBias = 31f)

    // Baseboard trim
    val baseH = 0.09f
    val baseCol = shadeArgb(0xFF8C94A0.toInt(), lightFactor)
    scene.addQuad(cam, minX, 0f, minZ + 0.008f, maxX, 0f, minZ + 0.008f, maxX, baseH, minZ + 0.008f, minX, baseH, minZ + 0.008f, baseCol, layer = 0, localBias = 30f)
    scene.addQuad(cam, minX + 0.008f, 0f, minZ, minX + 0.008f, 0f, maxZ, minX + 0.008f, baseH, maxZ, minX + 0.008f, baseH, minZ, shadeArgb(baseCol, 0.92f), layer = 0, localBias = 30f)
    scene.addQuad(cam, maxX - 0.008f, 0f, minZ, maxX - 0.008f, 0f, maxZ, maxX - 0.008f, baseH, maxZ, maxX - 0.008f, baseH, minZ, baseCol, layer = 0, localBias = 30f)
    scene.addQuad(cam, minX, 0f, maxZ - 0.008f, maxX, 0f, maxZ - 0.008f, maxX, baseH, maxZ - 0.008f, minX, baseH, maxZ - 0.008f, baseCol, layer = 0, localBias = 30f)

    // Wall electrical outlet near right leg for power strip cord
    scene.addRoundedBoxT(cam, tr, 1.38f, minZ + 0.015f, 0.24f, 0.36f, 0.045f, 0.012f, 0.008f, 0xFFF1F5F9.toInt(), lightFactor, cornerSegs = 1, layer = 1, localBias = 28f)
    scene.addQuad(cam, 1.36f, 0.28f, minZ + 0.028f, 1.40f, 0.28f, minZ + 0.028f, 1.40f, 0.32f, minZ + 0.028f, 1.36f, 0.32f, minZ + 0.028f, 0xFF1E293B.toInt(), layer = 1, localBias = 26f)

    // Acoustic wood slats
    val slatCol = shadeArgb(0xFF9E8060.toInt(), lightFactor)
    val slatDark = shadeArgb(0xFF282C33.toInt(), lightFactor)
    scene.addQuad(cam, -2.65f, 0.09f, minZ + 0.011f, -1.58f, 0.09f, minZ + 0.011f, -1.58f, ceilY - 0.08f, minZ + 0.011f, -2.65f, ceilY - 0.08f, minZ + 0.011f, slatDark, layer = 0, localBias = 29f)
    for (si in 0..9) {
        val sx = -2.62f + si * 0.105f
        scene.addQuad(cam, sx, 0.09f, minZ + 0.016f, sx + 0.056f, 0.09f, minZ + 0.016f, sx + 0.056f, ceilY - 0.08f, minZ + 0.016f, sx, ceilY - 0.08f, minZ + 0.016f, slatCol, layer = 0, localBias = 28f)
    }

    // Customizable framed wall poster (supports PosterFrameStyle + direct Files image texture!)
    val posterFocused = focusedId == RoomInteractable.WALL_POSTER
    val frameBase = shadeArgb(roomConfig.posterFrameStyle.hex.toInt(), lightFactor)
    val frameStroke = if (posterFocused) 0xFF38BDF8.toInt() else 0
    scene.addQuad(cam, 1.96f, 1.13f, minZ + 0.018f, 2.70f, 1.13f, minZ + 0.018f, 2.70f, 2.04f, minZ + 0.018f, 1.96f, 2.04f, minZ + 0.018f, frameBase, strokeArgb = frameStroke, strokeWidth = 2.6f, layer = 1, localBias = 28f)
    scene.addQuad(cam, 2.02f, 1.19f, minZ + 0.022f, 2.64f, 1.19f, minZ + 0.022f, 2.64f, 1.98f, minZ + 0.022f, 2.02f, 1.98f, minZ + 0.022f, shadeArgb(0xFFF3F4F6.toInt(), lightFactor), layer = 1, localBias = 27f)
    if (customPosterBitmap == null) {
        scene.addQuad(cam, 2.11f, 1.31f, minZ + 0.025f, 2.55f, 1.31f, minZ + 0.025f, 2.55f, 1.85f, minZ + 0.025f, 2.11f, 1.85f, minZ + 0.025f, shadeArgb(0xFF0EA5E9.toInt(), lightFactor * 0.92f), layer = 1, localBias = 26f)
        scene.addQuad(cam, 2.17f, 1.31f, minZ + 0.027f, 2.49f, 1.31f, minZ + 0.027f, 2.33f, 1.69f, minZ + 0.027f, 2.17f, 1.31f, minZ + 0.027f, shadeArgb(0xFF1E293B.toInt(), lightFactor), layer = 1, localBias = 25f)
    }

    // Floating shelf + sculpted round ceramic planter + organic dome plant canopy
    scene.addRoundedBoxT(cam, tr, maxX - 0.115f, -0.42f, 1.36f, 1.40f, 0.11f, 0.68f, 0.022f, 0xFF5D4332.toInt(), lightFactor, cornerSegs = 2, layer = 1, localBias = 24f)
    scene.addCylinderYT(cam, tr, maxX - 0.11f, -0.40f, 1.40f, 1.54f, 0.052f, 0.062f, segments = 12, sideArgb = 0xFFF1F5F9.toInt(), capArgb = 0xFF3E2C20.toInt(), lightFactor = lightFactor, layer = 1, localBias = 23f)
    scene.addSmoothDomeT(cam, tr, maxX - 0.11f, 1.54f, -0.40f, 0.092f, 0.115f, 0.092f, 0xFF22C55E.toInt(), lightFactor, rings = 3, segments = 10, layer = 1, localBias = 22f)

    // Recessed linear ceiling lights
    for (lz in listOf(-1.25f, 0.95f)) {
        scene.addQuad(cam, -1.35f, ceilY - 0.012f, lz - 0.065f, 1.15f, ceilY - 0.012f, lz - 0.065f, 1.15f, ceilY - 0.012f, lz + 0.065f, -1.35f, ceilY - 0.012f, lz + 0.065f, shadeArgb(0xFFC4C9D2.toInt(), lightFactor), layer = 0, localBias = 27f)
        val bulbCol = if (roomConfig.lightsOn) withAlphaArgb(roomConfig.lightMood.tintHex.toInt(), (0.62f + 0.38f * roomConfig.lightBrightness).coerceIn(0.45f, 1f)) else 0xFF4B5563.toInt()
        scene.addQuad(cam, -1.32f, ceilY - 0.016f, lz - 0.040f, 1.12f, ceilY - 0.016f, lz - 0.040f, 1.12f, ceilY - 0.016f, lz + 0.040f, -1.32f, ceilY - 0.016f, lz + 0.040f, bulbCol, layer = 0, localBias = 26f)
    }

    // Wall RGB ambient spill behind PC tower
    if (effectivePcOn) {
        val wallGlow = withAlphaArgb(fanRgbArgb(roomConfig.fanRgbMode, animTimeSec, 120f), if (roomConfig.lightsOn) 0.15f else 0.30f)
        scene.addQuad(cam, towerProp.x - 0.35f, 0.72f, minZ + 0.019f, towerProp.x + 0.35f, 0.72f, minZ + 0.019f, towerProp.x + 0.35f, 1.55f, minZ + 0.019f, towerProp.x - 0.35f, 1.55f, minZ + 0.019f, wallGlow, layer = 0, localBias = 25f)
    }

    // Left window + optional architectural Venetian blinds
    val wx = minX + 0.016f
    scene.addQuad(cam, wx, 0.55f, -1.55f, wx, 0.55f, 1.05f, wx, 2.52f, 1.05f, wx, 2.52f, -1.55f, 0xFF26292E.toInt(), layer = 0, localBias = 26f)
    val skyCol = if (roomConfig.windowBlindsClosed) 0xFF5A6577.toInt() else shadeArgb(0xFFF3F8FF.toInt(), if (roomConfig.lightsOn) 1f else 0.45f)
    scene.addQuad(cam, wx + 0.008f, 0.60f, -1.50f, wx + 0.008f, 0.60f, 1.00f, wx + 0.008f, 2.47f, 1.00f, wx + 0.008f, 2.47f, -1.50f, skyCol, layer = 0, localBias = 25f)
    if (roomConfig.windowBlindsClosed) {
        val slat = shadeArgb(0xFFD5DCE6.toInt(), lightFactor)
        for (bi in 0..10) {
            val by = 0.64f + bi * 0.17f
            scene.addQuad(cam, wx + 0.018f, by, -1.49f, wx + 0.018f, by, 0.99f, wx + 0.018f, by + 0.11f, 0.99f, wx + 0.018f, by + 0.11f, -1.49f, slat, layer = 0, localBias = 24f)
        }
    } else {
        scene.addQuad(cam, wx + 0.010f, 0.60f, -1.50f, wx + 0.010f, 0.60f, 1.00f, wx + 0.010f, 1.25f, 1.00f, wx + 0.010f, 1.25f, -1.50f, shadeArgb(0xFFDDE7F3.toInt(), if (roomConfig.lightsOn) 1f else 0.40f), layer = 0, localBias = 24f)
    }
    scene.addQuad(cam, wx + 0.014f, 0.55f, -0.27f, wx + 0.014f, 0.55f, -0.23f, wx + 0.014f, 2.52f, -0.23f, wx + 0.014f, 2.52f, -0.27f, 0xFF26292E.toInt(), layer = 0, localBias = 23f)

    // Flush door on +Z wall
    val dz = maxZ - 0.016f
    scene.addQuad(cam, -0.56f, 0.01f, dz, 0.48f, 0.01f, dz, 0.48f, 2.22f, dz, -0.56f, 2.22f, dz, shadeArgb(0xFF9EA4AD.toInt(), lightFactor), layer = 0, localBias = 26f)
    scene.addQuad(cam, -0.52f, 0.02f, dz - 0.008f, 0.44f, 0.02f, dz - 0.008f, 0.44f, 2.18f, dz - 0.008f, -0.52f, 2.18f, dz - 0.008f, shadeArgb(0xFFD2D6DC.toInt(), lightFactor), layer = 0, localBias = 25f)
    scene.addQuad(cam, -0.42f, 1.00f, dz - 0.024f, -0.37f, 1.00f, dz - 0.024f, -0.37f, 1.12f, dz - 0.024f, -0.42f, 1.12f, dz - 0.024f, 0xFF272A30.toInt(), layer = 0, localBias = 24f)
    scene.addQuad(cam, -0.40f, 1.05f, dz - 0.042f, -0.27f, 1.05f, dz - 0.042f, -0.27f, 1.078f, dz - 0.042f, -0.40f, 1.078f, dz - 0.042f, 0xFF1F2227.toInt(), layer = 0, localBias = 23f)

    // ---- 2. GROUNDED SOFT SHADOWS (layer = 1 / 2) ----
    scene.addQuad(cam, -1.44f, 0.006f, -2.44f, 1.24f, 0.006f, -2.44f, 1.24f, 0.006f, -1.50f, -1.44f, 0.006f, -1.50f, 0x26000000, layer = 1, localBias = 20f)
    for (p in propsMap.values) {
        if (!p.canGrab || p.id.name in inv) continue
        val pv = RoomBounds.propPivotY(p.id)
        val minOff = RoomBounds.lowestRotatedOffsetY(p, p.quat(), pv)
        val bottomY = p.y + minOff
        val overDesk = RoomBounds.isOverDesk(p.x, p.z) && bottomY >= RoomBounds.DESK_TOP_Y - 0.14f
        val shY = if (overDesk) RoomBounds.DESK_TOP_Y + 0.003f else 0.007f
        val distH = (bottomY - (shY - 0.005f)).coerceAtLeast(0f)
        val alpha = (0.24f - distH * 0.12f).coerceIn(0.05f, 0.24f)
        val sLayer = if (overDesk) 2 else 1
        val sBias = if (overDesk) -0.09f else 18f
        scene.addQuad(
            cam,
            p.x - p.halfW * 1.12f, shY, p.z - p.halfD * 1.12f,
            p.x + p.halfW * 1.12f, shY, p.z - p.halfD * 1.12f,
            p.x + p.halfW * 1.12f, shY, p.z + p.halfD * 1.12f,
            p.x - p.halfW * 1.12f, shY, p.z + p.halfD * 1.12f,
            withAlphaArgb(0xFF000000.toInt(), alpha),
            layer = sLayer,
            groupDepth = cam.forwardDepth(p.x, shY, p.z) + 0.05f,
            localBias = sBias,
        )
    }

    // ---- 3. FIXED WALL FIXTURES (layer = 1) ----
    acProp?.let {
        tr.set(it.x, it.y, it.z, it.qx, it.qy, it.qz, it.qw, RoomBounds.propPivotY(RoomInteractable.AC_UNIT))
        scene.addAirConditioner(cam, tr, acState, focusedId == RoomInteractable.AC_UNIT, lightFactor, animTimeSec)
    }
    switchProp?.let {
        tr.set(it.x, it.y, it.z, it.qx, it.qy, it.qz, it.qw, RoomBounds.propPivotY(RoomInteractable.LIGHT_SWITCH))
        scene.addLightSwitch(cam, tr, roomConfig.lightsOn, focusedId == RoomInteractable.LIGHT_SWITCH, lightFactor)
    }

    // ---- 4. STUDIO DESK & CURVED POWER CABLES (layer = 2) ----
    scene.addStudioDesk(cam, roomConfig, lightFactor, animTimeSec, tr)
    stripProp?.let { sp ->
        if (sp.id.name !in inv) {
            val cordCol = shadeArgb(0xFF1F242D.toInt(), lightFactor)
            // Wall socket -> Power Strip
            scene.addCurvedCableWorld(cam, 1.38f, 0.29f, minZ + 0.03f, 1.32f, 0.02f, -2.52f, sp.x + 0.16f, sp.y + 0.02f, sp.z, 0.008f, cordCol, segments = 7, layer = 2, localBias = 0.20f)
            // Power Strip -> PC Tower
            scene.addCurvedCableWorld(cam, sp.x - 0.02f, sp.y + 0.04f, sp.z - 0.02f, (sp.x + towerProp.x) * 0.5f, 0.36f, minZ + 0.14f, towerProp.x, towerProp.y + 0.08f, towerProp.z - 0.24f, 0.007f, cordCol, segments = 7, layer = 2, localBias = 0.18f)
            // Power Strip -> Monitor
            scene.addCurvedCableWorld(cam, sp.x - 0.08f, sp.y + 0.04f, sp.z - 0.02f, 0.32f, 0.42f, minZ + 0.15f, monitorProp.x + 0.14f, monitorProp.y + 0.22f, monitorProp.z - 0.04f, 0.006f, cordCol, segments = 8, layer = 2, localBias = 0.18f)
        }
    }

    // ---- 5. SCULPTED 3D PROPS (layer = 3) ----
    scene.addUltrawideMonitor(cam, monTr, effectivePcOn, monitorProp.isHeld, focusedId == RoomInteractable.PC_WORKSTATION, lightFactor, animTimeSec)

    tr.set(towerProp.x, towerProp.y, towerProp.z, towerProp.qx, towerProp.qy, towerProp.qz, towerProp.qw, RoomBounds.propPivotY(RoomInteractable.PC_TOWER))
    scene.addPcTowerModel(cam, tr, effectivePcOn, roomConfig.fanRgbMode, towerProp.isHeld, focusedId == RoomInteractable.PC_TOWER, lightFactor, animTimeSec)

    tr.set(kbProp.x, kbProp.y, kbProp.z, kbProp.qx, kbProp.qy, kbProp.qz, kbProp.qw, RoomBounds.propPivotY(RoomInteractable.KEYBOARD))
    scene.addMechanicalKeyboard(cam, tr, effectivePcOn, kbProp.isHeld, focusedId == RoomInteractable.KEYBOARD, lightFactor, animTimeSec)

    tr.set(mouseProp.x, mouseProp.y, mouseProp.z, mouseProp.qx, mouseProp.qy, mouseProp.qz, mouseProp.qw, RoomBounds.propPivotY(RoomInteractable.MOUSE))
    scene.addWirelessMouse(cam, tr, effectivePcOn, mouseProp.isHeld, focusedId == RoomInteractable.MOUSE, lightFactor, animTimeSec)

    phoneProp?.let { pp ->
        if (RoomInteractable.PHONE.name !in inv) {
            tr.set(pp.x, pp.y, pp.z, pp.qx, pp.qy, pp.qz, pp.qw, RoomBounds.propPivotY(RoomInteractable.PHONE))
            scene.addSmartphoneModel(cam, tr, pp.isHeld, focusedId == RoomInteractable.PHONE, lightFactor, animTimeSec)
        }
    }

    stripProp?.let { sp ->
        if (RoomInteractable.POWER_STRIP.name !in inv) {
            tr.set(sp.x, sp.y, sp.z, sp.qx, sp.qy, sp.qz, sp.qw, RoomBounds.propPivotY(RoomInteractable.POWER_STRIP))
            scene.addPowerStripModel(cam, tr, masterOn, sp.isHeld, focusedId == RoomInteractable.POWER_STRIP, lightFactor)
        }
    }

    tr.set(routerProp.x, routerProp.y, routerProp.z, routerProp.qx, routerProp.qy, routerProp.qz, routerProp.qw, RoomBounds.propPivotY(RoomInteractable.WIFI_ROUTER))
    scene.addWifiRouter(cam, tr, effectiveWifiOn, if (effectiveWifiOn) wifiSignalBars else 0, routerProp.isHeld, focusedId == RoomInteractable.WIFI_ROUTER, lightFactor)

    remoteProp?.let {
        if (RoomInteractable.AC_REMOTE.name !in inv) {
            tr.set(it.x, it.y, it.z, it.qx, it.qy, it.qz, it.qw, RoomBounds.propPivotY(RoomInteractable.AC_REMOTE))
            scene.addAcRemote(cam, tr, acState, it.isHeld, focusedId == RoomInteractable.AC_REMOTE, lightFactor)
        }
    }

    tr.set(chairProp.x, chairProp.y, chairProp.z, chairProp.qx, chairProp.qy, chairProp.qz, chairProp.qw, RoomBounds.propPivotY(RoomInteractable.OFFICE_CHAIR))
    scene.addErgonomicChair(cam, tr, chairProp.isHeld, focusedId == RoomInteractable.OFFICE_CHAIR, lightFactor)

    // Single zero-allocation nativeCanvas draw pass!
    drawIntoCanvas { composeCanvas ->
        val native = composeCanvas.nativeCanvas
        scene.sortAndDraw(native, cam)

        // Draw custom user poster image mapped precisely into the 3D wall frame!
        if (customPosterBitmap != null) {
            if (cache.cachedPosterRef !== customPosterBitmap) {
                cache.cachedPosterRef = customPosterBitmap
                cache.cachedPosterAndroid = runCatching { customPosterBitmap.asAndroidBitmap() }.getOrNull()
            }
            cache.cachedPosterAndroid?.let { bmp ->
                drawTexturedQuad(
                    native = native,
                    cache = cache,
                    cam = cam,
                    tl = Vec3(2.04f, 1.96f, minZ + 0.025f),
                    tr = Vec3(2.62f, 1.96f, minZ + 0.025f),
                    br = Vec3(2.62f, 1.21f, minZ + 0.025f),
                    bl = Vec3(2.04f, 1.21f, minZ + 0.025f),
                    bmp = bmp,
                )
            }
        }
    }

    // ---- 6. LIVE MONITOR SCREEN ----
    val screenTL = monTr.toWorld(-0.535f, 0.718f, 0.062f)
    val screenTR = monTr.toWorld(0.535f, 0.718f, 0.062f)
    val screenBR = monTr.toWorld(0.535f, 0.148f, 0.062f)
    val screenBL = monTr.toWorld(-0.535f, 0.148f, 0.062f)
    val scx = (screenTL.x + screenBR.x) * 0.5f
    val scy = (screenTL.y + screenBR.y) * 0.5f
    val scz = (screenTL.z + screenBR.z) * 0.5f
    if (isFrontFacingRaw(scx, scy, scz, monFrontX, monFrontY, monFrontZ, cam)) {
        var drawnLive = false
        if (effectivePcOn && pcScreenSnapshot != null) {
            if (cache.cachedScreenRef !== pcScreenSnapshot) {
                cache.cachedScreenRef = pcScreenSnapshot
                cache.cachedScreenAndroid = runCatching { pcScreenSnapshot.asAndroidBitmap() }.getOrNull()
            }
            cache.cachedScreenAndroid?.let { bmp ->
                drawIntoCanvas { composeCanvas ->
                    drawnLive = drawMonitorBitmap(composeCanvas.nativeCanvas, cache, cam, screenTL, screenTR, screenBR, screenBL, bmp)
                }
            }
        }
        if (!drawnLive) {
            scene.reset()
            if (effectivePcOn) {
                val bg = if (isOsDarkTheme) 0xFF0A1D3B.toInt() else 0xFFDFECFA.toInt()
                val accent = if (isOsDarkTheme) 0xFF38BDF8.toInt() else 0xFF0284C7.toInt()
                val barBg = if (isOsDarkTheme) 0xE0111827.toInt() else 0xE6F1F5F9.toInt()
                scene.addQuadT(cam, monTr, -0.535f, 0.148f, 0.062f, 0.535f, 0.148f, 0.062f, 0.535f, 0.718f, 0.062f, -0.535f, 0.718f, 0.062f, bg, layer = 4, localBias = 5f)
                scene.addQuadT(cam, monTr, -0.32f, 0.21f, 0.063f, 0.34f, 0.21f, 0.063f, 0.20f, 0.63f, 0.063f, -0.18f, 0.57f, 0.063f, withAlphaArgb(accent, 0.55f), layer = 4, localBias = 4f)
                val visible = openWindows.filter { !it.isMinimized }.sortedBy { it.zIndex }
                visible.takeLast(2).forEachIndexed { idx, _ ->
                    val off = idx * 0.05f
                    scene.addQuadT(cam, monTr, -0.40f + off, 0.25f - off * 0.3f, 0.064f + idx * 0.001f, 0.34f + off, 0.25f - off * 0.3f, 0.064f + idx * 0.001f, 0.34f + off, 0.65f - off * 0.3f, 0.064f + idx * 0.001f, -0.40f + off, 0.65f - off * 0.3f, 0.064f + idx * 0.001f, if (isOsDarkTheme) 0xEE141B29.toInt() else 0xF5FFFFFF.toInt(), strokeArgb = 0xFF475569.toInt(), strokeWidth = 1f, layer = 4, localBias = 3f - idx * 0.5f)
                }
                scene.addQuadT(cam, monTr, -0.535f, 0.148f, 0.066f, 0.535f, 0.148f, 0.066f, 0.535f, 0.196f, 0.066f, -0.535f, 0.196f, 0.066f, barBg, layer = 4, localBias = 1f)
                scene.addQuadT(cam, monTr, -0.08f, 0.160f, 0.067f, -0.045f, 0.160f, 0.067f, -0.045f, 0.184f, 0.067f, -0.08f, 0.184f, 0.067f, accent, layer = 4, localBias = 0f)
                scene.addQuadT(cam, monTr, 0.46f, 0.164f, 0.067f, 0.49f, 0.164f, 0.067f, 0.49f, 0.180f, 0.067f, 0.46f, 0.180f, 0.067f, if (effectiveWifiOn && wifiSignalBars > 0) 0xFF10B981.toInt() else 0xFFF43F5E.toInt(), layer = 4, localBias = 0f)
            } else {
                scene.addQuad(cam, screenBL.x, screenBL.y, screenBL.z, screenBR.x, screenBR.y, screenBR.z, screenTR.x, screenTR.y, screenTR.z, screenTL.x, screenTL.y, screenTL.z, 0xFF090B0F.toInt(), layer = 4, localBias = 0f)
            }
            scene.addQuadT(cam, monTr, -0.535f, 0.718f, 0.068f, -0.12f, 0.718f, 0.068f, -0.34f, 0.148f, 0.068f, -0.535f, 0.148f, 0.068f, 0x0CFFFFFF, layer = 4, localBias = -1f)
            drawIntoCanvas { composeCanvas -> scene.sortAndDraw(composeCanvas.nativeCanvas, cam) }
        }
    }

    // Light Mood atmospheric tint overlay
    if (roomConfig.lightMood != LightMood.NEUTRAL && roomConfig.lightMood.overlayAlpha > 0.001f) {
        drawRect(Color(roomConfig.lightMood.tintHex).copy(alpha = if (roomConfig.lightsOn) roomConfig.lightMood.overlayAlpha else roomConfig.lightMood.overlayAlpha * 0.55f))
    }

    if (!roomConfig.lightsOn) {
        drawRect(Color(0xFF0B1120).copy(alpha = if (roomConfig.windowBlindsClosed) 0.34f else 0.22f))
    }

    if (enterPcProgress > 0.08f) {
        drawRect(Color(0xFF0A1220).copy(alpha = (enterPcProgress * 0.72f).coerceIn(0f, 0.75f)))
    }
}

private fun drawTexturedQuad(
    native: android.graphics.Canvas,
    cache: RoomRenderCache,
    cam: CameraBasis,
    tl: Vec3, tr: Vec3, br: Vec3, bl: Vec3,
    bmp: Bitmap,
) {
    val cTL = worldToCamera(tl, cam); val cTR = worldToCamera(tr, cam)
    val cBR = worldToCamera(br, cam); val cBL = worldToCamera(bl, cam)
    if (cTL.z <= NEAR_PLANE || cTR.z <= NEAR_PLANE || cBR.z <= NEAR_PLANE || cBL.z <= NEAR_PLANE) return
    val pTL = projectCam(cTL, cam); val pTR = projectCam(cTR, cam)
    val pBR = projectCam(cBR, cam); val pBL = projectCam(cBL, cam)
    val cross = (pTR.x - pTL.x) * (pBL.y - pTL.y) - (pTR.y - pTL.y) * (pBL.x - pTL.x)
    if (cross <= 20f || bmp.width < 4 || bmp.height < 4) return

    val bw = bmp.width.toFloat()
    val bh = bmp.height.toFloat()
    val src = cache.quads.scratchSrc
    val dst = cache.quads.scratchDst
    src[0] = 0f; src[1] = 0f; src[2] = bw; src[3] = 0f; src[4] = bw; src[5] = bh; src[6] = 0f; src[7] = bh
    dst[0] = pTL.x; dst[1] = pTL.y; dst[2] = pTR.x; dst[3] = pTR.y; dst[4] = pBR.x; dst[5] = pBR.y; dst[6] = pBL.x; dst[7] = pBL.y
    val m = cache.quads.scratchMatrix
    m.reset()
    if (m.setPolyToPoly(src, 0, dst, 0, 4)) {
        runCatching { native.drawBitmap(bmp, m, cache.quads.bitmapPaint) }
    }
}

private fun drawMonitorBitmap(
    native: android.graphics.Canvas,
    cache: RoomRenderCache,
    cam: CameraBasis,
    tl: Vec3, tr: Vec3, br: Vec3, bl: Vec3,
    bmp: Bitmap,
): Boolean {
    val cTL = worldToCamera(tl, cam); val cTR = worldToCamera(tr, cam)
    val cBR = worldToCamera(br, cam); val cBL = worldToCamera(bl, cam)
    if (cTL.z <= NEAR_PLANE || cTR.z <= NEAR_PLANE || cBR.z <= NEAR_PLANE || cBL.z <= NEAR_PLANE) return false
    val pTL = projectCam(cTL, cam); val pTR = projectCam(cTR, cam)
    val pBR = projectCam(cBR, cam); val pBL = projectCam(cBL, cam)
    val cross = (pTR.x - pTL.x) * (pBL.y - pTL.y) - (pTR.y - pTL.y) * (pBL.x - pTL.x)
    if (cross <= 40f || bmp.width < 10 || bmp.height < 10) return false

    return try {
        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        val src = cache.quads.scratchSrc
        val dst = cache.quads.scratchDst
        val m = cache.quads.scratchMatrix
        if (bw >= bh * 1.15f) {
            src[0] = 0f; src[1] = 0f; src[2] = bw; src[3] = 0f; src[4] = bw; src[5] = bh; src[6] = 0f; src[7] = bh
            dst[0] = pTL.x; dst[1] = pTL.y; dst[2] = pTR.x; dst[3] = pTR.y; dst[4] = pBR.x; dst[5] = pBR.y; dst[6] = pBL.x; dst[7] = pBL.y
            m.reset()
            if (m.setPolyToPoly(src, 0, dst, 0, 4)) native.drawBitmap(bmp, m, cache.quads.bitmapPaint)
        } else {
            val taskbarRatio = 0.085f
            val mainCropH = min(bw * 0.50f, bh * (1f - taskbarRatio))
            val mainSrcTop = ((bh * (1f - taskbarRatio)) - mainCropH) * 0.25f
            val sTL = lerpOffset(pTL, pBL, 0.88f)
            val sTR = lerpOffset(pTR, pBR, 0.88f)
            cache.clipPath.rewind()
            cache.clipPath.moveTo(pTL.x, pTL.y); cache.clipPath.lineTo(pTR.x, pTR.y); cache.clipPath.lineTo(sTR.x, sTR.y); cache.clipPath.lineTo(sTL.x, sTL.y); cache.clipPath.close()
            src[0] = 0f; src[1] = mainSrcTop; src[2] = bw; src[3] = mainSrcTop; src[4] = bw; src[5] = mainSrcTop + mainCropH; src[6] = 0f; src[7] = mainSrcTop + mainCropH
            dst[0] = pTL.x; dst[1] = pTL.y; dst[2] = pTR.x; dst[3] = pTR.y; dst[4] = sTR.x; dst[5] = sTR.y; dst[6] = sTL.x; dst[7] = sTL.y
            m.reset()
            if (m.setPolyToPoly(src, 0, dst, 0, 4)) {
                native.save(); native.clipPath(cache.clipPath); native.drawBitmap(bmp, m, cache.quads.bitmapPaint); native.restore()
            }
            val barTop = bh * (1f - taskbarRatio)
            cache.clipPath.rewind()
            cache.clipPath.moveTo(sTL.x, sTL.y); cache.clipPath.lineTo(sTR.x, sTR.y); cache.clipPath.lineTo(pBR.x, pBR.y); cache.clipPath.lineTo(pBL.x, pBL.y); cache.clipPath.close()
            src[0] = 0f; src[1] = barTop; src[2] = bw; src[3] = barTop; src[4] = bw; src[5] = bh; src[6] = 0f; src[7] = bh
            dst[0] = sTL.x; dst[1] = sTL.y; dst[2] = sTR.x; dst[3] = sTR.y; dst[4] = pBR.x; dst[5] = pBR.y; dst[6] = pBL.x; dst[7] = pBL.y
            m.reset()
            if (m.setPolyToPoly(src, 0, dst, 0, 4)) {
                native.save(); native.clipPath(cache.clipPath); native.drawBitmap(bmp, m, cache.quads.bitmapPaint); native.restore()
            }
        }
        true
    } catch (_: Exception) {
        false
    }
}

private fun lerpOffset(a: Offset, b: Offset, f: Float): Offset =
    Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
