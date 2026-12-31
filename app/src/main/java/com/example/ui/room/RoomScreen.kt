package com.example.ui.room

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsBasketball
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AcState
import com.example.model.MovablePropState
import com.example.model.Quat
import com.example.model.RoomControlMode
import com.example.model.RoomCustomConfig
import com.example.model.RoomInteractable
import com.example.model.RoomPlayerState
import com.example.model.WifiRouterConfig
import com.example.model.WifiSignalInfo
import com.example.model.WindowState
import com.example.ui.theme.FluentEmerald
import com.example.ui.theme.FluentRose
import com.example.ui.theme.JetBrainsMono
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.cos

private val HudGlass = Color(0xECFFFFFF)
private val HudHairline = Color(0x22000000)
private val HudInk = Color(0xFF111315)
private val HudMuted = Color(0xFF6B7280)
private val HudSubtle = Color(0xFFF3F4F6)
private val HudBlack = Color(0xFF141619)
private val HudAccent = Color(0xFF0284C7)

/**
 * Non-Compose mutable simulation state that runs smoothly at 60fps.
 * Decouples touch dragging & physics completely from ViewModel StateFlows to guarantee ZERO jitter!
 */
private class RoomLiveState(
    initialPlayer: RoomPlayerState,
    initialProps: Map<RoomInteractable, MovablePropState>,
    initialHeld: RoomInteractable?,
) {
    var x = initialPlayer.x
    var z = initialPlayer.z
    var yaw = initialPlayer.yaw
    var pitch = initialPlayer.pitch
    var isSeated = initialPlayer.isSeated
    var walkBobPhase = initialPlayer.walkBobPhase
    var focusedObject: RoomInteractable? = initialPlayer.focusedObject
    var heldPropId: RoomInteractable? = initialHeld
    val props = LinkedHashMap<RoomInteractable, MovablePropState>(initialProps)
    var joyX = 0f
    var joyY = 0f
    val heldKeys = HashSet<Key>()
    var animTime = 0f
    var dirty = false

    fun toPlayerState(): RoomPlayerState = RoomPlayerState(
        x = x, z = z, yaw = yaw, pitch = pitch,
        isSeated = isSeated, walkBobPhase = walkBobPhase,
        focusedObject = focusedObject,
    )
}

@Composable
fun RoomScreen(
    player: RoomPlayerState,
    props: Map<RoomInteractable, MovablePropState>,
    heldPropId: RoomInteractable?,
    roomConfig: RoomCustomConfig,
    acState: AcState,
    wifiRouterConfig: WifiRouterConfig,
    wifiSignal: WifiSignalInfo,
    wifiOn: Boolean,
    pcPowerOn: Boolean,
    isOsDarkTheme: Boolean,
    openWindows: List<WindowState>,
    pcScreenSnapshot: ImageBitmap?,
    customPosterBitmap: ImageBitmap?,
    phoneWallpaperBitmap: ImageBitmap?,
    controlMode: RoomControlMode,
    enterPcProgress: Float,
    toastMessage: String?,
    onUpdatePlayer: (RoomPlayerState) -> Unit,
    onUpdateProps: (Map<RoomInteractable, MovablePropState>) -> Unit,
    onSetHeldPropId: (RoomInteractable?) -> Unit,
    onPersistSnapshot: () -> Unit,
    onUpdateRoomConfig: ((RoomCustomConfig) -> RoomCustomConfig) -> Unit,
    onToggleRoomLights: () -> Unit,
    onTogglePowerStrip: () -> Unit,
    onUpdateAcState: ((AcState) -> AcState) -> Unit,
    onSaveWifiSetup: (ssid: String, password: String, securityEnabled: Boolean) -> Unit,
    onPickPosterUri: (Uri) -> Unit,
    onPickWallpaperUri: (Uri) -> Unit,
    onAddToInventory: (RoomInteractable) -> Unit,
    onRemoveFromInventory: (RoomInteractable) -> Unit,
    onSavePhoneNotes: (String) -> Unit,
    onToggleControlMode: () -> Unit,
    onToggleWifiAtRouter: () -> Unit,
    onTogglePcPower: () -> Unit,
    onRoomHintToast: (String) -> Unit,
    onEnterPc: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Non-Compose live state & zero-alloc render cache
    val live = remember { RoomLiveState(player, props, heldPropId) }
    val renderCache = remember { RoomRenderCache() }
    val frameTick = remember { mutableIntStateOf(0) }

    // Lightweight HUD states updated ONLY on discrete changes (never every frame!)
    var hudFocused by remember { mutableStateOf(player.focusedObject) }
    var hudHeld by remember { mutableStateOf(heldPropId) }
    var hudHoldDist by remember { mutableFloatStateOf(heldPropId?.let { props[it]?.holdDist } ?: 0.9f) }
    var hudKeysSnapshot by remember { mutableStateOf(setOf<Key>()) }
    var freeRotateMode by remember { mutableStateOf(false) }

    var showHelpDialog by remember { mutableStateOf(false) }
    var showAcRemoteDialog by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var showInventoryDialog by remember { mutableStateOf(false) }
    var showPhoneOverlay by remember { mutableStateOf(false) }
    var phoneInitialApp by remember { mutableStateOf(PhoneApp.HOME) }

    val latestConfig by rememberUpdatedState(roomConfig)
    val latestAc by rememberUpdatedState(acState)
    val latestWifiOn by rememberUpdatedState(wifiOn)
    val latestWifiBars by rememberUpdatedState(if (wifiOn && roomConfig.powerStripOn && wifiRouterConfig.connectedToRouter) wifiSignal.bars else 0)
    val latestPcPower by rememberUpdatedState(pcPowerOn)
    val latestDark by rememberUpdatedState(isOsDarkTheme)
    val latestWindows by rememberUpdatedState(openWindows)
    val latestScreenSnap by rememberUpdatedState(pcScreenSnapshot)
    val latestPosterBmp by rememberUpdatedState(customPosterBitmap)
    val latestEnterProg by rememberUpdatedState(enterPcProgress)
    val latestPhoneOpen by rememberUpdatedState(showPhoneOverlay)

    // Direct Files/Tệp picker (SAF OpenDocument) — NO intermediate gallery picker UI, zero permissions!
    val posterPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onPickPosterUri(uri)
        }
    }
    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onPickWallpaperUri(uri)
        }
    }

    val syncToViewModel: (Boolean) -> Unit = { persist ->
        onUpdatePlayer(live.toPlayerState())
        onUpdateProps(LinkedHashMap(live.props))
        onSetHeldPropId(live.heldPropId)
        live.dirty = false
        if (persist) onPersistSnapshot()
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try { focusRequester.requestFocus() } catch (_: Exception) {}
    }

    DisposableEffect(Unit) {
        onDispose { syncToViewModel(true) }
    }

    val rotatePropByAxis: (RoomInteractable?, Float, Float, Float, Float) -> Unit = { target, ax, ay, az, angle ->
        if (target != null) {
            live.props[target]?.let { p ->
                if (p.canGrab) {
                    val dq = Quat.fromAxisAngle(ax, ay, az, angle)
                    val nq = (dq * p.quat()).normalized()
                    live.props[target] = p.copy(qx = nq.x, qy = nq.y, qz = nq.z, qw = nq.w)
                    live.dirty = true
                    frameTick.intValue++
                }
            }
        }
    }

    val adjustHoldDist: (Float) -> Unit = { delta ->
        val id = live.heldPropId
        if (id != null) {
            live.props[id]?.let { p ->
                val nd = (p.holdDist + delta).coerceIn(0.45f, 2.20f)
                live.props[id] = p.copy(holdDist = nd)
                hudHoldDist = nd
                live.dirty = true
            }
        }
    }

    val setHoldDistAbs: (Float) -> Unit = { value ->
        val id = live.heldPropId
        if (id != null) {
            live.props[id]?.let { p ->
                val nd = value.coerceIn(0.45f, 2.20f)
                live.props[id] = p.copy(holdDist = nd)
                hudHoldDist = nd
                live.dirty = true
            }
        }
    }

    val stowInBackpack: (RoomInteractable) -> Unit = { id ->
        if (live.heldPropId == id) {
            live.heldPropId = null
            hudHeld = null
            freeRotateMode = false
        }
        live.props[id]?.let { p ->
            live.props[id] = p.copy(isHeld = false, vx = 0f, vy = 0f, vz = 0f, wx = 0f, wy = 0f, wz = 0f)
        }
        onAddToInventory(id)
        syncToViewModel(true)
        onRoomHintToast("Đã cất ${id.promptTitle} vào Balo")
    }

    val placeFromBackpack: (RoomInteractable) -> Unit = { id ->
        onRemoveFromInventory(id)
        val dir = RoomBounds.forwardVector(live.yaw, 0f)
        val tx = (live.x + dir.x * 0.95f).coerceIn(RoomBounds.MIN_X + 0.35f, RoomBounds.MAX_X - 0.35f)
        val tz = (live.z + dir.z * 0.95f).coerceIn(RoomBounds.MIN_Z + 0.35f, RoomBounds.MAX_Z - 0.35f)
        live.props[id]?.let { p ->
            val ty = if (id == RoomInteractable.PHONE && RoomBounds.isOverDesk(tx, tz)) RoomBounds.DESK_TOP_Y + 0.02f else if (id == RoomInteractable.PHONE) 0.95f else 0.90f
            live.props[id] = p.copy(x = tx, y = ty, z = tz, isHeld = false, vx = 0f, vy = 0f, vz = 0f, wx = 0f, wy = 0f, wz = 0f)
        }
        syncToViewModel(true)
        onRoomHintToast("Đã đặt ${id.promptTitle} ra phòng")
    }

    val grabOrDrop: (RoomInteractable?) -> Unit = { candidate ->
        val currentlyHeld = live.heldPropId
        if (currentlyHeld != null) {
            live.props[currentlyHeld]?.let { p ->
                live.props[currentlyHeld] = p.copy(
                    isHeld = false,
                    vx = p.vx * 0.22f,
                    vy = 0f,
                    vz = p.vz * 0.22f,
                    wx = 0f, wy = 0f, wz = 0f,
                )
            }
            live.heldPropId = null
            hudHeld = null
            freeRotateMode = false
            syncToViewModel(true)
            onRoomHintToast("Đã đặt xuống ${currentlyHeld.promptTitle}")
        } else if (candidate != null) {
            val prop = live.props[candidate]
            if (prop != null && prop.canGrab) {
                if (live.isSeated && candidate == RoomInteractable.OFFICE_CHAIR) {
                    live.isSeated = false
                }
                live.props[candidate] = prop.copy(isHeld = true, vx = 0f, vy = 0f, vz = 0f, wx = 0f, wy = 0f, wz = 0f)
                live.heldPropId = candidate
                hudHeld = candidate
                hudHoldDist = prop.holdDist
                syncToViewModel(false)
                onRoomHintToast("Đang cầm ${candidate.promptTitle} • Kéo hoặc bấm Xoay tự do")
            } else {
                onRoomHintToast("Vật phẩm này gắn cố định trên tường.")
            }
        }
    }

    val throwHeld: () -> Unit = {
        val id = live.heldPropId
        if (id != null) {
            val dir = RoomBounds.forwardVector(live.yaw, live.pitch)
            val right = RoomBounds.rightVector(live.yaw)
            live.props[id]?.let { p ->
                val power = (6.4f / p.mass.coerceIn(0.4f, 2.8f)).coerceIn(3.2f, 7.8f)
                live.props[id] = p.copy(
                    isHeld = false,
                    vx = dir.x * power,
                    vy = dir.y * power + 2.0f,
                    vz = dir.z * power,
                    wx = right.x * 3.8f + dir.x * 1.4f,
                    wy = 2.9f,
                    wz = right.z * 3.8f + dir.z * 1.4f,
                )
            }
            live.heldPropId = null
            hudHeld = null
            freeRotateMode = false
            syncToViewModel(true)
            onRoomHintToast("Đã ném ${id.promptTitle}")
        }
    }

    val openPhoneOn: (PhoneApp) -> Unit = { app ->
        phoneInitialApp = app
        syncToViewModel(true)
        showPhoneOverlay = true
    }

    val performInteraction: (RoomInteractable?) -> Unit = { target ->
        val effectivePcOn = pcPowerOn && roomConfig.powerStripOn
        when (target) {
            RoomInteractable.PC_WORKSTATION -> {
                if (!roomConfig.powerStripOn) {
                    onRoomHintToast("Ổ điện dưới gầm bàn đang TẮT! Hãy bật ổ điện trước.")
                } else if (!effectivePcOn) {
                    onRoomHintToast("PC đang tắt! Hãy bật nút nguồn trên Thùng máy.")
                } else {
                    syncToViewModel(true)
                    onEnterPc()
                }
            }
            RoomInteractable.PC_TOWER -> {
                if (!roomConfig.powerStripOn) onRoomHintToast("Chưa có điện! Hãy bật Ổ điện dưới gầm bàn.")
                else onTogglePcPower()
            }
            RoomInteractable.WIFI_ROUTER -> {
                if (!roomConfig.powerStripOn) onRoomHintToast("Chưa có điện! Hãy bật Ổ điện dưới gầm bàn.")
                else onToggleWifiAtRouter()
            }
            RoomInteractable.POWER_STRIP -> onTogglePowerStrip()
            RoomInteractable.PHONE -> {
                stowInBackpack(RoomInteractable.PHONE)
            }
            RoomInteractable.WALL_POSTER -> {
                // Opens system Files/Tệp folder directly (no intermediate gallery picker UI!)
                posterPickerLauncher.launch(arrayOf("image/*"))
            }
            RoomInteractable.AC_REMOTE, RoomInteractable.AC_UNIT -> showAcRemoteDialog = true
            RoomInteractable.LIGHT_SWITCH -> onToggleRoomLights()
            RoomInteractable.OFFICE_CHAIR -> {
                val chair = live.props[RoomInteractable.OFFICE_CHAIR]
                if (live.isSeated) {
                    live.isSeated = false
                    live.x = chair?.x ?: -0.10f
                    live.z = (chair?.z ?: -0.90f) + 0.85f
                    live.yaw = 0f; live.pitch = -0.04f
                } else {
                    live.isSeated = true
                    live.x = chair?.x ?: -0.10f
                    live.z = (chair?.z ?: -0.90f) - 0.14f
                    live.yaw = 0f; live.pitch = -0.01f
                }
                syncToViewModel(true)
            }
            RoomInteractable.KEYBOARD, RoomInteractable.MOUSE -> grabOrDrop(target)
            null -> Unit
        }
    }

    // Silky-smooth 60fps simulation loop — writes ONLY to non-Compose `live` + bumps `frameTick`!
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var lastVmSyncNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNanos = now
                if (latestPhoneOpen) return@withFrameNanos

                live.animTime += dt

                var turnDelta = 0f
                if (Key.Q in live.heldKeys) turnDelta -= 1.85f * dt
                if (Key.E in live.heldKeys) turnDelta += 1.85f * dt

                var moveForward = -live.joyY
                var moveRight = live.joyX
                if (Key.W in live.heldKeys || Key.DirectionUp in live.heldKeys) moveForward += 1f
                if (Key.S in live.heldKeys || Key.DirectionDown in live.heldKeys) moveForward -= 1f
                if (Key.D in live.heldKeys || Key.DirectionRight in live.heldKeys) moveRight += 1f
                if (Key.A in live.heldKeys || Key.DirectionLeft in live.heldKeys) moveRight -= 1f

                val mag = sqrt(moveForward * moveForward + moveRight * moveRight)
                if (turnDelta != 0f) {
                    live.yaw += turnDelta
                    if (live.yaw > PI) live.yaw -= (2 * PI).toFloat()
                    if (live.yaw < -PI) live.yaw += (2 * PI).toFloat()
                    live.dirty = true
                }
                if (mag > 0.05f) {
                    if (live.isSeated && mag > 0.25f) {
                        live.isSeated = false
                        live.z = (live.props[RoomInteractable.OFFICE_CHAIR]?.z ?: -0.90f) + 0.85f
                    }
                    val normF = (moveForward / mag).coerceIn(-1f, 1f)
                    val normR = (moveRight / mag).coerceIn(-1f, 1f)
                    val speed = 2.30f
                    val fx = sin(live.yaw)
                    val fz = -cos(live.yaw)
                    val rx = cos(live.yaw)
                    val rz = sin(live.yaw)
                    val resolved = RoomBounds.resolveMovement(
                        live.x, live.z,
                        live.x + (fx * normF + rx * normR) * speed * dt,
                        live.z + (fz * normF + rz * normR) * speed * dt,
                        live.props[RoomInteractable.OFFICE_CHAIR],
                    )
                    live.x = resolved.first
                    live.z = resolved.second
                    live.walkBobPhase += dt * 9.0f
                    live.dirty = true
                }

                // Keyboard continuous 3-axis rotation & distance
                val rotTarget = live.heldPropId ?: live.focusedObject
                if (rotTarget != null) {
                    val p = live.props[rotTarget]
                    if (p != null && p.canGrab) {
                        var nq = p.quat()
                        var changed = false
                        if (Key.R in live.heldKeys) {
                            nq = (Quat.fromAxisAngle(0f, 1f, 0f, 2.6f * dt) * nq).normalized()
                            changed = true
                        }
                        if (Key.V in live.heldKeys) {
                            val r = RoomBounds.rightVector(live.yaw)
                            nq = (Quat.fromAxisAngle(r.x, r.y, r.z, 2.6f * dt) * nq).normalized()
                            changed = true
                        }
                        if (Key.C in live.heldKeys) {
                            val f = RoomBounds.forwardVector(live.yaw, live.pitch)
                            nq = (Quat.fromAxisAngle(f.x, f.y, f.z, 2.6f * dt) * nq).normalized()
                            changed = true
                        }
                        var nd = p.holdDist
                        if (live.heldPropId == rotTarget && Key.Z in live.heldKeys) {
                            nd = (nd - 1.0f * dt).coerceIn(0.45f, 2.20f)
                            hudHoldDist = nd
                            changed = true
                        }
                        if (live.heldPropId == rotTarget && Key.X in live.heldKeys) {
                            nd = (nd + 1.0f * dt).coerceIn(0.45f, 2.20f)
                            hudHoldDist = nd
                            changed = true
                        }
                        if (changed) {
                            live.props[rotTarget] = p.copy(qx = nq.x, qy = nq.y, qz = nq.z, qw = nq.w, holdDist = nd)
                            live.dirty = true
                        }
                    }
                }

                val anyMoving = RoomBounds.stepPropPhysicsInPlace(
                    props = live.props,
                    playerX = live.x,
                    playerZ = live.z,
                    playerYaw = live.yaw,
                    playerPitch = live.pitch,
                    isSeated = live.isSeated,
                    inventoryItems = latestConfig.inventoryItems,
                    dt = dt,
                )
                if (anyMoving) live.dirty = true

                val focused = RoomBounds.detectFocusedProp(
                    live.x, live.z, live.yaw, live.pitch, live.isSeated,
                    live.props, latestConfig.inventoryItems,
                )
                live.focusedObject = focused
                if (focused != hudFocused) {
                    hudFocused = focused
                }

                // Trigger ONLY Canvas redraw — zero full-screen recomposition!
                frameTick.intValue++

                // Throttled background sync for live Wi-Fi signal distance (~450ms)
                if (live.dirty && now - lastVmSyncNanos > 450_000_000L) {
                    lastVmSyncNanos = now
                    onUpdatePlayer(live.toPlayerState())
                    onUpdateProps(LinkedHashMap(live.props))
                    live.dirty = false
                }
            }
        }
    }

    val effectivePcOn = pcPowerOn && roomConfig.powerStripOn
    val effectiveWifiOn = wifiOn && roomConfig.powerStripOn
    val phoneInBag = RoomInteractable.PHONE.name in roomConfig.inventoryItems

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE5E7EB))
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (showPhoneOverlay) return@onKeyEvent false
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp
                when (event.key) {
                    Key.W, Key.A, Key.S, Key.D,
                    Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight,
                    Key.Q, Key.E, Key.R, Key.V, Key.C, Key.Z, Key.X,
                    -> {
                        if (isDown) live.heldKeys.add(event.key) else if (isUp) live.heldKeys.remove(event.key)
                        hudKeysSnapshot = HashSet(live.heldKeys)
                        true
                    }
                    Key.F, Key.Enter, Key.Spacebar -> {
                        if (isDown) performInteraction(live.focusedObject)
                        true
                    }
                    Key.G -> {
                        if (isDown) grabOrDrop(live.focusedObject)
                        true
                    }
                    Key.T -> {
                        if (isDown) throwHeld()
                        true
                    }
                    Key.L -> {
                        if (isDown) onToggleRoomLights()
                        true
                    }
                    Key.B, Key.I -> {
                        if (isDown) showInventoryDialog = !showInventoryDialog
                        true
                    }
                    else -> false
                }
            }
    ) {
        // 3D Studio Canvas — reads frameTick so ONLY this Canvas invalidates at 60fps!
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(controlMode, freeRotateMode) {
                    detectDragGestures(
                        onDragEnd = { syncToViewModel(true) },
                    ) { change, dragAmount ->
                        change.consume()
                        val held = live.heldPropId
                        if (freeRotateMode && held != null) {
                            val sens = 0.0085f
                            val up = RoomBounds.upVector(live.yaw, live.pitch)
                            val right = RoomBounds.rightVector(live.yaw)
                            val qYaw = Quat.fromAxisAngle(up.x, up.y, up.z, dragAmount.x * sens)
                            val qPitch = Quat.fromAxisAngle(right.x, right.y, right.z, dragAmount.y * sens)
                            live.props[held]?.let { prop ->
                                val nq = (qPitch * qYaw * prop.quat()).normalized()
                                live.props[held] = prop.copy(qx = nq.x, qy = nq.y, qz = nq.z, qw = nq.w)
                                live.dirty = true
                            }
                        } else {
                            val sensitivity = if (controlMode == RoomControlMode.KEYBOARD) 0.0040f else 0.0048f
                            live.yaw += dragAmount.x * sensitivity
                            live.pitch = (live.pitch - dragAmount.y * sensitivity).coerceIn(-0.82f, 0.76f)
                            live.dirty = true
                        }
                    }
                }
        ) {
            // Read frameTick inside draw lambda to isolate invalidation to this Canvas!
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick.intValue

            renderMinimalistStudioRoom(
                cache = renderCache,
                playerX = live.x,
                playerZ = live.z,
                playerYaw = live.yaw,
                playerPitch = live.pitch,
                isSeated = live.isSeated,
                walkBobPhase = live.walkBobPhase,
                focusedId = live.focusedObject,
                propsMap = live.props,
                roomConfig = latestConfig,
                acState = latestAc,
                wifiOn = latestWifiOn,
                wifiSignalBars = latestWifiBars,
                pcPowerOn = latestPcPower,
                isOsDarkTheme = latestDark,
                openWindows = latestWindows,
                pcScreenSnapshot = latestScreenSnap,
                customPosterBitmap = latestPosterBmp,
                animTimeSec = live.animTime,
                enterPcProgress = latestEnterProg,
            )
        }

        // Crosshair Reticle
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(if (hudFocused != null || hudHeld != null) 28.dp else 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(if (hudFocused != null || hudHeld != null) 24.dp else 5.dp)
                    .border(
                        width = if (hudFocused != null || hudHeld != null) 1.6.dp else 1.dp,
                        color = when {
                            freeRotateMode -> Color(0xFFA855F7)
                            hudHeld != null -> HudAccent
                            hudFocused != null -> HudBlack
                            else -> HudInk.copy(alpha = 0.55f)
                        },
                        shape = CircleShape,
                    )
                    .background(
                        if (hudFocused != null || hudHeld != null) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.75f),
                        CircleShape,
                    )
            )
            if (hudFocused != null || hudHeld != null) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(
                            if (freeRotateMode) Color(0xFFA855F7) else if (hudHeld != null) HudAccent else HudBlack,
                            CircleShape,
                        )
                )
            }
        }

        // HUD Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Top-right HUD pills
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Backpack button
                HudPill(
                    icon = Icons.Rounded.Backpack,
                    label = if (roomConfig.inventoryItems.isNotEmpty()) "Balo (${roomConfig.inventoryItems.size})" else "Balo",
                    tint = if (roomConfig.inventoryItems.isNotEmpty()) HudAccent else HudInk,
                    testTag = "room_inventory_button",
                    onClick = { showInventoryDialog = true },
                )

                // Quick Smartphone button when phone is in backpack
                if (phoneInBag) {
                    HudPill(
                        icon = Icons.Rounded.Smartphone,
                        label = "Điện thoại",
                        tint = FluentEmerald,
                        testTag = "room_open_phone_button",
                        onClick = { openPhoneOn(PhoneApp.HOME) },
                    )
                }

                // PC Power status
                HudPill(
                    icon = Icons.Rounded.PowerSettingsNew,
                    label = if (effectivePcOn) "PC Bật" else if (!roomConfig.powerStripOn) "Mất điện" else "PC Tắt",
                    tint = if (effectivePcOn) FluentEmerald else FluentRose,
                    onClick = {
                        onRoomHintToast(
                            if (!roomConfig.powerStripOn) "Hãy bật Ổ điện dưới gầm bàn!"
                            else "Hãy lại gần Thùng máy PC để bật / tắt nguồn."
                        )
                    },
                )

                // Live Wi-Fi signal pill — tapping opens Wi-Fi Router app on the smartphone!
                Surface(
                    color = HudGlass,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, HudHairline),
                    modifier = Modifier
                        .shadow(2.dp, RoundedCornerShape(99.dp))
                        .testTag("room_wifi_status_chip")
                        .height(40.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { openPhoneOn(PhoneApp.ROUTER) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        SignalBarsIndicator(
                            bars = if (effectiveWifiOn && wifiRouterConfig.connectedToRouter) wifiSignal.bars else 0,
                            activeColor = if (effectiveWifiOn && wifiRouterConfig.connectedToRouter && wifiSignal.inRange) FluentEmerald else HudAccent,
                            inactiveColor = Color(0xFFCBD5E1),
                        )
                        Text(
                            text = if (effectiveWifiOn) "${wifiSignal.percent}% • ${String.format(Locale.US, "%.1f", wifiSignal.distanceMeters)}m" else "OFF",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (effectiveWifiOn) HudInk else FluentRose,
                        )
                    }
                }

                HudPill(
                    icon = Icons.Rounded.Lightbulb,
                    label = if (roomConfig.lightsOn) "Đèn" else "Tối",
                    tint = if (roomConfig.lightsOn) Color(0xFFD97706) else HudMuted,
                    onClick = onToggleRoomLights,
                )

                HudPill(
                    icon = Icons.Rounded.AcUnit,
                    label = if (acState.powerOn) "${acState.targetTempC}°C" else "AC",
                    tint = if (acState.powerOn) HudAccent else HudMuted,
                    onClick = { showAcRemoteDialog = true },
                )

                HudPill(
                    icon = Icons.Rounded.Tune,
                    label = "Phòng",
                    tint = HudInk,
                    onClick = { showCustomizeDialog = true },
                )

                Surface(
                    color = HudGlass,
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, HudHairline),
                    modifier = Modifier
                        .shadow(2.dp, RoundedCornerShape(99.dp))
                        .testTag("room_control_mode_button")
                        .height(40.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { onToggleControlMode() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (controlMode == RoomControlMode.TOUCH) Icons.Rounded.TouchApp else Icons.Rounded.Keyboard,
                            contentDescription = "Chế độ điều khiển",
                            tint = HudInk,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (controlMode == RoomControlMode.TOUCH) "Cảm ứng" else "PC",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudInk,
                        )
                    }
                }

                IconButton(
                    onClick = { showHelpDialog = true },
                    modifier = Modifier
                        .testTag("room_help_button")
                        .shadow(2.dp, CircleShape)
                        .background(HudGlass, CircleShape)
                        .border(1.dp, HudHairline, CircleShape),
                ) {
                    Icon(Icons.Rounded.HelpOutline, "Hướng dẫn", tint = HudInk, modifier = Modifier.size(18.dp))
                }
            }

            // Contextual Object Prompt & Held Manipulation Toolbar
            val activeObj = hudHeld ?: hudFocused
            AnimatedVisibility(
                visible = activeObj != null && enterPcProgress < 0.1f,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center).padding(top = 74.dp),
            ) {
                activeObj?.let { obj ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (hudHeld == null) {
                            Surface(
                                color = HudGlass,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HudHairline),
                                modifier = Modifier
                                    .shadow(6.dp, RoundedCornerShape(12.dp))
                                    .testTag("room_interact_prompt")
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { performInteraction(obj) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(25.dp).background(HudBlack, RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("F", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color.White)
                                    }
                                    Column {
                                        Text(obj.promptTitle, style = MaterialTheme.typography.titleSmall, color = HudInk)
                                        val dynamicHint = when (obj) {
                                            RoomInteractable.PC_TOWER -> if (!roomConfig.powerStripOn) "Ổ điện dưới bàn đang tắt" else if (effectivePcOn) "Tắt nguồn PC" else "Bật nguồn PC"
                                            RoomInteractable.WIFI_ROUTER -> if (!roomConfig.powerStripOn) "Ổ điện đang tắt" else if (effectiveWifiOn) "Tắt nguồn • '${wifiRouterConfig.ssid}' (${wifiSignal.percent}%)" else "Bật nguồn bộ phát Wi-Fi"
                                            RoomInteractable.POWER_STRIP -> if (roomConfig.powerStripOn) "Đang BẬT nguồn tổng — Bấm để ngắt điện" else "Đang TẮT — Bấm để cấp điện cho bàn PC"
                                            RoomInteractable.PHONE -> "Nhặt vào Balo để dùng mọi lúc"
                                            RoomInteractable.WALL_POSTER -> "Đổi tranh — mở trực tiếp thư mục Tệp"
                                            RoomInteractable.PC_WORKSTATION -> if (effectivePcOn) "Mở hệ điều hành DevOS Hybrid" else if (!roomConfig.powerStripOn) "Mất điện — bật ổ điện dưới bàn" else "PC đang tắt — hãy bật Thùng máy"
                                            RoomInteractable.OFFICE_CHAIR -> if (live.isSeated) "Đứng dậy khỏi ghế" else "Ngồi xuống làm việc"
                                            RoomInteractable.AC_UNIT -> if (acState.powerOn) "Đang bật ${acState.targetTempC}°C • Chỉnh điều khiển" else "Mở Remote điều hòa"
                                            RoomInteractable.AC_REMOTE -> "Mở điều khiển điều hòa hoặc cầm lên"
                                            RoomInteractable.LIGHT_SWITCH -> if (roomConfig.lightsOn) "Tắt đèn trần phòng" else "Bật đèn trần phòng"
                                            else -> "Cầm vật phẩm để xoay tự do 3D / ném"
                                        }
                                        Text(dynamicHint, style = MaterialTheme.typography.bodySmall, color = HudMuted)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (obj == RoomInteractable.PHONE) {
                                    TouchActionPill(Icons.Rounded.Smartphone, "Mở điện thoại", highlight = true) {
                                        openPhoneOn(PhoneApp.HOME)
                                    }
                                    TouchActionPill(Icons.Rounded.Backpack, "Cất vào Balo") {
                                        stowInBackpack(RoomInteractable.PHONE)
                                    }
                                }
                                if (obj == RoomInteractable.WALL_POSTER) {
                                    TouchActionPill(Icons.Rounded.Image, "Đổi tranh (Tệp)", highlight = true) {
                                        posterPickerLauncher.launch(arrayOf("image/*"))
                                    }
                                }
                                if (obj == RoomInteractable.WIFI_ROUTER) {
                                    TouchActionPill(Icons.Rounded.Router, "Đổi MK trên ĐT", highlight = true) {
                                        openPhoneOn(PhoneApp.ROUTER)
                                    }
                                }
                                if (obj == RoomInteractable.POWER_STRIP) {
                                    TouchActionPill(
                                        Icons.Rounded.ElectricalServices,
                                        if (roomConfig.powerStripOn) "Ngắt điện" else "Cấp điện",
                                        highlight = true,
                                        highlightColor = if (roomConfig.powerStripOn) FluentRose else FluentEmerald,
                                    ) { onTogglePowerStrip() }
                                }
                                if (obj.canGrab) {
                                    TouchActionPill(Icons.Rounded.PanTool, "Cầm") { grabOrDrop(obj) }
                                    TouchActionPill(Icons.Rounded.RotateRight, "Xoay") {
                                        rotatePropByAxis(obj, 0f, 1f, 0f, 0.45f)
                                        syncToViewModel(true)
                                    }
                                }
                                if (obj == RoomInteractable.PC_TOWER && roomConfig.powerStripOn) {
                                    TouchActionPill(Icons.Rounded.PowerSettingsNew, if (pcPowerOn) "Tắt PC" else "Bật PC") { onTogglePcPower() }
                                }
                                if (obj == RoomInteractable.AC_REMOTE || obj == RoomInteractable.AC_UNIT) {
                                    TouchActionPill(Icons.Rounded.AcUnit, "Remote AC", highlight = true) { showAcRemoteDialog = true }
                                }
                            }
                        } else {
                            // HELD OBJECT: Free 3D trackball toggle + Yaw/Pitch/Roll + Distance Slider + Stow/Place/Throw!
                            Surface(
                                color = HudGlass,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (freeRotateMode) Color(0xFFA855F7) else HudAccent),
                                modifier = Modifier.shadow(6.dp, RoundedCornerShape(14.dp)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        TouchActionPill(Icons.Rounded.PanTool, "Đặt xuống") { grabOrDrop(null) }
                                        TouchActionPill(Icons.Rounded.Backpack, "Vào Balo") { hudHeld?.let { stowInBackpack(it) } }
                                        TouchActionPill(Icons.Rounded.SportsBasketball, "Ném") { throwHeld() }
                                        TouchActionPill(
                                            icon = Icons.Rounded.Autorenew,
                                            label = if (freeRotateMode) "Đang xoay 3D" else "Xoay tự do",
                                            highlight = freeRotateMode,
                                            highlightColor = Color(0xFFA855F7),
                                        ) {
                                            freeRotateMode = !freeRotateMode
                                            onRoomHintToast(
                                                if (freeRotateMode) "Kéo màn hình để xoay tự do mọi góc!"
                                                else "Đã chuyển kéo màn hình về xoay camera."
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TouchActionPill(Icons.Rounded.RotateRight, "Ngang") { rotatePropByAxis(hudHeld, 0f, 1f, 0f, 0.42f) }
                                        TouchActionPill(Icons.Rounded.RotateLeft, "Dọc") {
                                            val r = RoomBounds.rightVector(live.yaw)
                                            rotatePropByAxis(hudHeld, r.x, r.y, r.z, 0.42f)
                                        }
                                        TouchActionPill(Icons.Rounded.Flip, "Lật") {
                                            val f = RoomBounds.forwardVector(live.yaw, live.pitch)
                                            rotatePropByAxis(hudHeld, f.x, f.y, f.z, 0.42f)
                                        }
                                        TouchActionPill(Icons.Rounded.Remove, "Gần") { adjustHoldDist(-0.18f) }
                                        TouchActionPill(Icons.Rounded.Add, "Xa") { adjustHoldDist(0.18f) }
                                    }
                                    Row(
                                        modifier = Modifier.width(240.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text("Gần", fontSize = 9.5.sp, color = HudMuted)
                                        Slider(
                                            value = hudHoldDist,
                                            onValueChange = setHoldDistAbs,
                                            valueRange = 0.45f..2.20f,
                                            colors = SliderDefaults.colors(thumbColor = HudAccent, activeTrackColor = HudAccent),
                                            modifier = Modifier.weight(1f).height(26.dp),
                                        )
                                        Text(
                                            text = "${String.format(Locale.US, "%.1f", hudHoldDist)}m",
                                            fontFamily = JetBrainsMono,
                                            fontSize = 9.5.sp,
                                            color = HudInk,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Free rotate active banner
            AnimatedVisibility(
                visible = freeRotateMode && hudHeld != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopStart),
            ) {
                Surface(color = Color(0xFF7E22CE), shape = RoundedCornerShape(99.dp)) {
                    Text(
                        text = "Chế độ xoay 3D tự do • Kéo màn hình để xoay",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Toast notification pill
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp),
            ) {
                Surface(color = HudBlack, shape = RoundedCornerShape(99.dp)) {
                    Text(
                        text = toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            // Bottom movement & PC key legend
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
            ) {
                if (controlMode == RoomControlMode.TOUCH) {
                    MinimalistJoystick(
                        onMove = { x, y -> live.joyX = x; live.joyY = y },
                        modifier = Modifier.testTag("room_virtual_joystick"),
                    )
                } else {
                    Surface(
                        color = HudGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HudHairline),
                        modifier = Modifier.shadow(3.dp, RoundedCornerShape(14.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                MonoKeyCap("Q"); MonoKeyCap("W", Key.W in hudKeysSnapshot || Key.DirectionUp in hudKeysSnapshot); MonoKeyCap("E")
                                MonoKeyCap("A", Key.A in hudKeysSnapshot || Key.DirectionLeft in hudKeysSnapshot); MonoKeyCap("S", Key.S in hudKeysSnapshot || Key.DirectionDown in hudKeysSnapshot); MonoKeyCap("D", Key.D in hudKeysSnapshot || Key.DirectionRight in hudKeysSnapshot)
                                Spacer(Modifier.width(4.dp))
                                Text("Đi / Xoay", style = MaterialTheme.typography.labelSmall, color = HudMuted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                MonoKeyCap("F")
                                MonoKeyCap("G", hudHeld != null)
                                MonoKeyCap("T")
                                MonoKeyCap("B")
                                MonoKeyCap("R", Key.R in hudKeysSnapshot)
                                MonoKeyCap("V", Key.V in hudKeysSnapshot)
                                MonoKeyCap("C", Key.C in hudKeysSnapshot)
                                MonoKeyCap("L")
                                Spacer(Modifier.width(4.dp))
                                Text("Dùng / Cầm / Ném / Balo / Xoay / Đèn", style = MaterialTheme.typography.labelSmall, color = HudMuted)
                            }
                        }
                    }
                }
            }
        }

        // Authentic Pixel-style Android Smartphone Overlay
        AnimatedVisibility(
            visible = showPhoneOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            AndroidPhoneScreen(
                initialApp = phoneInitialApp,
                roomConfig = roomConfig,
                acState = acState,
                wifiRouterConfig = wifiRouterConfig,
                wifiSignal = wifiSignal,
                wifiOn = wifiOn,
                phoneWallpaper = phoneWallpaperBitmap,
                onToggleWifiAtRouter = onToggleWifiAtRouter,
                onSaveWifiSetup = onSaveWifiSetup,
                onUpdateRoomConfig = onUpdateRoomConfig,
                onToggleRoomLights = onToggleRoomLights,
                onTogglePowerStrip = onTogglePowerStrip,
                onUpdateAcState = onUpdateAcState,
                onPickPosterFromFiles = { posterPickerLauncher.launch(arrayOf("image/*")) },
                onPickWallpaperFromFiles = { wallpaperPickerLauncher.launch(arrayOf("image/*")) },
                onSaveNotes = onSavePhoneNotes,
                onToast = onRoomHintToast,
                onClose = { showPhoneOverlay = false },
            )
        }
    }

    if (showInventoryDialog) {
        InventoryDialog(
            inventoryItems = roomConfig.inventoryItems,
            onOpenPhone = { openPhoneOn(PhoneApp.HOME) },
            onPlaceItem = placeFromBackpack,
            onDismiss = { showInventoryDialog = false },
        )
    }

    if (showAcRemoteDialog) {
        AcRemoteDialog(
            acState = acState,
            onUpdateAc = onUpdateAcState,
            onDismiss = { showAcRemoteDialog = false },
        )
    }

    if (showCustomizeDialog) {
        RoomCustomizeDialog(
            config = roomConfig,
            onUpdateConfig = onUpdateRoomConfig,
            onTogglePowerStrip = onTogglePowerStrip,
            onPickPosterFromFiles = { posterPickerLauncher.launch(arrayOf("image/*")) },
            onDismiss = { showCustomizeDialog = false },
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = Color.White,
            titleContentColor = HudInk,
            textContentColor = HudMuted,
            title = { Text("Hướng dẫn phòng Studio 3D") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("• Điện thoại Android & Balo: Điện thoại nằm cạnh chuột trên bàn — nhặt vào Balo (B) để mở giao diện Pixel Android có pin thật, Chrome thật, Cài đặt/Gọi/Camera thật.", style = MaterialTheme.typography.bodySmall)
                    Text("• Cài mật khẩu Wi-Fi trên điện thoại: Lại gần bộ phát Wi-Fi bấm 'Đổi MK trên ĐT' hoặc bấm vào cột sóng trên HUD để mở app Router Wi-Fi 6E trên điện thoại.", style = MaterialTheme.typography.bodySmall)
                    Text("• Đổi tranh treo tường: Hướng tâm vào tranh trên tường bên phải rồi bấm F để mở thẳng thư mục Tệp và gắn ảnh trực tiếp lên khung 3D.", style = MaterialTheme.typography.bodySmall)
                    Text("• Ổ điện thông minh: Nằm dưới gầm bàn bên phải — tắt ổ điện sẽ ngắt nguồn toàn bộ PC, màn hình, LED gầm bàn và Router.", style = MaterialTheme.typography.bodySmall)
                    Text("• Bàn phím PC: WASD đi, Q/E nhìn, F dùng, G cầm/đặt, T ném, B balo, R/V/C xoay 3 trục, Z/X gần-xa, L đèn.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Đóng", color = HudBlack, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}

@Composable
private fun HudPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        color = HudGlass,
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, HudHairline),
        modifier = Modifier
            .shadow(2.dp, RoundedCornerShape(99.dp))
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .height(40.dp)
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = HudInk)
        }
    }
}

@Composable
private fun TouchActionPill(
    icon: ImageVector,
    label: String,
    highlight: Boolean = false,
    highlightColor: Color = HudAccent,
    onClick: () -> Unit,
) {
    Surface(
        color = if (highlight) highlightColor else HudGlass,
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, if (highlight) highlightColor else HudHairline),
        modifier = Modifier
            .shadow(3.dp, RoundedCornerShape(99.dp))
            .height(38.dp)
            .clip(RoundedCornerShape(99.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = if (highlight) Color.White else HudInk, modifier = Modifier.size(14.dp))
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = if (highlight) Color.White else HudInk)
        }
    }
}

@Composable
private fun MonoKeyCap(label: String, active: Boolean = false) {
    Box(
        modifier = Modifier
            .size(23.dp)
            .background(if (active) HudBlack else HudSubtle, RoundedCornerShape(5.dp))
            .border(1.dp, if (active) HudBlack else Color(0xFFD1D5DB), RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else HudInk,
        )
    }
}

@Composable
private fun MinimalistJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var thumbX by remember { mutableFloatStateOf(0f) }
    var thumbY by remember { mutableFloatStateOf(0f) }
    val radiusPx = 110f

    Box(
        modifier = modifier
            .size(112.dp)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(HudGlass)
            .border(1.dp, HudHairline, CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { thumbX = 0f; thumbY = 0f; onMove(0f, 0f) },
                    onDragCancel = { thumbX = 0f; thumbY = 0f; onMove(0f, 0f) },
                ) { change, dragAmount ->
                    change.consume()
                    val nx = thumbX + dragAmount.x
                    val ny = thumbY + dragAmount.y
                    val dist = sqrt(nx * nx + ny * ny)
                    if (dist > radiusPx) {
                        thumbX = nx / dist * radiusPx
                        thumbY = ny / dist * radiusPx
                    } else {
                        thumbX = nx; thumbY = ny
                    }
                    onMove(thumbX / radiusPx, thumbY / radiusPx)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(44.dp).border(1.dp, Color(0x18000000), CircleShape))
        Box(
            modifier = Modifier
                .offset { IntOffset((thumbX * 0.46f).roundToInt(), (thumbY * 0.46f).roundToInt()) }
                .size(42.dp)
                .shadow(2.dp, CircleShape)
                .background(HudBlack, CircleShape)
        )
    }
}
