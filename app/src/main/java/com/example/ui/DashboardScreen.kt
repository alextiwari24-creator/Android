package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DeviceLifecycleState
import com.example.data.EmulatorMode
import com.example.data.ModelPreset
import com.example.data.VirtualDevice
import com.example.data.WallpaperStyle
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    devicesState: UiState<List<VirtualDevice>>,
    userEmail: String,
    currentUserId: String,
    onBootDevice: (VirtualDevice) -> Unit,
    onSaveDevice: (VirtualDevice) -> Unit,
    onQuickProvision: (ModelPreset, EmulatorMode) -> Unit,
    onDeleteDevice: (VirtualDevice) -> Unit
) {
    var editingDevice by remember { mutableStateOf<VirtualDevice?>(null) }
    var deviceToDelete by remember { mutableStateOf<VirtualDevice?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingDevice = VirtualDevice(userId = currentUserId) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("provision_device_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.provision_device))
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .align(Alignment.TopCenter)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CloudDroid Fleet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = userEmail.ifBlank { "Cloud Synced Workspace" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "SYNCED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                val stateStage = when (devicesState) {
                    UiState.Loading -> 0
                    is UiState.Error -> 1
                    is UiState.Success -> 2
                }
                Crossfade(
                    targetState = stateStage,
                    animationSpec = tween(220),
                    label = "dashboard_state_fade"
                ) { stage ->
                    when (stage) {
                        0 -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        1 -> {
                            val errMsg = (devicesState as? UiState.Error)?.message.orEmpty()
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Text(
                                        text = errMsg,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            }
                        }
                        else -> {
                            val devices = (devicesState as? UiState.Success)?.data.orEmpty()
                            LazyColumn(
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = 96.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item(key = "quick_strip") {
                                    QuickLaunchPresetStrip(
                                        onQuickProvision = onQuickProvision,
                                        modifier = Modifier.animateItem()
                                    )
                                }

                                if (devices.isEmpty()) {
                                    item(key = "empty_card") {
                                        EmptyDevicesCard(
                                            onProvisionClick = {
                                                editingDevice = VirtualDevice(userId = currentUserId)
                                            },
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                } else {
                                    item(key = "stats_row") {
                                        FleetStatsRow(
                                            devices = devices,
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                    items(devices, key = { it.id }) { device ->
                                        VirtualDeviceCard(
                                            device = device,
                                            onBoot = { onBootDevice(device) },
                                            onEdit = { editingDevice = device },
                                            onDelete = { deviceToDelete = device },
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingDevice?.let { target ->
        DeviceEditorSheet(
            initial = target,
            onDismiss = { editingDevice = null },
            onConfirm = { updated ->
                onSaveDevice(updated)
                editingDevice = null
            }
        )
    }

    deviceToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { deviceToDelete = null },
            title = { Text("Delete Virtual Device?") },
            text = { Text("Remove \"${target.name}\" from your cloud fleet? Local virtual storage files will remain until cleared.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDevice(target)
                        deviceToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deviceToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun QuickLaunchPresetStrip(
    onQuickProvision: (ModelPreset, EmulatorMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "QUICK PROVISION",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PresetQuickChip(
                title = "Pixel 9 Pro",
                subtitle = "Android 15 • Sandbox",
                onClick = { onQuickProvision(ModelPreset.PIXEL_9_PRO, EmulatorMode.LOCAL_SANDBOX) },
                testTag = "quick_preset_pixel"
            )
            PresetQuickChip(
                title = "Galaxy S24 Ultra",
                subtitle = "Android 14 • 12GB",
                onClick = { onQuickProvision(ModelPreset.GALAXY_S24_ULTRA, EmulatorMode.LOCAL_SANDBOX) },
                testTag = "quick_preset_galaxy"
            )
            PresetQuickChip(
                title = "Tablet Pro",
                subtitle = "Landscape • 1600×2560",
                onClick = { onQuickProvision(ModelPreset.TABLET_PRO, EmulatorMode.LOCAL_SANDBOX) },
                testTag = "quick_preset_tablet"
            )
            PresetQuickChip(
                title = "Remote Bridge",
                subtitle = "WebSocket / WebView",
                onClick = { onQuickProvision(ModelPreset.PIXEL_9_PRO, EmulatorMode.REMOTE_BRIDGE) },
                testTag = "quick_preset_bridge"
            )
        }
    }
}

@Composable
private fun PresetQuickChip(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "preset_chip_scale"
    )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .scale(scale)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FleetStatsRow(
    devices: List<VirtualDevice>,
    modifier: Modifier = Modifier
) {
    val sandboxCount = devices.count { it.modeEnum == EmulatorMode.LOCAL_SANDBOX }
    val bridgeCount = devices.count { it.modeEnum == EmulatorMode.REMOTE_BRIDGE }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatMiniCard("TOTAL VMs", devices.size, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        StatMiniCard("SANDBOX", sandboxCount, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
        StatMiniCard("BRIDGES", bridgeCount, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
    }
}

@Composable
private fun StatMiniCard(label: String, count: Int, accent: Color, modifier: Modifier = Modifier) {
    val animatedCount by animateIntAsState(
        targetValue = count,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "stat_count"
    )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
            Text(animatedCount.toString(), style = MaterialTheme.typography.headlineSmall, color = accent)
        }
    }
}

@Composable
private fun EmptyDevicesCard(
    onProvisionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_cloud_hero),
                    contentDescription = "No virtual devices",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC0A0E16))))
                )
            }
            Text(
                text = stringResource(R.string.empty_devices_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.empty_devices_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onProvisionClick,
                modifier = Modifier.fillMaxWidth().testTag("empty_provision_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Custom Virtual Device")
            }
        }
    }
}

@Composable
private fun VirtualDeviceCard(
    device: VirtualDevice,
    onBoot: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBridge = device.modeEnum == EmulatorMode.REMOTE_BRIDGE
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("device_card_${device.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isBridge) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isBridge -> Icons.Filled.CloudQueue
                            device.presetEnum.isTablet -> Icons.Filled.TabletAndroid
                            else -> Icons.Filled.PhoneAndroid
                        },
                        contentDescription = device.presetEnum.displayName,
                        tint = if (isBridge) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when (device.stateEnum) {
                                        DeviceLifecycleState.RUNNING -> MaterialTheme.colorScheme.primary
                                        DeviceLifecycleState.PAUSED -> MaterialTheme.colorScheme.tertiary
                                        DeviceLifecycleState.STOPPED -> MaterialTheme.colorScheme.outline
                                    }
                                )
                        )
                    }
                    Text(
                        text = "${device.presetEnum.displayName} • Android ${device.androidVersion} (API ${device.apiLevel})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_device_${device.id}")) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit device")
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_device_${device.id}")) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete device", tint = MaterialTheme.colorScheme.error)
                }
            }

            // Spec Badges
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpecBadge(device.modeEnum.label)
                SpecBadge("${device.screenWidth}×${device.screenHeight}")
                SpecBadge("${device.ramGb} GB RAM")
                SpecBadge("${device.storageGb} GB Disk")
            }

            if (isBridge && device.remoteUrl.isNotBlank()) {
                Text(
                    text = device.remoteUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onBoot,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("boot_device_${device.id}"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBridge) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    contentColor = if (isBridge) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isBridge) "Connect & Launch Stream" else "Boot Virtual Device",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SpecBadge(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceEditorSheet(
    initial: VirtualDevice,
    onDismiss: () -> Unit,
    onConfirm: (VirtualDevice) -> Unit
) {
    var name by remember { mutableStateOf(initial.name.ifBlank { "Pixel 9 Pro Cloud" }) }
    var preset by remember { mutableStateOf(initial.presetEnum) }
    var mode by remember { mutableStateOf(initial.modeEnum) }
    var remoteUrl by remember { mutableStateOf(initial.remoteUrl) }
    var apiLevel by remember { mutableFloatStateOf(initial.apiLevel.toFloat().coerceIn(30f, 36f)) }
    var ramGb by remember { mutableIntStateOf(initial.ramGb.toInt().coerceIn(2, 32)) }
    var wallpaper by remember { mutableStateOf(initial.wallpaperEnum) }
    var darkMode by remember { mutableStateOf(initial.darkMode) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initial.id.isBlank()) "Provision Virtual Device" else "Configure Virtual Device",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(50) },
                label = { Text("Device Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("device_name_input")
            )

            Text("Execution Mode", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EmulatorMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = { mode = m },
                        label = { Text(m.label) }
                    )
                }
            }

            if (mode == EmulatorMode.REMOTE_BRIDGE) {
                OutlinedTextField(
                    value = remoteUrl,
                    onValueChange = { remoteUrl = it.take(500) },
                    label = { Text("Remote Stream URL (ws://, wss://, or https://)") },
                    placeholder = { Text("wss://emulator.example.com/stream") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("remote_url_input")
                )
            }

            Text("Hardware Form Factor", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModelPreset.entries.forEach { p ->
                    FilterChip(
                        selected = preset == p,
                        onClick = {
                            preset = p
                            ramGb = p.defaultRamGb
                        },
                        label = { Text(p.displayName) }
                    )
                }
            }

            val roundedApi = apiLevel.roundToInt()
            val androidVer = when (roundedApi) {
                36 -> "16"
                35 -> "15"
                34 -> "14"
                33 -> "13"
                32 -> "12L"
                31 -> "12"
                else -> "11"
            }
            Column {
                Text("Android $androidVer (API $roundedApi)", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = apiLevel,
                    onValueChange = { apiLevel = it },
                    valueRange = 30f..36f,
                    steps = 5
                )
            }

            Text("Allocated RAM", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4, 8, 12, 16).forEach { gb ->
                    FilterChip(
                        selected = ramGb == gb,
                        onClick = { ramGb = gb },
                        label = { Text("${gb} GB") }
                    )
                }
            }

            Text("Wallpaper Theme", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WallpaperStyle.entries.forEach { w ->
                    FilterChip(
                        selected = wallpaper == w,
                        onClick = { wallpaper = w },
                        label = { Text(w.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Virtual Dark Mode", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = darkMode, onCheckedChange = { darkMode = it })
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onConfirm(
                            initial.copy(
                                name = name.trim(),
                                modelPreset = preset.name,
                                apiLevel = roundedApi.toLong(),
                                androidVersion = androidVer,
                                screenWidth = preset.defaultWidth.toLong(),
                                screenHeight = preset.defaultHeight.toLong(),
                                ramGb = ramGb.toLong(),
                                storageGb = preset.defaultStorageGb.toLong(),
                                mode = mode.name,
                                remoteUrl = remoteUrl.trim(),
                                wallpaperStyle = wallpaper.name,
                                darkMode = darkMode
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("save_device_button")
                ) {
                    Text(if (initial.id.isBlank()) "Provision" else "Save")
                }
            }
        }
    }
}
