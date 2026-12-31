package com.example.ui.room

import com.example.model.AcState
import com.example.model.DeskFinish
import com.example.model.FanRgbMode
import com.example.model.LedStripMode
import com.example.model.RoomCustomConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun ledStripArgb(mode: LedStripMode, animTimeSec: Float): Int = when (mode) {
    LedStripMode.OFF -> 0
    LedStripMode.CYAN -> 0xFF38BDF8.toInt()
    LedStripMode.PURPLE -> 0xFFA855F7.toInt()
    LedStripMode.WARM_GOLD -> 0xFFFBBF24.toInt()
    LedStripMode.RGB_CYCLE -> hsvArgb(animTimeSec * 72f, 0.92f, 1f)
}

internal fun fanRgbArgb(mode: FanRgbMode, animTimeSec: Float, phaseOffset: Float): Int = when (mode) {
    FanRgbMode.RAINBOW -> hsvArgb(animTimeSec * 92f + phaseOffset, 0.95f, 1f)
    FanRgbMode.CYAN -> 0xFF38BDF8.toInt()
    FanRgbMode.PURPLE -> 0xFFA855F7.toInt()
    FanRgbMode.WHITE -> 0xFFF1F5F9.toInt()
}

internal fun QuadBuffer.addStudioDesk(
    cam: CameraBasis,
    roomCfg: RoomCustomConfig,
    lightFactor: Float,
    animTimeSec: Float,
    scratchTr: PropTransform,
) {
    val dMinX = RoomBounds.DESK_MIN_X
    val dMaxX = RoomBounds.DESK_MAX_X
    val dMinZ = RoomBounds.DESK_MIN_Z
    val dMaxZ = RoomBounds.DESK_MAX_Z
    val dTop = RoomBounds.DESK_TOP_Y
    val dCx = (dMinX + dMaxX) * 0.5f
    val dCz = (dMinZ + dMaxZ) * 0.5f
    val dHalfW = (dMaxX - dMinX) * 0.5f
    val dHalfD = (dMaxZ - dMinZ) * 0.5f
    val dDepth = cam.forwardDepth(dCx, dTop * 0.5f, dCz)

    val topArgb = roomCfg.deskFinish.topHex.toInt()
    val edgeArgb = roomCfg.deskFinish.edgeHex.toInt()
    val legArgb = roomCfg.deskFinish.legHex.toInt()

    // Smooth steel T-legs with rounded foot caps & cylindrical columns
    val leftX = dMinX + 0.14f
    val rightX = dMaxX - 0.14f
    scratchTr.set(0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    for (lx in listOf(leftX, rightX)) {
        addRoundedBoxT(cam, scratchTr, lx, dCz, 0.012f, 0.048f, 0.036f, dHalfD - 0.06f, 0.028f, legArgb, lightFactor, bevelTop = 0.01f, cornerSegs = 2, layer = 2, groupDepth = dDepth, localBias = 0.25f)
        addCylinderYT(cam, scratchTr, lx, dMinZ + 0.10f, 0f, 0.015f, 0.030f, 0.026f, segments = 8, sideArgb = 0xFF1F242D.toInt(), capArgb = 0xFF1F242D.toInt(), lightFactor = lightFactor, layer = 2, groupDepth = dDepth, localBias = 0.26f)
        addCylinderYT(cam, scratchTr, lx, dMaxZ - 0.10f, 0f, 0.015f, 0.030f, 0.026f, segments = 8, sideArgb = 0xFF1F242D.toInt(), capArgb = 0xFF1F242D.toInt(), lightFactor = lightFactor, layer = 2, groupDepth = dDepth, localBias = 0.26f)
        addCylinderYT(cam, scratchTr, lx, -2.02f, 0.044f, dTop - 0.055f, 0.032f, 0.028f, segments = 10, sideArgb = legArgb, capArgb = legArgb, lightFactor = lightFactor, layer = 2, groupDepth = dDepth, localBias = 0.22f)
        addRoundedBoxT(cam, scratchTr, lx, dCz, dTop - 0.066f, dTop - 0.040f, 0.040f, dHalfD - 0.10f, 0.022f, legArgb, lightFactor, cornerSegs = 1, layer = 2, groupDepth = dDepth, localBias = 0.20f)
    }

    // Rear beam & cable tray
    addRoundedBoxT(cam, scratchTr, dCx, dMinZ + 0.16f, dTop - 0.12f, dTop - 0.075f, (rightX - leftX) * 0.5f - 0.02f, 0.026f, 0.014f, legArgb, lightFactor, cornerSegs = 1, layer = 2, groupDepth = dDepth, localBias = 0.23f)
    addRoundedBoxT(cam, scratchTr, -0.02f, dMinZ + 0.095f, dTop - 0.155f, dTop - 0.095f, 0.56f, 0.055f, 0.018f, 0xFF1B1E24.toInt(), lightFactor, bevelBottom = 0.01f, cornerSegs = 1, layer = 2, groupDepth = dDepth, localBias = 0.24f)

    // Continuous sculpted rounded-edge desk slab with subtle underside chamfer
    addRoundedBoxT(cam, scratchTr, dCx, dCz, dTop - 0.042f, dTop, dHalfW, dHalfD, 0.048f, topArgb, lightFactor, bevelTop = 0.005f, bevelBottom = 0.014f, cornerSegs = 3, layer = 2, groupDepth = dDepth, localBias = 0.06f)
    // Edge trim shadow band
    addQuad(cam, dMinX + 0.04f, dTop - 0.042f, dMaxZ + 0.001f, dMaxX - 0.04f, dTop - 0.042f, dMaxZ + 0.001f, dMaxX - 0.04f, dTop - 0.028f, dMaxZ + 0.001f, dMinX + 0.04f, dTop - 0.028f, dMaxZ + 0.001f, shadeArgb(edgeArgb, lightFactor * 0.85f), layer = 2, groupDepth = dDepth, localBias = 0.03f)

    // Subtle woodgrain planks
    if (roomCfg.deskFinish == DeskFinish.LIGHT_OAK || roomCfg.deskFinish == DeskFinish.WALNUT) {
        val grain = 0x10000000
        for (i in 0..3) {
            val gz = dMinZ + 0.14f + i * 0.18f
            addQuad(cam, dMinX + 0.05f, dTop + 0.001f, gz, dMaxX - 0.05f, dTop + 0.001f, gz, dMaxX - 0.05f, dTop + 0.001f, gz + 0.008f, dMinX + 0.05f, dTop + 0.001f, gz + 0.008f, grain, layer = 2, groupDepth = dDepth, localBias = -0.01f)
        }
    }

    // Under-desk ambient LED bias strip (powered by master powerStripOn!)
    if (roomCfg.powerStripOn) {
        val stripArgb = ledStripArgb(roomCfg.ledStripMode, animTimeSec)
        if (stripArgb != 0) {
            addQuad(cam, dMinX + 0.10f, dTop - 0.045f, dMinZ + 0.012f, dMaxX - 0.10f, dTop - 0.045f, dMinZ + 0.012f, dMaxX - 0.10f, dTop - 0.028f, dMinZ + 0.012f, dMinX + 0.10f, dTop - 0.028f, dMinZ + 0.012f, stripArgb, layer = 2, groupDepth = dDepth, localBias = -0.03f)
            addQuad(cam, dMinX + 0.10f, dTop - 0.044f, dMaxZ - 0.002f, dMaxX - 0.10f, dTop - 0.044f, dMaxZ - 0.002f, dMaxX - 0.10f, dTop - 0.032f, dMaxZ - 0.002f, dMinX + 0.10f, dTop - 0.032f, dMaxZ - 0.002f, withAlphaArgb(stripArgb, 0.85f), layer = 2, groupDepth = dDepth, localBias = -0.03f)
            addQuad(cam, dMinX + 0.04f, 0.72f, RoomBounds.MIN_Z + 0.018f, dMaxX - 0.04f, 0.72f, RoomBounds.MIN_Z + 0.018f, dMaxX - 0.04f, 1.06f, RoomBounds.MIN_Z + 0.018f, dMinX + 0.04f, 1.06f, RoomBounds.MIN_Z + 0.018f, withAlphaArgb(stripArgb, 0.15f), layer = 1, groupDepth = dDepth + 0.6f, localBias = 0f)
        }
    }

    // Rounded extended stitched felt desk mat honoring DeskMatTheme
    val matTop = roomCfg.deskMatTheme.topHex.toInt()
    val matBorder = roomCfg.deskMatTheme.borderHex.toInt()
    addRoundedBoxT(
        cam, scratchTr, -0.08f, -1.84f, dTop, dTop + 0.006f, 0.56f, 0.21f, 0.036f,
        matTop, lightFactor, bevelTop = 0.002f, cornerSegs = 2, layer = 2, groupDepth = dDepth, localBias = -0.05f,
        highlightStrokeArgb = withAlphaArgb(matBorder, 0.55f), highlightStrokeW = 0.9f,
    )
}

internal fun QuadBuffer.addUltrawideMonitor(
    cam: CameraBasis,
    tr: PropTransform,
    pcPowerOn: Boolean,
    isHeld: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
    animTimeSec: Float,
) {
    val gd = tr.cameraDepth(cam)
    val hiStroke = if (isHeld) 0xFF38BDF8.toInt() else if (isFocused) 0xFF94A3B8.toInt() else 0
    val hiW = if (isHeld) 2.0f else 1.2f
    val aluTop = litArgb(0xFF474E5B.toInt(), 0f, 1f, 0f, lightFactor)
    val aluMid = litArgb(0xFF2D323B.toInt(), 0f, 0f, 1f, lightFactor)
    val aluDark = litArgb(0xFF1D2128.toInt(), 1f, 0f, 0f, lightFactor)

    // Smooth curved V-wing aluminum base + circular pivot drum
    addBeamT(cam, tr, 0f, 0.01f, -0.11f, -0.22f, 0.008f, 0.04f, halfW = 0.024f, halfH = 0.008f, topArgb = aluTop, sideArgb = aluDark, groupDepth = gd, localBias = 0.18f)
    addBeamT(cam, tr, 0f, 0.01f, -0.11f, 0.22f, 0.008f, 0.04f, halfW = 0.024f, halfH = 0.008f, topArgb = aluTop, sideArgb = aluDark, groupDepth = gd, localBias = 0.18f)
    addCylinderYT(cam, tr, 0f, -0.11f, 0f, 0.024f, 0.062f, 0.052f, segments = 12, sideArgb = 0xFF2F343D.toInt(), capArgb = 0xFF4A5260.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.17f)

    // Sculpted aluminum cylindrical neck column + gimbal collar
    addCylinderYT(cam, tr, 0f, -0.11f, 0.020f, 0.39f, 0.036f, 0.028f, segments = 10, sideArgb = 0xFF343A45.toInt(), capArgb = 0xFF4A5260.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.15f)
    addCylinderYT(cam, tr, 0f, -0.05f, 0.36f, 0.45f, 0.068f, 0.060f, segments = 10, sideArgb = 0xFF252A33.toInt(), capArgb = 0xFF373E4A.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.12f)
    addRoundedBoxT(cam, tr, 0f, -0.02f, 0.34f, 0.49f, 0.11f, 0.045f, 0.03f, 0xFF252A33.toInt(), lightFactor, bevelTop = 0.01f, cornerSegs = 2, groupDepth = gd, localBias = 0.10f)

    // Rear RGB ambient halo when PC is ON
    if (pcPowerOn) {
        val halo = hsvArgb(animTimeSec * 45f + 190f, 0.85f, 1f, alpha = 0.76f)
        addQuadT(cam, tr, -0.34f, 0.26f, 0.015f, 0.34f, 0.26f, 0.015f, 0.34f, 0.60f, 0.015f, -0.34f, 0.60f, 0.015f, 0xFF14181F.toInt(), strokeArgb = halo, strokeWidth = 2.6f, groupDepth = gd, localBias = 0.09f, cullNz = -1f, doCull = true)
    }

    // Continuous sculpted unibody monitor shell (rounded rear housing + razor-thin bezel frame)
    addRoundedBoxT(cam, tr, 0f, 0.028f, 0.138f, 0.728f, 0.525f, 0.022f, 0.018f, 0xFF2B303A.toInt(), lightFactor, bevelTop = 0.012f, bevelBottom = 0.012f, cornerSegs = 2, groupDepth = gd, localBias = 0.06f)
    addBoxT(
        cam, tr, -0.56f, 0.122f, 0.036f, 0.56f, 0.744f, 0.060f,
        topArgb = litArgb(0xFF2A2F38.toInt(), 0f, 1f, 0f, lightFactor),
        frontArgb = 0xFF101317.toInt(),
        sideArgb = litArgb(0xFF1E222A.toInt(), -1f, 0f, 0f, lightFactor),
        backArgb = litArgb(0xFF1E232C.toInt(), 0f, 0f, -1f, lightFactor),
        strokeArgb = hiStroke, strokeWidth = hiW,
        groupDepth = gd, localBias = 0.02f,
    )

    // Smooth curved top webcam bar + power LED chin
    addRoundedBoxT(cam, tr, 0f, 0.048f, 0.743f, 0.758f, 0.058f, 0.010f, 0.008f, 0xFF2D323C.toInt(), lightFactor, bevelTop = 0.004f, cornerSegs = 2, groupDepth = gd, localBias = -0.02f)
    addQuadT(cam, tr, -0.56f, 0.122f, 0.061f, 0.56f, 0.122f, 0.061f, 0.56f, 0.144f, 0.061f, -0.56f, 0.144f, 0.061f, 0xFF181C22.toInt(), groupDepth = gd, localBias = -0.03f, cullNz = 1f, doCull = true)
    val standbyPulse = 0.35f + 0.65f * ((sin(animTimeSec * 2.6f) + 1f) * 0.5f)
    val led = if (pcPowerOn) 0xFF38BDF8.toInt() else withAlphaArgb(0xFFF59E0B.toInt(), standbyPulse)
    addQuadT(cam, tr, 0.50f, 0.129f, 0.062f, 0.526f, 0.129f, 0.062f, 0.526f, 0.136f, 0.062f, 0.50f, 0.136f, 0.062f, led, groupDepth = gd, localBias = -0.05f, cullNz = 1f, doCull = true)
}

internal fun QuadBuffer.addPcTowerModel(
    cam: CameraBasis,
    tr: PropTransform,
    pcPowerOn: Boolean,
    fanRgbMode: FanRgbMode,
    isHeld: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
    animTimeSec: Float,
) {
    val gd = tr.cameraDepth(cam)
    val tw = 0.145f
    val td = 0.285f
    val thFoot = 0.022f
    val thTop = 0.56f
    val fanAngle = if (pcPowerOn) animTimeSec * 14f else 0.35f
    val hiStroke = if (isHeld) 0xFF38BDF8.toInt() else if (isFocused) 0xFF94A3B8.toInt() else 0
    val hiW = if (isHeld) 1.9f else 1.1f

    // 4 machined cylindrical feet
    for (fx in listOf(-tw + 0.036f, tw - 0.036f)) {
        for (fz in listOf(-td + 0.040f, td - 0.040f)) {
            addCylinderYT(cam, tr, fx, fz, 0f, thFoot, 0.026f, 0.022f, segments = 10, sideArgb = 0xFF47505E.toInt(), capArgb = 0xFF14181E.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.30f)
        }
    }

    // Continuous chamfered rounded-corner ATX aquarium case body
    addRoundedBoxT(
        cam, tr, 0f, 0f, thFoot, thTop, tw, td, 0.026f,
        0xFF1E222A.toInt(), lightFactor, bevelTop = 0.014f, bevelBottom = 0.008f, cornerSegs = 2,
        groupDepth = gd, localBias = 0.20f,
        highlightStrokeArgb = hiStroke, highlightStrokeW = hiW,
    )

    // Top mesh + glowing halo power button + USB-C I/O
    addQuadT(cam, tr, -tw + 0.045f, thTop + 0.002f, -td + 0.055f, tw - 0.045f, thTop + 0.002f, -td + 0.055f, tw - 0.045f, thTop + 0.002f, td - 0.145f, -tw + 0.045f, thTop + 0.002f, td - 0.145f, 0xFF0E1115.toInt(), groupDepth = gd, localBias = 0.04f, cullNy = 1f, doCull = true)
    val pwrColor = if (pcPowerOn) fanRgbArgb(fanRgbMode, animTimeSec, 180f) else 0xFF4B5563.toInt()
    addQuadT(cam, tr, -tw + 0.045f, thTop + 0.003f, td - 0.10f, -tw + 0.079f, thTop + 0.003f, td - 0.10f, -tw + 0.079f, thTop + 0.003f, td - 0.066f, -tw + 0.045f, thTop + 0.003f, td - 0.066f, 0xFF1F242D.toInt(), strokeArgb = pwrColor, strokeWidth = 1.6f, groupDepth = gd, localBias = 0.02f, cullNy = 1f, doCull = true)
    addQuadT(cam, tr, -tw + 0.098f, thTop + 0.003f, td - 0.090f, -tw + 0.155f, thTop + 0.003f, td - 0.090f, -tw + 0.155f, thTop + 0.003f, td - 0.074f, -tw + 0.098f, thTop + 0.003f, td - 0.074f, 0xFF525A66.toInt(), groupDepth = gd, localBias = 0.02f, cullNy = 1f, doCull = true)

    // Front intake glass + 3 spinning RGB halo fans honoring FanRgbMode
    addQuadT(cam, tr, -tw + 0.024f, thFoot + 0.026f, td + 0.002f, tw - 0.024f, thFoot + 0.026f, td + 0.002f, tw - 0.024f, thTop - 0.026f, td + 0.002f, -tw + 0.024f, thTop - 0.026f, td + 0.002f, 0xFF090C10.toInt(), groupDepth = gd, localBias = 0.05f, cullNz = 1f, doCull = true)
    listOf(thFoot + 0.11f, thFoot + 0.27f, thFoot + 0.43f).forEachIndexed { idx, fy ->
        val ring = if (pcPowerOn) fanRgbArgb(fanRgbMode, animTimeSec, idx * 55f) else 0xFF2B3038.toInt()
        val blade = if (pcPowerOn) withAlphaArgb(fanRgbArgb(fanRgbMode, animTimeSec, idx * 55f + 25f), 0.85f) else 0xFF1E2228.toInt()
        val hub = if (pcPowerOn) 0xFFFFFFFF.toInt() else 0xFF374151.toInt()
        addSpinningFanZ(cam, tr, 0f, fy, td + 0.005f, 0.068f, fanAngle + idx * 0.7f, blade, ring, hub, gd, localBias = -0.02f)
    }
    val frontStrip = if (pcPowerOn) fanRgbArgb(fanRgbMode, animTimeSec, 35f) else 0xFF262A30.toInt()
    addQuadT(cam, tr, -tw + 0.010f, thFoot + 0.03f, td + 0.004f, -tw + 0.018f, thFoot + 0.03f, td + 0.004f, -tw + 0.018f, thTop - 0.03f, td + 0.004f, -tw + 0.010f, thTop - 0.03f, td + 0.004f, frontStrip, groupDepth = gd, localBias = -0.04f, cullNz = 1f, doCull = true)

    // Left tempered glass chamber (-X)
    val gx = -tw - 0.002f
    addQuadT(cam, tr, gx, thFoot + 0.022f, -td + 0.026f, gx, thFoot + 0.022f, td - 0.026f, gx, thTop - 0.024f, td - 0.026f, gx, thTop - 0.024f, -td + 0.026f, 0xFF0A0D12.toInt(), strokeArgb = 0xFF475569.toInt(), strokeWidth = 0.9f, groupDepth = gd, localBias = 0.06f, cullNx = -1f, doCull = true)
    if (pcPowerOn) {
        addQuadT(cam, tr, gx - 0.001f, thFoot + 0.14f, -td + 0.032f, gx - 0.001f, thFoot + 0.14f, td - 0.032f, gx - 0.001f, thTop - 0.03f, td - 0.032f, gx - 0.001f, thTop - 0.03f, -td + 0.032f, withAlphaArgb(fanRgbArgb(fanRgbMode, animTimeSec, 210f), 0.11f), groupDepth = gd, localBias = 0.04f, cullNx = -1f, doCull = true)
    }
    addQuadT(cam, tr, gx - 0.002f, thFoot + 0.15f, -td + 0.045f, gx - 0.002f, thFoot + 0.15f, td - 0.135f, gx - 0.002f, thTop - 0.06f, td - 0.135f, gx - 0.002f, thTop - 0.06f, -td + 0.045f, 0xFF151921.toInt(), groupDepth = gd, localBias = 0.02f, cullNx = -1f, doCull = true)
    addQuadT(cam, tr, gx - 0.003f, thFoot + 0.34f, -td + 0.055f, gx - 0.003f, thFoot + 0.34f, -td + 0.115f, gx - 0.003f, thTop - 0.08f, -td + 0.115f, gx - 0.003f, thTop - 0.08f, -td + 0.055f, 0xFF2F3643.toInt(), groupDepth = gd, localBias = 0.01f, cullNx = -1f, doCull = true)
    addQuadT(cam, tr, gx - 0.002f, thFoot + 0.026f, -td + 0.03f, gx - 0.002f, thFoot + 0.026f, td - 0.03f, gx - 0.002f, thFoot + 0.145f, td - 0.03f, gx - 0.002f, thFoot + 0.145f, -td + 0.03f, 0xFF191D25.toInt(), groupDepth = gd, localBias = 0.01f, cullNx = -1f, doCull = true)
    val ledBot = if (pcPowerOn) fanRgbArgb(fanRgbMode, animTimeSec, 90f) else 0xFF262B34.toInt()
    val ledTop = if (pcPowerOn) fanRgbArgb(fanRgbMode, animTimeSec, 260f) else 0xFF262B34.toInt()
    addQuadT(cam, tr, gx - 0.004f, thFoot + 0.145f, -td + 0.04f, gx - 0.004f, thFoot + 0.145f, td - 0.04f, gx - 0.004f, thFoot + 0.157f, td - 0.04f, gx - 0.004f, thFoot + 0.157f, -td + 0.04f, ledBot, groupDepth = gd, localBias = -0.02f, cullNx = -1f, doCull = true)
    addQuadT(cam, tr, gx - 0.004f, thTop - 0.046f, -td + 0.04f, gx - 0.004f, thTop - 0.046f, td - 0.04f, gx - 0.004f, thTop - 0.032f, td - 0.04f, gx - 0.004f, thTop - 0.032f, -td + 0.04f, ledTop, groupDepth = gd, localBias = -0.02f, cullNx = -1f, doCull = true)
    addQuadT(cam, tr, gx - 0.003f, thFoot + 0.21f, -td + 0.045f, gx - 0.003f, thFoot + 0.21f, td - 0.105f, gx - 0.003f, thFoot + 0.278f, td - 0.105f, gx - 0.003f, thFoot + 0.278f, -td + 0.045f, 0xFF2E3440.toInt(), groupDepth = gd, localBias = -0.01f, cullNx = -1f, doCull = true)
    val gpuRgb = if (pcPowerOn) fanRgbArgb(fanRgbMode, animTimeSec, 150f) else 0xFF3A414E.toInt()
    addQuadT(cam, tr, gx - 0.005f, thFoot + 0.240f, -td + 0.08f, gx - 0.005f, thFoot + 0.240f, td - 0.135f, gx - 0.005f, thFoot + 0.252f, td - 0.135f, gx - 0.005f, thFoot + 0.252f, -td + 0.08f, gpuRgb, groupDepth = gd, localBias = -0.03f, cullNx = -1f, doCull = true)
    val rearRing = if (pcPowerOn) fanRgbArgb(fanRgbMode, animTimeSec, 300f) else 0xFF2A2F3A.toInt()
    val rearBlade = if (pcPowerOn) withAlphaArgb(fanRgbArgb(fanRgbMode, animTimeSec, 320f), 0.9f) else 0xFF1D2129.toInt()
    addSpinningFanX(cam, tr, gx - 0.004f, thFoot + 0.40f, -td + 0.085f, 0.056f, -fanAngle, rearBlade, rearRing, if (pcPowerOn) 0xFFFFFFFF.toInt() else 0xFF374151.toInt(), gd, localBias = -0.03f)
    val aioCol = if (pcPowerOn) fanRgbArgb(fanRgbMode, animTimeSec, 0f) else 0xFF323844.toInt()
    addQuadT(cam, tr, gx - 0.003f, thFoot + 0.34f, -0.05f, gx - 0.003f, thFoot + 0.34f, 0.05f, gx - 0.003f, thFoot + 0.44f, 0.05f, gx - 0.003f, thFoot + 0.44f, -0.05f, 0xFF171B22.toInt(), groupDepth = gd, localBias = -0.02f, cullNx = -1f, doCull = true)
    addQuadT(cam, tr, gx - 0.005f, thFoot + 0.358f, -0.032f, gx - 0.005f, thFoot + 0.358f, 0.032f, gx - 0.005f, thFoot + 0.422f, 0.032f, gx - 0.005f, thFoot + 0.422f, -0.032f, 0xFF0A0D12.toInt(), strokeArgb = aioCol, strokeWidth = 2.0f, groupDepth = gd, localBias = -0.04f, cullNx = -1f, doCull = true)
    for (ri in 0..3) {
        val rz = 0.068f + ri * 0.017f
        val ramCol = if (pcPowerOn) fanRgbArgb(fanRgbMode, animTimeSec, 40f + ri * 38f) else 0xFF333944.toInt()
        addQuadT(cam, tr, gx - 0.005f, thFoot + 0.335f, rz, gx - 0.005f, thFoot + 0.335f, rz + 0.010f, gx - 0.005f, thFoot + 0.450f, rz + 0.010f, gx - 0.005f, thFoot + 0.450f, rz, ramCol, groupDepth = gd, localBias = -0.04f, cullNx = -1f, doCull = true)
    }
    addQuadT(cam, tr, gx - 0.006f, thFoot + 0.04f, -td + 0.08f, gx - 0.006f, thFoot + 0.04f, -td + 0.18f, gx - 0.006f, thTop - 0.04f, td - 0.12f, gx - 0.006f, thTop - 0.04f, td - 0.22f, 0x16FFFFFF, groupDepth = gd, localBias = -0.07f, cullNx = -1f, doCull = true)
}

internal fun QuadBuffer.addErgonomicChair(
    cam: CameraBasis,
    tr: PropTransform,
    isHeld: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
) {
    val gd = tr.cameraDepth(cam)
    val cDark = litArgb(0xFF1A1E25.toInt(), 0f, 0f, 1f, lightFactor)
    val cMid = litArgb(0xFF2B303A.toInt(), 1f, 0f, 0f, lightFactor)
    val chrome = litArgb(0xFFA3ABB8.toInt(), 0f, 1f, 0f, lightFactor)
    val hiStroke = if (isHeld) 0xFF38BDF8.toInt() else if (isFocused) 0xFF94A3B8.toInt() else 0
    val hiW = if (isHeld) 1.8f else 1.0f

    // 5-star sculpted aluminum base + 5 smooth cylindrical dual caster wheels
    for (i in 0 until 5) {
        val ang = (i.toFloat() / 5f) * 2f * PI.toFloat() - PI.toFloat() * 0.5f
        val endX = cos(ang) * 0.29f
        val endZ = sin(ang) * 0.29f
        addBeamT(cam, tr, 0f, 0.095f, 0f, endX, 0.062f, endZ, halfW = 0.020f, halfH = 0.013f, topArgb = chrome, sideArgb = cMid, groupDepth = gd, localBias = 0.25f)
        addCylinderYT(cam, tr, endX, endZ, 0f, 0.056f, 0.026f, 0.024f, segments = 10, sideArgb = 0xFF1A1E24.toInt(), capArgb = 0xFF2A303A.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.26f)
    }

    // Center hub + hydraulic gas lift cylinder
    addCylinderYT(cam, tr, 0f, 0f, 0.07f, 0.145f, 0.050f, 0.042f, segments = 12, sideArgb = 0xFF2C313B.toInt(), capArgb = 0xFF9CA3AF.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.22f)
    addCylinderYT(cam, tr, 0f, 0f, 0.145f, 0.41f, 0.024f, 0.022f, segments = 12, sideArgb = 0xFFA3ABB8.toInt(), capArgb = 0xFF9CA3AF.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.20f)
    addRoundedBoxT(cam, tr, 0f, 0.01f, 0.40f, 0.45f, 0.12f, 0.11f, 0.03f, 0xFF262B34.toInt(), lightFactor, cornerSegs = 2, groupDepth = gd, localBias = 0.17f)

    // Continuous sculpted rounded seat cushion with molded side contours
    addRoundedBoxT(cam, tr, 0f, -0.01f, 0.445f, 0.512f, 0.255f, 0.24f, 0.075f, 0xFF333945.toInt(), lightFactor, bevelTop = 0.022f, bevelBottom = 0.016f, cornerSegs = 3, groupDepth = gd, localBias = 0.12f, highlightStrokeArgb = hiStroke, highlightStrokeW = hiW)

    // Smooth tubular 4D armrests + plush rounded elbow pads
    for (ax in listOf(-0.285f, 0.285f)) {
        addCylinderYT(cam, tr, ax, 0f, 0.46f, 0.675f, 0.018f, 0.016f, segments = 10, sideArgb = 0xFFA3ABB8.toInt(), capArgb = 0xFF2C313B.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.08f)
        addRoundedBoxT(cam, tr, ax, -0.02f, 0.672f, 0.706f, 0.042f, 0.125f, 0.024f, 0xFF303642.toInt(), lightFactor, bevelTop = 0.010f, cornerSegs = 2, groupDepth = gd, localBias = 0.06f)
    }

    // Rear Y-frame spine
    addBeamT(cam, tr, 0f, 0.43f, 0.14f, 0f, 0.66f, 0.23f, halfW = 0.036f, halfH = 0.015f, topArgb = chrome, sideArgb = cDark, groupDepth = gd, localBias = 0.10f)
    addBeamT(cam, tr, 0f, 0.66f, 0.23f, -0.14f, 0.88f, 0.25f, halfW = 0.022f, halfH = 0.013f, topArgb = chrome, sideArgb = cDark, groupDepth = gd, localBias = 0.09f)
    addBeamT(cam, tr, 0f, 0.66f, 0.23f, 0.14f, 0.88f, 0.25f, halfW = 0.022f, halfH = 0.013f, topArgb = chrome, sideArgb = cDark, groupDepth = gd, localBias = 0.09f)

    // Seamless rounded mesh backrest + contoured lumbar cushion + curved headrest
    addRoundedBoxT(cam, tr, 0f, 0.21f, 0.53f, 0.99f, 0.23f, 0.032f, 0.028f, 0xFF383F4C.toInt(), lightFactor, bevelTop = 0.016f, bevelBottom = 0.014f, cornerSegs = 2, groupDepth = gd, localBias = 0.04f, highlightStrokeArgb = hiStroke, highlightStrokeW = hiW)
    addRoundedBoxT(cam, tr, 0f, 0.18f, 0.62f, 0.72f, 0.17f, 0.024f, 0.020f, 0xFF2B313B.toInt(), lightFactor, bevelTop = 0.012f, bevelBottom = 0.012f, cornerSegs = 2, groupDepth = gd, localBias = 0.01f)
    addCylinderYT(cam, tr, 0f, 0.225f, 0.985f, 1.055f, 0.022f, 0.020f, segments = 8, sideArgb = 0xFFA3ABB8.toInt(), capArgb = 0xFF9CA3AF.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.02f)
    addRoundedBoxT(cam, tr, 0f, 0.205f, 1.045f, 1.158f, 0.132f, 0.034f, 0.028f, 0xFF353C49.toInt(), lightFactor, bevelTop = 0.014f, bevelBottom = 0.012f, cornerSegs = 2, groupDepth = gd, localBias = 0f, highlightStrokeArgb = hiStroke, highlightStrokeW = hiW)
}

internal fun QuadBuffer.addMechanicalKeyboard(
    cam: CameraBasis,
    tr: PropTransform,
    pcPowerOn: Boolean,
    isHeld: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
    animTimeSec: Float,
) {
    val gd = tr.cameraDepth(cam)
    val hiStroke = if (isHeld) 0xFF38BDF8.toInt() else if (isFocused) 0xFF94A3B8.toInt() else 0
    val hiW = if (isHeld) 1.8f else 1.0f

    // Continuous rounded anodized aluminum chassis
    addRoundedBoxT(cam, tr, 0f, 0f, 0f, 0.027f, 0.25f, 0.106f, 0.018f, 0xFF282D37.toInt(), lightFactor, bevelTop = 0.004f, cornerSegs = 2, groupDepth = gd, localBias = 0.08f, highlightStrokeArgb = hiStroke, highlightStrokeW = hiW)
    if (pcPowerOn) {
        addQuadT(cam, tr, -0.232f, 0.0275f, -0.092f, 0.232f, 0.0275f, -0.092f, 0.232f, 0.0275f, 0.092f, -0.232f, 0.0275f, 0.092f, hsvArgb(animTimeSec * 92f + 60f, 0.9f, 1f, alpha = 0.50f), groupDepth = gd, localBias = 0.04f, cullNy = 1f, doCull = true)
    }
    val rowZs = floatArrayOf(-0.085f, -0.048f, -0.011f, 0.026f, 0.063f)
    for (rIdx in rowZs.indices) {
        val rz = rowZs[rIdx]
        val ky = 0.0295f + (4 - rIdx) * 0.0017f
        if (rIdx == 4) {
            addQuadT(cam, tr, -0.232f, ky, rz, -0.14f, ky, rz, -0.14f, ky, rz + 0.024f, -0.232f, ky, rz + 0.024f, 0xFF475569.toInt(), groupDepth = gd, localBias = 0f, cullNy = 1f, doCull = true)
            addQuadT(cam, tr, -0.125f, ky, rz, 0.105f, ky, rz, 0.105f, ky, rz + 0.024f, -0.125f, ky, rz + 0.024f, 0xFFE5E7EB.toInt(), groupDepth = gd, localBias = 0f, cullNy = 1f, doCull = true)
            addQuadT(cam, tr, 0.12f, ky, rz, 0.232f, ky, rz, 0.232f, ky, rz + 0.024f, 0.12f, ky, rz + 0.024f, 0xFF475569.toInt(), groupDepth = gd, localBias = 0f, cullNy = 1f, doCull = true)
        } else {
            val cols = 13
            val kw = 0.464f / cols
            for (c in 0 until cols) {
                val x0 = -0.232f + c * kw + 0.002f
                val x1 = x0 + kw - 0.004f
                val capCol = when {
                    rIdx == 0 && c == 0 -> 0xFF0EA5E9.toInt()
                    rIdx == 2 && c == cols - 1 -> 0xFF38BDF8.toInt()
                    c == 0 || c == cols - 1 -> 0xFF4B5563.toInt()
                    else -> 0xFFE2E8F0.toInt()
                }
                addQuadT(cam, tr, x0, ky, rz, x1, ky, rz, x1, ky, rz + 0.023f, x0, ky, rz + 0.023f, capCol, groupDepth = gd, localBias = 0f, cullNy = 1f, doCull = true)
            }
        }
    }
    addCylinderYT(cam, tr, 0.214f, -0.078f, 0.026f, 0.042f, 0.013f, 0.013f, segments = 10, sideArgb = 0xFF94A3B8.toInt(), capArgb = 0xFF38BDF8.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = -0.02f)
}

internal fun QuadBuffer.addWirelessMouse(
    cam: CameraBasis,
    tr: PropTransform,
    pcPowerOn: Boolean,
    isHeld: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
    animTimeSec: Float,
) {
    val gd = tr.cameraDepth(cam)
    val hiStroke = if (isHeld) 0xFF38BDF8.toInt() else if (isFocused) 0xFF94A3B8.toInt() else 0
    val hiW = if (isHeld) 1.7f else 1.0f

    // Continuous sculpted organic ergonomic dome shell (NO stacked rectangular blocks!)
    addSmoothDomeT(
        cam, tr, cx = 0f, cy = 0.004f, cz = 0.004f,
        rx = 0.036f, ry = 0.038f, rz = 0.066f,
        baseArgb = 0xFF2B313C.toInt(), lightFactor = lightFactor,
        rings = 4, segments = 12,
        groupDepth = gd, localBias = 0.03f,
        highlightStrokeArgb = hiStroke, highlightStrokeW = hiW,
    )
    val wheel = if (pcPowerOn) hsvArgb(animTimeSec * 92f + 180f, 0.9f, 1f) else 0xFF6B7280.toInt()
    addQuadT(cam, tr, -0.0045f, 0.033f, -0.046f, 0.0045f, 0.033f, -0.046f, 0.0045f, 0.035f, -0.024f, -0.0045f, 0.035f, -0.024f, wheel, groupDepth = gd, localBias = -0.02f, cullNy = 1f, doCull = true)
}

internal fun QuadBuffer.addSmartphoneModel(
    cam: CameraBasis,
    tr: PropTransform,
    isHeld: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
    animTimeSec: Float,
) {
    val gd = tr.cameraDepth(cam)
    val hiStroke = if (isHeld) 0xFF38BDF8.toInt() else if (isFocused) 0xFF22D3EE.toInt() else 0
    val hiW = if (isHeld) 2.0f else 1.2f

    // Sleek rounded titanium flagship chassis
    addRoundedBoxT(cam, tr, 0f, 0f, 0f, 0.011f, 0.040f, 0.082f, 0.014f, 0xFF333944.toInt(), lightFactor, bevelTop = 0.002f, cornerSegs = 2, groupDepth = gd, localBias = 0.06f, highlightStrokeArgb = hiStroke, highlightStrokeW = hiW)
    // Edge-to-edge OLED glass display with subtle live Material You gradient glow
    val glowHue = (animTimeSec * 12f) % 360f
    addQuadT(cam, tr, -0.035f, 0.0118f, -0.075f, 0.035f, 0.0118f, -0.075f, 0.035f, 0.0118f, 0.075f, -0.035f, 0.0118f, 0.075f, 0xFF0E172A.toInt(), groupDepth = gd, localBias = 0.02f, cullNy = 1f, doCull = true)
    addQuadT(cam, tr, -0.031f, 0.0122f, -0.065f, 0.031f, 0.0122f, -0.065f, 0.031f, 0.0122f, 0.035f, -0.031f, 0.0122f, 0.035f, hsvArgb(glowHue + 205f, 0.55f, 0.42f), groupDepth = gd, localBias = 0.01f, cullNy = 1f, doCull = true)
    // Tiny punch-hole selfie camera
    addQuadT(cam, tr, -0.004f, 0.0126f, -0.070f, 0.004f, 0.0126f, -0.070f, 0.004f, 0.0126f, -0.064f, -0.004f, 0.0126f, -0.064f, 0xFF020617.toInt(), groupDepth = gd, localBias = -0.01f, cullNy = 1f, doCull = true)
    // Clock glyph + dock bar on lockscreen preview
    addQuadT(cam, tr, -0.018f, 0.0126f, -0.045f, 0.018f, 0.0126f, -0.045f, 0.018f, 0.0126f, -0.028f, -0.018f, 0.0126f, -0.028f, 0xCCE2E8F0.toInt(), groupDepth = gd, localBias = -0.01f, cullNy = 1f, doCull = true)
    addQuadT(cam, tr, -0.016f, 0.0126f, 0.062f, 0.016f, 0.0126f, 0.062f, 0.016f, 0.0126f, 0.067f, -0.016f, 0.0126f, 0.067f, 0xAAFFFFFF.toInt(), groupDepth = gd, localBias = -0.01f, cullNy = 1f, doCull = true)
}

internal fun QuadBuffer.addPowerStripModel(
    cam: CameraBasis,
    tr: PropTransform,
    powerOn: Boolean,
    isHeld: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
) {
    val gd = tr.cameraDepth(cam)
    val hiStroke = if (isHeld) 0xFF38BDF8.toInt() else if (isFocused) 0xFFFBBF24.toInt() else 0
    val hiW = if (isHeld) 1.9f else 1.1f

    // Continuous rounded matte off-white surge protector housing
    addRoundedBoxT(cam, tr, 0f, 0f, 0f, 0.040f, 0.165f, 0.054f, 0.020f, 0xFFE8ECF2.toInt(), lightFactor, bevelTop = 0.006f, cornerSegs = 2, groupDepth = gd, localBias = 0.08f, highlightStrokeArgb = hiStroke, highlightStrokeW = hiW)
    // Glowing illuminated master rocker switch
    val swCol = if (powerOn) 0xFFF97316.toInt() else 0xFF475569.toInt()
    addRoundedBoxT(cam, tr, -0.125f, 0f, 0.038f, 0.049f, 0.020f, 0.024f, 0.006f, swCol, if (powerOn) 1.05f else lightFactor, cornerSegs = 1, groupDepth = gd, localBias = 0.02f)
    // 4 recessed universal AC sockets
    for (i in 0..3) {
        val sx = -0.068f + i * 0.052f
        addQuadT(cam, tr, sx - 0.019f, 0.041f, -0.022f, sx + 0.019f, 0.041f, -0.022f, sx + 0.019f, 0.041f, 0.022f, sx - 0.019f, 0.041f, 0.022f, 0xFF1F242D.toInt(), groupDepth = gd, localBias = 0.01f, cullNy = 1f, doCull = true)
        addQuadT(cam, tr, sx - 0.009f, 0.0418f, -0.008f, sx - 0.004f, 0.0418f, -0.008f, sx - 0.004f, 0.0418f, 0.008f, sx - 0.009f, 0.0418f, 0.008f, 0xFF0A0D12.toInt(), groupDepth = gd, localBias = -0.01f, cullNy = 1f, doCull = true)
        addQuadT(cam, tr, sx + 0.004f, 0.0418f, -0.008f, sx + 0.009f, 0.0418f, -0.008f, sx + 0.009f, 0.0418f, 0.008f, sx + 0.004f, 0.0418f, 0.008f, 0xFF0A0D12.toInt(), groupDepth = gd, localBias = -0.01f, cullNy = 1f, doCull = true)
    }
    // Power status indicator dot
    addQuadT(cam, tr, 0.132f, 0.0418f, -0.010f, 0.144f, 0.0418f, -0.010f, 0.144f, 0.0418f, 0.010f, 0.132f, 0.0418f, 0.010f, if (powerOn) 0xFF10B981.toInt() else 0xFFEF4444.toInt(), groupDepth = gd, localBias = -0.01f, cullNy = 1f, doCull = true)
}

internal fun QuadBuffer.addWifiRouter(
    cam: CameraBasis,
    tr: PropTransform,
    wifiOn: Boolean,
    signalBars: Int,
    isHeld: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
) {
    val gd = tr.cameraDepth(cam)
    val hiStroke = if (isHeld) 0xFF38BDF8.toInt() else if (isFocused) 0xFF475569.toInt() else 0
    val hiW = if (isHeld) 1.8f else 1.0f

    // Continuous sleek rounded white Wi-Fi 6E chassis
    addRoundedBoxT(cam, tr, 0f, 0f, 0f, 0.056f, 0.120f, 0.082f, 0.026f, 0xFFF2F4F7.toInt(), lightFactor, bevelTop = 0.012f, cornerSegs = 2, groupDepth = gd, localBias = 0.08f, highlightStrokeArgb = hiStroke, highlightStrokeW = hiW)
    addRoundedBoxT(cam, tr, 0f, -0.010f, 0.054f, 0.062f, 0.090f, 0.036f, 0.016f, 0xFF282D36.toInt(), lightFactor, cornerSegs = 2, groupDepth = gd, localBias = 0.02f)

    // 4 tapered cylindrical dual-band antennas
    for (ax in listOf(-0.088f, -0.032f, 0.032f, 0.088f)) {
        addCylinderYT(cam, tr, ax, -0.055f, 0.052f, 0.185f, 0.0085f, 0.0055f, segments = 8, sideArgb = 0xFF2D333D.toInt(), capArgb = if (wifiOn) 0xFF10B981.toInt() else 0xFF4B5563.toInt(), lightFactor = lightFactor, groupDepth = gd, localBias = 0.05f)
    }

    // Front OLED status bar showing Power + 4 live signal bars
    addQuadT(cam, tr, -0.090f, 0.015f, 0.083f, 0.090f, 0.015f, 0.083f, 0.090f, 0.038f, 0.083f, -0.090f, 0.038f, 0.083f, 0xFF12151B.toInt(), groupDepth = gd, localBias = -0.02f, cullNz = 1f, doCull = true)
    val pwrLed = if (wifiOn) 0xFF10B981.toInt() else 0xFFEF4444.toInt()
    addQuadT(cam, tr, -0.074f, 0.022f, 0.085f, -0.050f, 0.022f, 0.085f, -0.050f, 0.032f, 0.085f, -0.074f, 0.032f, 0.085f, pwrLed, groupDepth = gd, localBias = -0.04f, cullNz = 1f, doCull = true)
    for (b in 0..3) {
        val lit = wifiOn && b < signalBars
        val x0 = -0.02f + b * 0.022f
        val barH = 0.006f + b * 0.003f
        addQuadT(cam, tr, x0, 0.021f, 0.085f, x0 + 0.014f, 0.021f, 0.085f, x0 + 0.014f, 0.021f + barH, 0.085f, x0, 0.021f + barH, 0.085f, if (lit) 0xFF38BDF8.toInt() else 0xFF334155.toInt(), groupDepth = gd, localBias = -0.04f, cullNz = 1f, doCull = true)
    }
}

internal fun QuadBuffer.addAcRemote(
    cam: CameraBasis,
    tr: PropTransform,
    acState: AcState,
    isHeld: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
) {
    val gd = tr.cameraDepth(cam)
    val hiStroke = if (isHeld) 0xFF38BDF8.toInt() else if (isFocused) 0xFF94A3B8.toInt() else 0
    val hiW = if (isHeld) 1.6f else 0.9f
    addRoundedBoxT(cam, tr, 0f, 0f, 0f, 0.020f, 0.031f, 0.078f, 0.014f, 0xFFF8FAFC.toInt(), lightFactor, bevelTop = 0.003f, cornerSegs = 2, groupDepth = gd, localBias = 0.05f, highlightStrokeArgb = hiStroke, highlightStrokeW = hiW)
    addQuadT(cam, tr, -0.020f, 0.021f, -0.056f, 0.020f, 0.021f, -0.056f, 0.020f, 0.021f, -0.010f, -0.020f, 0.021f, -0.010f, if (acState.powerOn) 0xFF38BDF8.toInt() else 0xFF475569.toInt(), groupDepth = gd, localBias = -0.02f, cullNy = 1f, doCull = true)
    addQuadT(cam, tr, -0.010f, 0.021f, 0.008f, 0.010f, 0.021f, 0.008f, 0.010f, 0.021f, 0.026f, -0.010f, 0.021f, 0.026f, if (acState.powerOn) 0xFF10B981.toInt() else 0xFFEF4444.toInt(), groupDepth = gd, localBias = -0.02f, cullNy = 1f, doCull = true)
    addQuadT(cam, tr, -0.018f, 0.021f, 0.036f, 0.018f, 0.021f, 0.036f, 0.018f, 0.021f, 0.056f, -0.018f, 0.021f, 0.056f, 0xFF94A3B8.toInt(), groupDepth = gd, localBias = -0.02f, cullNy = 1f, doCull = true)
}

internal fun QuadBuffer.addAirConditioner(
    cam: CameraBasis,
    tr: PropTransform,
    acState: AcState,
    isFocused: Boolean,
    lightFactor: Float,
    animTimeSec: Float,
) {
    val gd = tr.cameraDepth(cam)
    val hiStroke = if (isFocused) 0xFF38BDF8.toInt() else 0
    val bodyCol = litArgb(0xFFF4F6F9.toInt(), 0f, 0f, 1f, lightFactor)

    // Smooth curved rounded wall-mounted inverter AC unit
    addRoundedBoxT(cam, tr, 0f, -0.02f, 0f, 0.29f, 0.52f, 0.12f, 0.042f, 0xFFF4F6F9.toInt(), lightFactor, bevelTop = 0.026f, bevelBottom = 0.020f, cornerSegs = 2, layer = 1, groupDepth = gd, localBias = 0.06f, highlightStrokeArgb = hiStroke, highlightStrokeW = 1.6f)
    addQuadT(cam, tr, -0.48f, 0.025f, 0.102f, 0.48f, 0.025f, 0.102f, 0.48f, 0.072f, 0.102f, -0.48f, 0.072f, 0.102f, 0xFF1F242D.toInt(), layer = 1, groupDepth = gd, localBias = 0.02f, cullNz = 1f, doCull = true)
    val louverDrop = if (acState.powerOn) {
        if (acState.swingOn) 0.028f + 0.022f * sin(animTimeSec * 1.4f) else 0.036f
    } else 0f
    addQuadT(cam, tr, -0.47f, 0.022f - louverDrop * 0.4f, 0.110f + louverDrop * 0.4f, 0.47f, 0.022f - louverDrop * 0.4f, 0.110f + louverDrop * 0.4f, 0.47f, 0.056f, 0.110f, -0.47f, 0.056f, 0.110f, bodyCol, layer = 1, groupDepth = gd, localBias = 0f, cullNz = 1f, doCull = true)
    addQuadT(cam, tr, 0.28f, 0.135f, 0.103f, 0.44f, 0.135f, 0.103f, 0.44f, 0.205f, 0.103f, 0.28f, 0.205f, 0.103f, 0xFF14181F.toInt(), layer = 1, groupDepth = gd, localBias = -0.02f, cullNz = 1f, doCull = true)
    addQuadT(cam, tr, 0.30f, 0.156f, 0.105f, 0.34f, 0.156f, 0.105f, 0.34f, 0.184f, 0.105f, 0.30f, 0.184f, 0.105f, if (acState.powerOn) 0xFF38BDF8.toInt() else 0xFF334155.toInt(), layer = 1, groupDepth = gd, localBias = -0.04f, cullNz = 1f, doCull = true)
    addQuadT(cam, tr, 0.355f, 0.156f, 0.105f, 0.42f, 0.156f, 0.105f, 0.42f, 0.184f, 0.105f, 0.355f, 0.184f, 0.105f, if (acState.powerOn) 0xFF10B981.toInt() else 0xFF282E38.toInt(), layer = 1, groupDepth = gd, localBias = -0.04f, cullNz = 1f, doCull = true)

    if (acState.powerOn) {
        val speedMul = 0.7f + acState.fanSpeed * 0.45f
        for (i in 0..3) {
            val phase = ((animTimeSec * speedMul + i * 0.35f) % 1f)
            val rx = -0.34f + i * 0.22f
            val yTop = 0.01f - phase * 0.65f
            val zOut = 0.14f + phase * 0.55f
            val alpha = (1f - phase) * 0.26f
            addQuadT(cam, tr, rx - 0.06f, yTop - 0.10f, zOut + 0.08f, rx + 0.06f, yTop - 0.10f, zOut + 0.08f, rx + 0.05f, yTop, zOut, rx - 0.05f, yTop, zOut, withAlphaArgb(0xFF7DD3FC.toInt(), alpha), layer = 1, groupDepth = gd, localBias = -0.06f)
        }
    }
}

internal fun QuadBuffer.addLightSwitch(
    cam: CameraBasis,
    tr: PropTransform,
    lightsOn: Boolean,
    isFocused: Boolean,
    lightFactor: Float,
) {
    val gd = tr.cameraDepth(cam)
    val hiStroke = if (isFocused) 0xFF38BDF8.toInt() else 0
    addRoundedBoxT(cam, tr, 0f, -0.002f, 0f, 0.11f, 0.055f, 0.014f, 0.012f, 0xFFF3F4F6.toInt(), lightFactor, bevelTop = 0.002f, cornerSegs = 2, layer = 1, groupDepth = gd, localBias = 0.04f, highlightStrokeArgb = hiStroke, highlightStrokeW = 1.6f)
    addRoundedBoxT(cam, tr, 0f, 0.015f, 0.025f, 0.085f, 0.026f, if (lightsOn) 0.010f else 0.006f, 0.005f, 0xFFFFFFFF.toInt(), lightFactor, cornerSegs = 1, layer = 1, groupDepth = gd, localBias = 0f)
    addQuadT(cam, tr, -0.012f, 0.032f, 0.026f, 0.012f, 0.032f, 0.026f, 0.012f, 0.038f, 0.026f, -0.012f, 0.038f, 0.026f, if (lightsOn) 0xFFFBBF24.toInt() else 0xFF38BDF8.toInt(), layer = 1, groupDepth = gd, localBias = -0.02f, cullNz = 1f, doCull = true)
}
