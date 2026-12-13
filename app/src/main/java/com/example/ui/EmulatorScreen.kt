package com.example.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.http.SslError
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DeviceLifecycleState
import com.example.data.EmulatorMode
import com.example.data.EmulatorNote
import com.example.data.ShellMacro
import com.example.data.StudioPreferences
import com.example.data.VirtualDevice
import com.example.data.WallpaperStyle
import com.example.emulator.BridgeConnectionState
import com.example.emulator.RemoteBridgeClient
import com.example.emulator.VirtualApp
import com.example.emulator.VirtualBrowserApp
import com.example.emulator.VirtualCalculatorApp
import com.example.emulator.VirtualFileManager
import com.example.emulator.VirtualFilesApp
import com.example.emulator.VirtualHomeLauncher
import com.example.emulator.VirtualNotesApp
import com.example.emulator.VirtualSettingsApp
import com.example.emulator.VirtualTerminalApp
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private tailrec fun Context.findEmulatorActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findEmulatorActivity()
    else -> null
}

private suspend fun captureWindowRegionBitmap(
    context: Context,
    rootView: android.view.View,
    rect: Rect
): Bitmap {
    val width = rect.width().coerceAtLeast(1)
    val height = rect.height().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val activity = context.findEmulatorActivity()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
        val copied = suspendCancellableCoroutine { cont ->
            try {
                PixelCopy.request(
                    activity.window,
                    rect,
                    bitmap,
                    { copyResult ->
                        cont.resume(copyResult == PixelCopy.SUCCESS)
                    },
                    Handler(Looper.getMainLooper())
                )
            } catch (_: Exception) {
                cont.resume(false)
            }
        }
        if (copied) return bitmap
    }
    val canvas = android.graphics.Canvas(bitmap)
    canvas.translate(-rect.left.toFloat(), -rect.top.toFloat())
    rootView.draw(canvas)
    return bitmap
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmulatorScreen(
    device: VirtualDevice,
    macros: List<ShellMacro>,
    notes: List<EmulatorNote>,
    studioPrefs: StudioPreferences,
    onBack: () -> Unit,
    onUpdateDeviceState: (DeviceLifecycleState?, Boolean?, WallpaperStyle?, String?) -> Unit,
    onSaveNote: (EmulatorNote) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var screenBoundsInWindow by remember { mutableStateOf(Rect()) }

    var isBooting by remember(device.id) { mutableStateOf(true) }
    var isPoweredOn by remember(device.id) { mutableStateOf(true) }
    var bootProgress by remember { mutableFloatStateOf(0f) }
    var bootProgressText by remember { mutableStateOf("Initializing Linux kernel...") }
    var isLandscape by remember { mutableStateOf(device.presetEnum.isTablet) }
    var currentApp by remember { mutableStateOf(VirtualApp.HOME) }
    var browserUrl by remember { mutableStateOf("https://developer.android.com") }
    var showRecents by remember { mutableStateOf(false) }
    val recentApps = remember { mutableStateListOf<VirtualApp>() }
    var volumeLevel by remember { mutableIntStateOf(65) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var showBridgeLogs by remember { mutableStateOf(false) }
    var showShutterFlash by remember { mutableStateOf(false) }

    val remoteClient = remember(device.id) { RemoteBridgeClient() }
    val bridgeState by remoteClient.connectionState.collectAsStateWithLifecycle()
    val bridgeFrame by remoteClient.frameBitmap.collectAsStateWithLifecycle()
    val bridgeLogs by remoteClient.logs.collectAsStateWithLifecycle()

    DisposableEffect(device.id) {
        onUpdateDeviceState(DeviceLifecycleState.RUNNING, null, null, null)
        onDispose {
            remoteClient.disconnect()
            onUpdateDeviceState(DeviceLifecycleState.PAUSED, null, null, null)
        }
    }

    LaunchedEffect(device.id, isBooting) {
        if (isBooting) {
            bootProgress = 0.08f
            val steps = listOf(
                0.28f to "Mounting virtual /system...",
                0.56f to "Starting Zygote & ART...",
                0.84f to "Initializing SurfaceFlinger (${device.screenWidth}x${device.screenHeight})...",
                1.0f to "Boot completed"
            )
            steps.forEach { (progress, step) ->
                bootProgress = progress
                bootProgressText = step
                delay(180L)
            }
            isBooting = false
            if (device.modeEnum == EmulatorMode.REMOTE_BRIDGE &&
                (device.remoteUrl.startsWith("ws://") || device.remoteUrl.startsWith("wss://"))
            ) {
                remoteClient.connect(device.remoteUrl)
            }
        }
    }

    LaunchedEffect(showVolumeHud, volumeLevel) {
        if (showVolumeHud) {
            delay(1400L)
            showVolumeHud = false
        }
    }

    fun openVirtualApp(app: VirtualApp) {
        showRecents = false
        currentApp = app
        if (app != VirtualApp.HOME && !recentApps.contains(app)) {
            recentApps.add(0, app)
        }
    }

    fun captureVirtualScreenshot() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            showShutterFlash = true
            delay(130L)
            showShutterFlash = false
            try {
                val captureRect = if (screenBoundsInWindow.width() > 0 && screenBoundsInWindow.height() > 0) {
                    screenBoundsInWindow
                } else {
                    Rect(0, 0, rootView.width.coerceAtLeast(1), rootView.height.coerceAtLeast(1))
                }
                val bmp = captureWindowRegionBitmap(context, rootView, captureRect)
                val saved = VirtualFileManager.saveScreenshot(context, device.id, bmp)
                snackbarHostState.showSnackbar("Saved screenshot: ${saved.name}")
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("Screenshot failed: ${e.localizedMessage}")
            }
        }
    }

    BackHandler {
        when {
            showRecents -> showRecents = false
            currentApp != VirtualApp.HOME -> currentApp = VirtualApp.HOME
            else -> onBack()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(device.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${device.modeEnum.label} • Android ${device.androidVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("emulator_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to devices")
                    }
                },
                actions = {
                    if (device.modeEnum == EmulatorMode.REMOTE_BRIDGE) {
                        IconButton(
                            onClick = { showBridgeLogs = !showBridgeLogs },
                            modifier = Modifier.testTag("toggle_bridge_logs_button")
                        ) {
                            Icon(Icons.Filled.Terminal, contentDescription = "Toggle bridge console")
                        }
                    }
                    IconButton(
                        onClick = { captureVirtualScreenshot() },
                        modifier = Modifier.testTag("capture_screenshot_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Capture screenshot")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (studioPrefs.showGridOverlay) {
                EngineeringGridBackground()
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                val isWide = maxWidth >= 640.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            VirtualDeviceBezel(
                                device = device,
                                showBezel = studioPrefs.showHardwareBezel,
                                isLandscape = isLandscape,
                                isPoweredOn = isPoweredOn,
                                isBooting = isBooting,
                                bootProgress = bootProgress,
                                bootProgressText = bootProgressText,
                                currentApp = currentApp,
                                browserUrl = browserUrl,
                                showRecents = showRecents,
                                recentApps = recentApps,
                                volumeLevel = volumeLevel,
                                showVolumeHud = showVolumeHud,
                                showShutterFlash = showShutterFlash,
                                macros = macros,
                                notes = notes,
                                bridgeState = bridgeState,
                                bridgeFrame = bridgeFrame,
                                remoteClient = remoteClient,
                                screenLayerModifier = Modifier.onGloballyPositioned { coords ->
                                    val b = coords.boundsInWindow()
                                    screenBoundsInWindow = Rect(
                                        b.left.roundToInt(),
                                        b.top.roundToInt(),
                                        b.right.roundToInt(),
                                        b.bottom.roundToInt()
                                    )
                                },
                                onOpenApp = ::openVirtualApp,
                                onSearchWeb = { query ->
                                    browserUrl = query
                                    openVirtualApp(VirtualApp.BROWSER)
                                },
                                onNavigateBack = {
                                    if (showRecents) showRecents = false
                                    else if (currentApp != VirtualApp.HOME) currentApp = VirtualApp.HOME
                                },
                                onNavigateHome = {
                                    showRecents = false
                                    currentApp = VirtualApp.HOME
                                },
                                onToggleRecents = { showRecents = !showRecents },
                                onCloseRecent = { app ->
                                    recentApps.remove(app)
                                    if (currentApp == app) currentApp = VirtualApp.HOME
                                },
                                onScreencapRequested = ::captureVirtualScreenshot,
                                onUpdateDeviceState = onUpdateDeviceState,
                                onSaveNote = onSaveNote,
                                onDeleteNote = onDeleteNote
                            )
                        }
                        HardwareControlPanel(
                            device = device,
                            isPoweredOn = isPoweredOn,
                            isLandscape = isLandscape,
                            bridgeState = bridgeState,
                            bridgeLogs = bridgeLogs,
                            showBridgeLogs = showBridgeLogs,
                            onPowerToggle = {
                                isPoweredOn = !isPoweredOn
                                if (isPoweredOn) isBooting = true
                            },
                            onReboot = {
                                isPoweredOn = true
                                isBooting = true
                                currentApp = VirtualApp.HOME
                            },
                            onRotate = { isLandscape = !isLandscape },
                            onVolumeUp = {
                                volumeLevel = (volumeLevel + 10).coerceAtMost(100)
                                showVolumeHud = true
                            },
                            onVolumeDown = {
                                volumeLevel = (volumeLevel - 10).coerceAtLeast(0)
                                showVolumeHud = true
                            },
                            onScreenshot = ::captureVirtualScreenshot,
                            onSendBridgeKey = { remoteClient.sendKeyEvent(it) },
                            onConnectBridge = { remoteClient.connect(it) },
                            onDisconnectBridge = { remoteClient.disconnect() },
                            onSendBridgeShell = { remoteClient.sendShellCommand(it) },
                            modifier = Modifier.width(260.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            VirtualDeviceBezel(
                                device = device,
                                showBezel = studioPrefs.showHardwareBezel,
                                isLandscape = isLandscape,
                                isPoweredOn = isPoweredOn,
                                isBooting = isBooting,
                                bootProgress = bootProgress,
                                bootProgressText = bootProgressText,
                                currentApp = currentApp,
                                browserUrl = browserUrl,
                                showRecents = showRecents,
                                recentApps = recentApps,
                                volumeLevel = volumeLevel,
                                showVolumeHud = showVolumeHud,
                                showShutterFlash = showShutterFlash,
                                macros = macros,
                                notes = notes,
                                bridgeState = bridgeState,
                                bridgeFrame = bridgeFrame,
                                remoteClient = remoteClient,
                                screenLayerModifier = Modifier.onGloballyPositioned { coords ->
                                    val b = coords.boundsInWindow()
                                    screenBoundsInWindow = Rect(
                                        b.left.roundToInt(),
                                        b.top.roundToInt(),
                                        b.right.roundToInt(),
                                        b.bottom.roundToInt()
                                    )
                                },
                                onOpenApp = ::openVirtualApp,
                                onSearchWeb = { query ->
                                    browserUrl = query
                                    openVirtualApp(VirtualApp.BROWSER)
                                },
                                onNavigateBack = {
                                    if (showRecents) showRecents = false
                                    else if (currentApp != VirtualApp.HOME) currentApp = VirtualApp.HOME
                                },
                                onNavigateHome = {
                                    showRecents = false
                                    currentApp = VirtualApp.HOME
                                },
                                onToggleRecents = { showRecents = !showRecents },
                                onCloseRecent = { app ->
                                    recentApps.remove(app)
                                    if (currentApp == app) currentApp = VirtualApp.HOME
                                },
                                onScreencapRequested = ::captureVirtualScreenshot,
                                onUpdateDeviceState = onUpdateDeviceState,
                                onSaveNote = onSaveNote,
                                onDeleteNote = onDeleteNote
                            )
                        }

                        AnimatedVisibility(visible = showBridgeLogs && device.modeEnum == EmulatorMode.REMOTE_BRIDGE) {
                            BridgeLogsCard(
                                logs = bridgeLogs,
                                onSendShell = { remoteClient.sendShellCommand(it) },
                                onClear = { remoteClient.clearLogs() }
                            )
                        }

                        CompactHardwareBar(
                            isPoweredOn = isPoweredOn,
                            onPowerToggle = {
                                isPoweredOn = !isPoweredOn
                                if (isPoweredOn) isBooting = true
                            },
                            onReboot = {
                                isPoweredOn = true
                                isBooting = true
                                currentApp = VirtualApp.HOME
                            },
                            onRotate = { isLandscape = !isLandscape },
                            onVolumeUp = {
                                volumeLevel = (volumeLevel + 10).coerceAtMost(100)
                                showVolumeHud = true
                                if (device.modeEnum == EmulatorMode.REMOTE_BRIDGE) {
                                    remoteClient.sendKeyEvent("KEYCODE_VOLUME_UP")
                                }
                            },
                            onVolumeDown = {
                                volumeLevel = (volumeLevel - 10).coerceAtLeast(0)
                                showVolumeHud = true
                                if (device.modeEnum == EmulatorMode.REMOTE_BRIDGE) {
                                    remoteClient.sendKeyEvent("KEYCODE_VOLUME_DOWN")
                                }
                            },
                            onScreenshot = ::captureVirtualScreenshot
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualDeviceBezel(
    device: VirtualDevice,
    showBezel: Boolean,
    isLandscape: Boolean,
    isPoweredOn: Boolean,
    isBooting: Boolean,
    bootProgress: Float,
    bootProgressText: String,
    currentApp: VirtualApp,
    browserUrl: String,
    showRecents: Boolean,
    recentApps: List<VirtualApp>,
    volumeLevel: Int,
    showVolumeHud: Boolean,
    showShutterFlash: Boolean,
    macros: List<ShellMacro>,
    notes: List<EmulatorNote>,
    bridgeState: BridgeConnectionState,
    bridgeFrame: androidx.compose.ui.graphics.ImageBitmap?,
    remoteClient: RemoteBridgeClient,
    screenLayerModifier: Modifier,
    onOpenApp: (VirtualApp) -> Unit,
    onSearchWeb: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateHome: () -> Unit,
    onToggleRecents: () -> Unit,
    onCloseRecent: (VirtualApp) -> Unit,
    onScreencapRequested: () -> Unit,
    onUpdateDeviceState: (DeviceLifecycleState?, Boolean?, WallpaperStyle?, String?) -> Unit,
    onSaveNote: (EmulatorNote) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val rawRatio = (device.screenWidth.toFloat() / device.screenHeight.toFloat()).coerceIn(0.42f, 0.85f)
    val targetAspect = if (isLandscape) (1f / rawRatio).coerceIn(1.25f, 1.95f) else rawRatio
    val animatedAspect by animateFloatAsState(
        targetValue = targetAspect,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "bezel_aspect"
    )
    val bezelRadius by animateDpAsState(
        targetValue = if (showBezel) 28.dp else 14.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "bezel_radius"
    )
    val bezelPadding by animateDpAsState(
        targetValue = if (showBezel) 10.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "bezel_padding"
    )
    val innerRadius by animateDpAsState(
        targetValue = if (showBezel) 20.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "inner_radius"
    )

    val powerStage = when {
        !isPoweredOn -> 0
        isBooting -> 1
        else -> 2
    }

    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val availableRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else animatedAspect
        val matchHeightFirst = availableRatio > animatedAspect

        Surface(
            color = Color(0xFF1A2232),
            shape = RoundedCornerShape(bezelRadius),
            tonalElevation = 8.dp,
            modifier = Modifier
                .aspectRatio(animatedAspect, matchHeightConstraintsFirst = matchHeightFirst)
                .border(
                    width = if (showBezel) 2.5.dp else 1.dp,
                    color = Color(0xFF334155),
                    shape = RoundedCornerShape(bezelRadius)
                )
                .padding(bezelPadding)
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(innerRadius))
                .background(Color.Black)
                .then(screenLayerModifier)
        ) {
            AnimatedContent(
                targetState = powerStage,
                transitionSpec = {
                    fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(180, easing = FastOutSlowInEasing))
                },
                label = "power_stage_transition"
            ) { stage ->
                when (stage) {
                    0 -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "DEVICE POWERED OFF",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = Color(0xFF475569)
                            )
                        }
                    }
                    1 -> {
                        val pulseTransition = rememberInfiniteTransition(label = "boot_pulse")
                        val pulseScale by pulseTransition.animateFloat(
                            initialValue = 0.96f,
                            targetValue = 1.04f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(650, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "boot_pulse_scale"
                        )
                        val animatedProgress by animateFloatAsState(
                            targetValue = bootProgress,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "boot_progress"
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF06090F)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(28.dp)
                            ) {
                                Text(
                                    text = "CloudDroid OS",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    modifier = Modifier.scale(pulseScale)
                                )
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    color = Color(0xFF3DDC84),
                                    trackColor = Color(0xFF1E293B),
                                    modifier = Modifier
                                        .width(160.dp)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                )
                                Text(
                                    text = bootProgressText,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF38BDF8),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            VirtualStatusBar(device = device, showCameraDot = showBezel)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                if (device.modeEnum == EmulatorMode.REMOTE_BRIDGE) {
                                    RemoteBridgeDisplay(
                                        device = device,
                                        bridgeState = bridgeState,
                                        bridgeFrame = bridgeFrame,
                                        onConnect = { remoteClient.connect(it) },
                                        onDisconnect = { remoteClient.disconnect() },
                                        onUpdateRemoteUrl = { newUrl ->
                                            onUpdateDeviceState(null, null, null, newUrl)
                                        },
                                        onTapNormalized = { x, y -> remoteClient.sendTouch(x, y) }
                                    )
                                } else {
                                    AnimatedContent(
                                        targetState = currentApp,
                                        transitionSpec = {
                                            when {
                                                initialState == VirtualApp.BROWSER || targetState == VirtualApp.BROWSER -> {
                                                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                                }
                                                initialState == VirtualApp.HOME && targetState != VirtualApp.HOME -> {
                                                    (fadeIn(tween(180)) + scaleIn(
                                                        initialScale = 0.92f,
                                                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                                    )) togetherWith (fadeOut(tween(140)) + scaleOut(targetScale = 1.04f))
                                                }
                                                initialState != VirtualApp.HOME && targetState == VirtualApp.HOME -> {
                                                    (fadeIn(tween(180)) + scaleIn(
                                                        initialScale = 1.04f,
                                                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                                    )) togetherWith (fadeOut(tween(150)) + scaleOut(targetScale = 0.90f))
                                                }
                                                else -> {
                                                    (fadeIn(tween(160)) + slideInHorizontally { it / 14 }) togetherWith
                                                        fadeOut(tween(120))
                                                }
                                            }
                                        },
                                        label = "virtual_app_transition"
                                    ) { app ->
                                        when (app) {
                                            VirtualApp.HOME -> VirtualHomeLauncher(
                                                device = device,
                                                onOpenApp = onOpenApp,
                                                onSearchWeb = onSearchWeb
                                            )
                                            VirtualApp.BROWSER -> VirtualBrowserApp(
                                                initialUrl = browserUrl,
                                                darkMode = device.darkMode
                                            )
                                            VirtualApp.TERMINAL -> VirtualTerminalApp(
                                                device = device,
                                                macros = macros,
                                                onNavigateApp = onOpenApp,
                                                onScreencapRequested = onScreencapRequested
                                            )
                                            VirtualApp.FILES -> VirtualFilesApp(device = device)
                                            VirtualApp.NOTES -> VirtualNotesApp(
                                                device = device,
                                                notes = notes,
                                                onSaveNote = onSaveNote,
                                                onDeleteNote = onDeleteNote
                                            )
                                            VirtualApp.CALCULATOR -> VirtualCalculatorApp()
                                            VirtualApp.SETTINGS -> VirtualSettingsApp(
                                                device = device,
                                                onToggleDarkMode = { onUpdateDeviceState(null, it, null, null) },
                                                onChangeWallpaper = { onUpdateDeviceState(null, null, it, null) }
                                            )
                                        }
                                    }

                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = showRecents,
                                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f),
                                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.96f)
                                    ) {
                                        VirtualRecentsOverlay(
                                            recentApps = recentApps,
                                            onSelectApp = onOpenApp,
                                            onCloseApp = onCloseRecent,
                                            onDismiss = onToggleRecents
                                        )
                                    }
                                }

                                // Virtual Volume HUD
                                val animatedVol by animateFloatAsState(
                                    targetValue = volumeLevel / 100f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "volume_fill"
                                )
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showVolumeHud,
                                    enter = fadeIn(tween(140)) + slideInHorizontally { it / 2 },
                                    exit = fadeOut(tween(200)) + slideOutHorizontally { it / 2 },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 10.dp)
                                ) {
                                    Surface(
                                        color = Color(0xFF111827).copy(alpha = 0.94f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.border(
                                            1.dp,
                                            Color(0xFF38BDF8).copy(alpha = 0.45f),
                                            RoundedCornerShape(14.dp)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.VolumeUp,
                                                null,
                                                tint = Color(0xFF38BDF8),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(6.dp)
                                                    .height(48.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF1E293B)),
                                                contentAlignment = Alignment.BottomCenter
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .fillMaxHeight(animatedVol)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF38BDF8))
                                                )
                                            }
                                            Text(
                                                "$volumeLevel%",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            VirtualNavBar(
                                onBack = {
                                    if (device.modeEnum == EmulatorMode.REMOTE_BRIDGE) remoteClient.sendKeyEvent("KEYCODE_BACK")
                                    else onNavigateBack()
                                },
                                onHome = {
                                    if (device.modeEnum == EmulatorMode.REMOTE_BRIDGE) remoteClient.sendKeyEvent("KEYCODE_HOME")
                                    else onNavigateHome()
                                },
                                onRecents = {
                                    if (device.modeEnum == EmulatorMode.REMOTE_BRIDGE) remoteClient.sendKeyEvent("KEYCODE_APP_SWITCH")
                                    else onToggleRecents()
                                }
                            )
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showShutterFlash,
                enter = fadeIn(tween(40)),
                exit = fadeOut(tween(150))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.72f))
                )
            }
        }
    }
    }
}

@Composable
private fun VirtualStatusBar(device: VirtualDevice, showCameraDot: Boolean) {
    var timeText by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0E16))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(timeText, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = Color.White)
        if (showCameraDot) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF020617))
                    .border(1.dp, Color(0xFF1E293B), CircleShape)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Wifi, "Wi-Fi", tint = Color(0xFF3DDC84), modifier = Modifier.size(11.dp))
            Icon(Icons.Filled.SignalCellularAlt, "5G", tint = Color.White, modifier = Modifier.size(11.dp))
            Icon(Icons.Filled.BatteryFull, "Battery", tint = Color.White, modifier = Modifier.size(11.dp))
        }
    }
}

@Composable
private fun VirtualNavBar(
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(Color(0xFF080B12)),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onBack()
            },
            modifier = Modifier.size(34.dp).testTag("virtual_nav_back")
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Virtual Back", tint = Color(0xFFCBD5E1), modifier = Modifier.size(15.dp))
        }
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onHome()
            },
            modifier = Modifier.size(34.dp).testTag("virtual_nav_home")
        ) {
            Icon(Icons.Filled.Circle, "Virtual Home", tint = Color.White, modifier = Modifier.size(12.dp))
        }
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onRecents()
            },
            modifier = Modifier.size(34.dp).testTag("virtual_nav_recents")
        ) {
            Icon(Icons.Filled.CropSquare, "Virtual Overview", tint = Color(0xFFCBD5E1), modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun VirtualRecentsOverlay(
    recentApps: List<VirtualApp>,
    onSelectApp: (VirtualApp) -> Unit,
    onCloseApp: (VirtualApp) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(onClick = onDismiss)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (recentApps.isEmpty()) {
            Text("No open virtual apps", color = Color(0xFF94A3B8), fontSize = 12.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recentApps, key = { it.name }) { app ->
                    Surface(
                        color = Color(0xFF1A2436),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clickable { onSelectApp(app) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(app.icon, app.title, tint = app.accentColor, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(app.packageName, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = Color(0xFF94A3B8))
                            }
                            IconButton(onClick = { onCloseApp(app) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Close, "Close app", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RemoteBridgeDisplay(
    device: VirtualDevice,
    bridgeState: BridgeConnectionState,
    bridgeFrame: androidx.compose.ui.graphics.ImageBitmap?,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onUpdateRemoteUrl: (String) -> Unit,
    onTapNormalized: (Float, Float) -> Unit
) {
    var activeUrl by remember(device.id, device.remoteUrl) { mutableStateOf(device.remoteUrl.trim()) }
    if (activeUrl.startsWith("http://") || activeUrl.startsWith("https://")) {
        var webViewInstance by remember { mutableStateOf<WebView?>(null) }
        var progress by remember { mutableIntStateOf(0) }
        var loadError by remember { mutableStateOf<String?>(null) }

        DisposableEffect(activeUrl) {
            onDispose {
                webViewInstance?.apply {
                    stopLoading()
                    destroy()
                }
                webViewInstance = null
            }
        }

        Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0E16))) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = activeUrl,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = Color(0xFF38BDF8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Edit",
                    fontSize = 10.sp,
                    color = Color(0xFFCBD5E1),
                    modifier = Modifier.clickable {
                        activeUrl = ""
                    }
                )
                IconButton(
                    onClick = { webViewInstance?.reload() },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(Icons.Filled.Refresh, "Reload stream", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
            if (progress in 1..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = Color(0xFF38BDF8)
                )
            }
            if (loadError != null) {
                Surface(color = Color(0xFF7F1D1D), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = loadError.orEmpty(),
                        color = Color.White,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.loadsImagesAutomatically = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(false)
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                                if (newProgress == 100) loadError = null
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                loadError = null
                                val targetUri = request?.url ?: return false
                                val scheme = targetUri.scheme?.lowercase(Locale.ROOT)
                                if (scheme == "http" || scheme == "https") {
                                    return false
                                }
                                return try {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, targetUri))
                                    true
                                } catch (_: Exception) {
                                    true
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    loadError = error?.description?.toString() ?: "Failed to load stream"
                                }
                            }

                            override fun onReceivedHttpError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                errorResponse: WebResourceResponse?
                            ) {
                                if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                                    loadError = "HTTP ${errorResponse?.statusCode} ${errorResponse?.reasonPhrase ?: ""}".trim()
                                }
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                handler?.cancel()
                                loadError = "TLS certificate error (${error?.primaryError ?: "untrusted"})"
                            }
                        }
                        loadUrl(activeUrl)
                        webViewInstance = this
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    } else {
        var endpointInput by remember(device.id) { mutableStateOf(device.remoteUrl.trim()) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B12))
                .pointerInput(bridgeState) {
                    detectTapGestures { offset ->
                        if (bridgeState is BridgeConnectionState.Connected && size.width > 0 && size.height > 0) {
                            onTapNormalized(offset.x / size.width, offset.y / size.height)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (bridgeFrame != null) {
                Image(
                    bitmap = bridgeFrame,
                    contentDescription = "Remote emulator video frame",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (bridgeState is BridgeConnectionState.Connected) Icons.Filled.Link else Icons.Filled.LinkOff,
                        contentDescription = null,
                        tint = if (bridgeState is BridgeConnectionState.Connected) Color(0xFF3DDC84) else Color(0xFF38BDF8),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = when (bridgeState) {
                            BridgeConnectionState.Disconnected -> "Remote Cloud Bridge"
                            BridgeConnectionState.Connecting -> "Connecting to stream..."
                            is BridgeConnectionState.Connected -> "Connected (${bridgeState.latencyMs ?: "--"} ms)\nWaiting for JPEG/PNG frames..."
                            is BridgeConnectionState.Error -> "Bridge Error: ${bridgeState.message}"
                        },
                        color = Color.White,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    OutlinedTextField(
                        value = endpointInput,
                        onValueChange = { endpointInput = it },
                        label = { Text("ws://, wss://, or https:// endpoint", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val trimmed = endpointInput.trim()
                            if (trimmed.isNotEmpty()) {
                                if (trimmed != device.remoteUrl.trim()) {
                                    onUpdateRemoteUrl(trimmed)
                                }
                                if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                                    onDisconnect()
                                    activeUrl = trimmed
                                } else {
                                    onConnect(trimmed)
                                }
                            }
                        }) {
                            Text("Connect", fontSize = 12.sp)
                        }
                        if (bridgeState is BridgeConnectionState.Connected) {
                            OutlinedButton(onClick = onDisconnect) {
                                Text("Disconnect", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHardwareBar(
    isPoweredOn: Boolean,
    onPowerToggle: () -> Unit,
    onReboot: () -> Unit,
    onRotate: () -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onScreenshot: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPowerToggle()
                },
                modifier = Modifier.testTag("hw_power_btn")
            ) {
                Icon(
                    Icons.Filled.PowerSettingsNew,
                    contentDescription = "Power",
                    tint = if (isPoweredOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onReboot()
                },
                modifier = Modifier.testTag("hw_reboot_btn")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reboot")
            }
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRotate()
                },
                modifier = Modifier.testTag("hw_rotate_btn")
            ) {
                Icon(Icons.Filled.ScreenRotation, contentDescription = "Rotate screen")
            }
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onVolumeDown()
                },
                modifier = Modifier.testTag("hw_vol_down_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = "Volume down")
            }
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onVolumeUp()
                },
                modifier = Modifier.testTag("hw_vol_up_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume up")
            }
            FilledTonalIconButton(
                onClick = onScreenshot,
                modifier = Modifier.testTag("hw_screenshot_btn")
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = "Screenshot")
            }
        }
    }
}

@Composable
private fun HardwareControlPanel(
    device: VirtualDevice,
    isPoweredOn: Boolean,
    isLandscape: Boolean,
    bridgeState: BridgeConnectionState,
    bridgeLogs: List<String>,
    showBridgeLogs: Boolean,
    onPowerToggle: () -> Unit,
    onReboot: () -> Unit,
    onRotate: () -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onScreenshot: () -> Unit,
    onSendBridgeKey: (String) -> Unit,
    onConnectBridge: (String) -> Unit,
    onDisconnectBridge: () -> Unit,
    onSendBridgeShell: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("HARDWARE DECK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("${device.presetEnum.displayName} • ${if (isLandscape) "Landscape" else "Portrait"}", style = MaterialTheme.typography.bodySmall)
                CompactHardwareBar(
                    isPoweredOn = isPoweredOn,
                    onPowerToggle = onPowerToggle,
                    onReboot = onReboot,
                    onRotate = onRotate,
                    onVolumeUp = onVolumeUp,
                    onVolumeDown = onVolumeDown,
                    onScreenshot = onScreenshot
                )
            }
        }

        if (device.modeEnum == EmulatorMode.REMOTE_BRIDGE || showBridgeLogs) {
            BridgeLogsCard(
                logs = bridgeLogs,
                onSendShell = onSendBridgeShell,
                onClear = {},
                modifier = Modifier.weight(1f)
            )
            if (bridgeState is BridgeConnectionState.Connected) {
                Button(onClick = { onSendBridgeKey("KEYCODE_HOME") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Send HOME Key")
                }
                OutlinedButton(onClick = onDisconnectBridge, modifier = Modifier.fillMaxWidth()) {
                    Text("Disconnect Bridge")
                }
            } else if (device.remoteUrl.startsWith("ws")) {
                Button(onClick = { onConnectBridge(device.remoteUrl) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Reconnect Stream")
                }
            }
        }
    }
}

@Composable
private fun BridgeLogsCard(
    logs: List<String>,
    onSendShell: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    var cmd by remember { mutableStateOf("") }
    Surface(
        color = Color(0xFF0A0E16),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(170.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("BRIDGE STREAM LOGS", style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8))
                Text(
                    "Clear",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.clickable(onClick = onClear)
                )
            }
            val logListState = rememberLazyListState()
            LaunchedEffect(logs.size) {
                if (logs.isNotEmpty()) {
                    logListState.animateScrollToItem(logs.lastIndex)
                }
            }
            LazyColumn(
                state = logListState,
                modifier = Modifier.weight(1f).padding(vertical = 4.dp)
            ) {
                items(logs) { line ->
                    Text(line, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = Color(0xFFCBD5E1))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = cmd,
                    onValueChange = { cmd = it },
                    placeholder = { Text("Shell command...", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (cmd.isNotBlank()) {
                        onSendShell(cmd)
                        cmd = ""
                    }
                }) {
                    Text("TX", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun EngineeringGridBackground() {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val step = 28.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
    }
}
