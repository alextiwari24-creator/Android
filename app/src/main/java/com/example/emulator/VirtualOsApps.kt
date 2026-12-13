package com.example.emulator

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.http.SslError
import android.os.Build
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.EmulatorNote
import com.example.data.ShellMacro
import com.example.data.VirtualDevice
import com.example.data.WallpaperStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class VirtualApp(
    val title: String,
    val packageName: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    HOME("Launcher", "com.clouddroid.launcher", Icons.Filled.Search, Color(0xFF3DDC84)),
    BROWSER("Browser", "com.clouddroid.browser", Icons.Filled.Language, Color(0xFF38BDF8)),
    TERMINAL("Terminal", "com.clouddroid.terminal", Icons.Filled.Terminal, Color(0xFF3DDC84)),
    FILES("Files", "com.clouddroid.files", Icons.Filled.Folder, Color(0xFFFBBF24)),
    NOTES("Notes", "com.clouddroid.notes", Icons.Filled.EditNote, Color(0xFFA78BFA)),
    CALCULATOR("Calculator", "com.clouddroid.calculator", Icons.Filled.Calculate, Color(0xFFFB7185)),
    SETTINGS("Settings", "com.clouddroid.settings", Icons.Filled.Settings, Color(0xFF94A3B8))
}

@Composable
fun VirtualHomeLauncher(
    device: VirtualDevice,
    onOpenApp: (VirtualApp) -> Unit,
    onSearchWeb: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    var dateText by remember { mutableStateOf(SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            val now = Date()
            timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            dateText = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
        }
    }

    val apps = remember {
        listOf(
            VirtualApp.BROWSER,
            VirtualApp.TERMINAL,
            VirtualApp.FILES,
            VirtualApp.NOTES,
            VirtualApp.CALCULATOR,
            VirtualApp.SETTINGS
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compactScreen = maxWidth < 220.dp || maxHeight < 420.dp
        VirtualWallpaperBackground(device.wallpaperEnum)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compactScreen) 10.dp else 16.dp, vertical = if (compactScreen) 10.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (compactScreen) 10.dp else 14.dp)
            ) {
                // Clock Widget
                Column(modifier = Modifier.padding(top = 4.dp, start = 4.dp)) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = if (compactScreen) 28.sp else 38.sp),
                        color = Color.White
                    )
                    Text(
                        text = "$dateText • Android ${device.androidVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                // Virtual Search Pill
                Surface(
                    color = Color(0xFF121926).copy(alpha = 0.85f),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = if (compactScreen) 7.dp else 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search web",
                            tint = Color(0xFF3DDC84),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                            cursorBrush = SolidColor(Color(0xFF3DDC84)),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (searchQuery.isNotBlank()) {
                                        onSearchWeb(searchQuery)
                                        searchQuery = ""
                                    }
                                }
                            ),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        "Search web or enter URL...",
                                        color = Color.White.copy(alpha = 0.5f),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // App Grid (2 rows of 3)
                Column(verticalArrangement = Arrangement.spacedBy(if (compactScreen) 8.dp else 14.dp)) {
                    apps.chunked(3).forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            rowApps.forEach { app ->
                                VirtualAppIconTile(
                                    app = app,
                                    compact = compactScreen,
                                    onClick = { onOpenApp(app) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Virtual Dock
            Surface(
                color = Color(0xFF0E1420).copy(alpha = 0.82f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = if (compactScreen) 7.dp else 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(
                        VirtualApp.BROWSER,
                        VirtualApp.TERMINAL,
                        VirtualApp.FILES,
                        VirtualApp.NOTES
                    ).forEach { dockApp ->
                        val dockHaptic = LocalHapticFeedback.current
                        val dockInteraction = remember { MutableInteractionSource() }
                        val dockPressed by dockInteraction.collectIsPressedAsState()
                        val dockScale by animateFloatAsState(
                            targetValue = if (dockPressed) 0.88f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessHigh),
                            label = "dock_scale"
                        )
                        Box(
                            modifier = Modifier
                                .size(if (compactScreen) 36.dp else 44.dp)
                                .scale(dockScale)
                                .clip(RoundedCornerShape(12.dp))
                                .background(dockApp.accentColor.copy(alpha = 0.18f))
                                .clickable(
                                    interactionSource = dockInteraction,
                                    indication = null,
                                    onClick = {
                                        dockHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenApp(dockApp)
                                    }
                                )
                                .testTag("virtual_dock_${dockApp.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = dockApp.icon,
                                contentDescription = dockApp.title,
                                tint = dockApp.accentColor,
                                modifier = Modifier.size(if (compactScreen) 18.dp else 22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualAppIconTile(
    app: VirtualApp,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "app_tile_scale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(pressScale)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(vertical = 4.dp)
            .testTag("virtual_app_${app.name.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 40.dp else 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            app.accentColor.copy(alpha = 0.28f),
                            Color(0xFF182235)
                        )
                    )
                )
                .border(1.dp, app.accentColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = app.icon,
                contentDescription = app.title,
                tint = app.accentColor,
                modifier = Modifier.size(if (compact) 20.dp else 24.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = app.title,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = if (compact) 10.sp else 11.sp),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VirtualWallpaperBackground(style: WallpaperStyle) {
    Crossfade(
        targetState = style,
        animationSpec = tween(260),
        label = "wallpaper_crossfade"
    ) { activeStyle ->
        when (activeStyle) {
            WallpaperStyle.AURORA -> {
                Image(
                    painter = painterResource(id = R.drawable.img_virtual_wallpaper),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            WallpaperStyle.OBSIDIAN -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF0A0F1A), Color(0xFF151E2E))))
                )
            }
            WallpaperStyle.EMERALD_GRID -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.radialGradient(listOf(Color(0xFF0E3D2B), Color(0xFF080D15))))
                )
            }
            WallpaperStyle.CYBER_BLUE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF0A2540), Color(0xFF090D16))))
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VirtualBrowserApp(
    initialUrl: String,
    darkMode: Boolean
) {
    var urlInput by remember(initialUrl) { mutableStateOf(initialUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val surfaceBg = if (darkMode) Color(0xFF0F1522) else Color(0xFFF8FAFC)
    val textColor = if (darkMode) Color.White else Color(0xFF0F172A)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { webViewRef?.goBack() },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = textColor, modifier = Modifier.size(16.dp))
            }
            Surface(
                color = if (darkMode) Color(0xFF1C2638) else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                BasicTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = textColor, fontSize = 11.5.sp, fontFamily = JetBrainsMonoFontFamily),
                    cursorBrush = SolidColor(Color(0xFF38BDF8)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            val formatted = formatBrowserUrl(urlInput)
                            urlInput = formatted
                            webViewRef?.loadUrl(formatted)
                        }
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
            IconButton(
                onClick = { webViewRef?.reload() },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.Filled.Refresh, "Reload", tint = textColor, modifier = Modifier.size(16.dp))
            }
        }

        // Quick bookmarks
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "GitHub" to "https://github.com",
                "Android Docs" to "https://developer.android.com",
                "Example.com" to "https://example.com",
                "Wikipedia" to "https://en.m.wikipedia.org"
            ).forEach { (label, link) ->
                Surface(
                    color = Color(0xFF38BDF8).copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable {
                        urlInput = link
                        webViewRef?.loadUrl(link)
                    }
                ) {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        val animatedProgress by animateFloatAsState(
            targetValue = progress / 100f,
            animationSpec = tween(160),
            label = "browser_progress"
        )
        AnimatedVisibility(
            visible = progress in 1..99,
            enter = expandVertically() + fadeIn(tween(120)),
            exit = shrinkVertically() + fadeOut(tween(150))
        ) {
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = Color(0xFF38BDF8)
            )
        }

        AnimatedVisibility(visible = loadError != null) {
            Surface(
                color = Color(0xFF7F1D1D),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = loadError.orEmpty(),
                        color = Color.White,
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Retry",
                        color = Color(0xFF93C5FD),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .clickable {
                                loadError = null
                                webViewRef?.reload()
                            }
                    )
                }
            }
        }

        DisposableEffect(Unit) {
            onDispose {
                webViewRef?.apply {
                    stopLoading()
                    destroy()
                }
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

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            loadError = null
                            if (url != null) urlInput = url
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame == true) {
                                loadError = error?.description?.toString() ?: "Failed to load page"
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

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (url != null) urlInput = url
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                            if (newProgress == 100) loadError = null
                        }
                    }
                    loadUrl(formatBrowserUrl(initialUrl))
                    webViewRef = this
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}

private fun formatBrowserUrl(raw: String): String {
    val trimmed = raw.trim()
    return when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
        else -> "https://duckduckgo.com/?q=${android.net.Uri.encode(trimmed)}"
    }
}

@Immutable
private data class TerminalLine(val id: Long, val text: String)

@Composable
fun VirtualTerminalApp(
    device: VirtualDevice,
    macros: List<ShellMacro>,
    onNavigateApp: (VirtualApp) -> Unit,
    onScreencapRequested: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sdRoot = remember(device.id) { VirtualFileManager.getDeviceSdRoot(context, device.id) }
    var nextLineId by remember { mutableLongStateOf(4L) }
    val lines = remember {
        mutableStateListOf(
            TerminalLine(1L, "CloudDroid ADB Shell v2.4 (${device.name})"),
            TerminalLine(2L, "Target: Android ${device.androidVersion} (API ${device.apiLevel}) • ${device.screenWidth}x${device.screenHeight}"),
            TerminalLine(3L, "Type 'help' for commands or tap a synced macro below.")
        )
    }
    var commandInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    fun appendLine(text: String) {
        lines.add(TerminalLine(nextLineId++, text))
    }

    fun runCommand(cmd: String) {
        val trimmed = cmd.trim()
        if (trimmed.isEmpty()) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        appendLine("$ $trimmed")
        scope.launch {
            val res = VirtualShellExecutor.execute(trimmed, device, sdRoot)
            if (res.clearConsole) {
                lines.clear()
            } else if (res.output.isNotEmpty()) {
                res.output.lines().forEach { appendLine(it) }
            }
            res.launchApp?.let(onNavigateApp)
            if (res.requestScreencap) onScreencapRequested()
            if (lines.isNotEmpty()) {
                listState.animateScrollToItem(lines.lastIndex)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B11))
            .padding(10.dp)
    ) {
        // Quick macro chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val quickCmds = if (macros.isNotEmpty()) {
                macros.map { it.title to it.command }
            } else {
                listOf(
                    "help" to "help",
                    "getprop" to "getprop",
                    "uname -a" to "uname -a",
                    "wm size" to "wm size",
                    "ls" to "ls"
                )
            }
            quickCmds.forEach { (label, cmd) ->
                Surface(
                    color = Color(0xFF142820),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .border(1.dp, Color(0xFF3DDC84).copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { runCommand(cmd) }
                ) {
                    Text(
                        text = label,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = Color(0xFF3DDC84),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(lines, key = { it.id }) { line ->
                Text(
                    text = line.text,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = if (line.text.startsWith("$ ")) Color(0xFF38BDF8) else Color(0xFFD1FAE5)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            color = Color(0xFF111827),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF1F2937), RoundedCornerShape(10.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$ ",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = Color(0xFF3DDC84)
                )
                BasicTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = Color.White
                    ),
                    cursorBrush = SolidColor(Color(0xFF3DDC84)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            val toRun = commandInput
                            commandInput = ""
                            runCommand(toRun)
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val toRun = commandInput
                        commandInput = ""
                        runCommand(toRun)
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Execute command",
                        tint = Color(0xFF3DDC84),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VirtualFilesApp(
    device: VirtualDevice
) {
    val context = LocalContext.current
    val sdRoot = remember(device.id) { VirtualFileManager.getDeviceSdRoot(context, device.id) }
    var currentDir by remember(sdRoot) { mutableStateOf(sdRoot) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    val entries = remember(currentDir, refreshTrigger) { VirtualFileManager.listEntries(currentDir) }
    var previewFile by remember { mutableStateOf<File?>(null) }
    var showNewFileDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1420))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (currentDir != sdRoot) {
                    IconButton(
                        onClick = { currentDir = currentDir.parentFile ?: sdRoot },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Up", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    text = "/sdcard" + currentDir.path.removePrefix(sdRoot.path),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = Color(0xFFFBBF24),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row {
                IconButton(onClick = { showNewFileDialog = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Filled.CreateNewFolder, "New file", tint = Color(0xFF3DDC84), modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = { refreshTrigger++ }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Filled.Refresh, "Refresh", tint = Color.White, modifier = Modifier.size(17.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Crossfade(targetState = entries.isEmpty(), animationSpec = tween(180), label = "files_empty_fade") { isEmpty ->
            if (isEmpty) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Folder is empty", color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(entries, key = { it.file.absolutePath }) { entry ->
                        Surface(
                            color = Color(0xFF172030),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .clickable {
                                    if (entry.isDirectory) currentDir = entry.file
                                    else previewFile = entry.file
                                }
                        ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when {
                                    entry.isDirectory -> Icons.Filled.Folder
                                    entry.name.endsWith(".png", true) -> Icons.Filled.Image
                                    else -> Icons.Filled.Description
                                },
                                contentDescription = entry.name,
                                tint = if (entry.isDirectory) Color(0xFFFBBF24) else Color(0xFF38BDF8),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (entry.isDirectory) "Directory" else "${entry.sizeBytes} bytes",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp
                                )
                            }
                            if (!entry.isDirectory && entry.name.endsWith(".png", true)) {
                                IconButton(
                                    onClick = {
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            entry.file
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Screenshot"))
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Filled.Share, "Share", tint = Color(0xFF3DDC84), modifier = Modifier.size(16.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    entry.file.deleteRecursively()
                                    refreshTrigger++
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.Delete, "Delete", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    }

    previewFile?.let { file ->
        AlertDialog(
            onDismissRequest = { previewFile = null },
            title = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                if (file.name.endsWith(".png", true)) {
                    val bmp = remember(file.absolutePath) { BitmapFactory.decodeFile(file.absolutePath) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = file.name,
                            modifier = Modifier.fillMaxWidth().height(260.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text("Unable to decode image.")
                    }
                } else {
                    Text(
                        text = file.readText().take(3000),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewFile = null }) { Text("Close") }
            }
        )
    }

    if (showNewFileDialog) {
        var fileName by remember { mutableStateOf("note.txt") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("Create Virtual File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text("Filename") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Content") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val safeName = fileName.trim().replace("/", "_")
                        if (safeName.isNotEmpty()) {
                            File(currentDir, safeName).writeText(body)
                            refreshTrigger++
                        }
                        showNewFileDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun VirtualNotesApp(
    device: VirtualDevice,
    notes: List<EmulatorNote>,
    onSaveNote: (EmulatorNote) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var editingNote by remember { mutableStateOf<EmulatorNote?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101322))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Cloud Notes", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            IconButton(
                onClick = {
                    editingNote = EmulatorNote(deviceName = device.name)
                },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.NoteAdd, "New Note", tint = Color(0xFFA78BFA), modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Crossfade(targetState = notes.isEmpty(), animationSpec = tween(180), label = "notes_empty_fade") { isEmpty ->
            if (isEmpty) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No synced notes yet.\nTap + to write a cloud note.",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(notes, key = { it.id }) { note ->
                        Surface(
                            color = Color(0xFF191F36),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .clickable { editingNote = note }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(note.title, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                    if (note.content.isNotBlank()) {
                                        Text(
                                            note.content,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteNote(note.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Filled.Delete, "Delete", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingNote?.let { target ->
        var title by remember(target.id) { mutableStateOf(target.title) }
        var content by remember(target.id) { mutableStateOf(target.content) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text(if (target.id.isBlank()) "New Cloud Note" else "Edit Cloud Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(80) },
                        label = { Text("Title") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it.take(2000) },
                        label = { Text("Content") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveNote(
                            target.copy(
                                title = title.trim(),
                                content = content,
                                deviceName = device.name
                            )
                        )
                        editingNote = null
                    }
                ) { Text("Sync") }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun VirtualCalculatorApp() {
    var display by remember { mutableStateOf("0") }
    var accumulator by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetOnNextDigit by remember { mutableStateOf(false) }

    fun applyOp(a: Double, b: Double, op: String): Double = when (op) {
        "+" -> a + b
        "-" -> a - b
        "×" -> a * b
        "÷" -> if (b != 0.0) a / b else Double.NaN
        else -> b
    }

    fun onKey(key: String) {
        when (key) {
            "C" -> {
                display = "0"
                accumulator = null
                pendingOp = null
                resetOnNextDigit = false
            }
            "⌫" -> {
                display = if (display.length <= 1) "0" else display.dropLast(1)
            }
            "+", "-", "×", "÷" -> {
                val cur = display.toDoubleOrNull() ?: 0.0
                if (accumulator != null && pendingOp != null && !resetOnNextDigit) {
                    val res = applyOp(accumulator!!, cur, pendingOp!!)
                    accumulator = res
                    display = if (res % 1.0 == 0.0 && res.isFinite()) res.toLong().toString() else "%.4f".format(res).trimEnd('0').trimEnd('.')
                } else {
                    accumulator = cur
                }
                pendingOp = key
                resetOnNextDigit = true
            }
            "=" -> {
                val cur = display.toDoubleOrNull() ?: 0.0
                if (accumulator != null && pendingOp != null) {
                    val res = applyOp(accumulator!!, cur, pendingOp!!)
                    display = if (res.isNaN()) "Error" else if (res % 1.0 == 0.0 && res.isFinite()) res.toLong().toString() else "%.4f".format(res).trimEnd('0').trimEnd('.')
                    accumulator = null
                    pendingOp = null
                    resetOnNextDigit = true
                }
            }
            "." -> {
                if (resetOnNextDigit) {
                    display = "0."
                    resetOnNextDigit = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            else -> {
                if (resetOnNextDigit || display == "0" || display == "Error") {
                    display = key
                    resetOnNextDigit = false
                } else if (display.length < 12) {
                    display += key
                }
            }
        }
    }

    val rows = listOf(
        listOf("C", "⌫", "÷", "×"),
        listOf("7", "8", "9", "-"),
        listOf("4", "5", "6", "+"),
        listOf("1", "2", "3", "="),
        listOf("0", ".")
    )

    val calcHaptic = LocalHapticFeedback.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0F17))
    ) {
        val compact = maxHeight < 340.dp || maxWidth < 220.dp
        val spacing = if (compact) 4.dp else 8.dp
        val buttonHeight = if (compact) 30.dp else 46.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (compact) 8.dp else 12.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                text = display,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (compact) 22.sp else 30.sp,
                color = Color.White,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                    .padding(horizontal = 8.dp, vertical = if (compact) 6.dp else 14.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing)
                    ) {
                        row.forEach { label ->
                            val isOp = label in listOf("+", "-", "×", "÷", "=")
                            val isClear = label in listOf("C", "⌫")
                            val keyInteraction = remember { MutableInteractionSource() }
                            val pressed by keyInteraction.collectIsPressedAsState()
                            val keyScale by animateFloatAsState(
                                targetValue = if (pressed) 0.93f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessHigh),
                                label = "calc_key_scale"
                            )
                            Button(
                                onClick = {
                                    calcHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKey(label)
                                },
                                interactionSource = keyInteraction,
                                modifier = Modifier
                                    .weight(if (label == "0") 2f else 1f)
                                    .height(buttonHeight)
                                    .scale(keyScale),
                                contentPadding = PaddingValues(0.dp),
                                shape = RoundedCornerShape(if (compact) 10.dp else 14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        label == "=" -> Color(0xFF3DDC84)
                                        isOp -> Color(0xFF1D4ED8)
                                        isClear -> Color(0xFF334155)
                                        else -> Color(0xFF1A2436)
                                    },
                                    contentColor = if (label == "=") Color(0xFF042114) else Color.White
                                )
                            ) {
                                Text(
                                    label,
                                    fontSize = if (compact) 13.sp else 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VirtualSettingsApp(
    device: VirtualDevice,
    onToggleDarkMode: (Boolean) -> Unit,
    onChangeWallpaper: (WallpaperStyle) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1420))
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Virtual Device Settings", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)

        Surface(color = Color(0xFF172030), shape = RoundedCornerShape(12.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Hardware Profile", color = Color(0xFF3DDC84), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                SpecLine("Model", device.presetEnum.displayName)
                SpecLine("OS", "Android ${device.androidVersion} (API ${device.apiLevel})")
                SpecLine("Display", "${device.screenWidth} × ${device.screenHeight}")
                SpecLine("Memory / Disk", "${device.ramGb} GB RAM / ${device.storageGb} GB")
                SpecLine("Host ABI", Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a")
            }
        }

        Surface(color = Color(0xFF172030), shape = RoundedCornerShape(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Virtual Dark Mode", color = Color.White, fontSize = 12.5.sp)
                    Text("Applies to virtual system apps", color = Color(0xFF94A3B8), fontSize = 10.5.sp)
                }
                Switch(checked = device.darkMode, onCheckedChange = onToggleDarkMode)
            }
        }

        Surface(color = Color(0xFF172030), shape = RoundedCornerShape(12.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Launcher Wallpaper", color = Color.White, fontSize = 12.5.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WallpaperStyle.entries.forEach { style ->
                        FilterChip(
                            selected = device.wallpaperEnum == style,
                            onClick = { onChangeWallpaper(style) },
                            label = { Text(style.label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFF94A3B8), fontSize = 11.sp)
        Text(value, color = Color.White, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
    }
}
