package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.CloudDroidRepository
import com.example.data.StudioPreferencesRepository
import com.example.ui.CloudDroidViewModel
import com.example.ui.DashboardScreen
import com.example.ui.EmulatorScreen
import com.example.ui.MacrosScreen
import com.example.ui.StudioSettingsScreen
import com.example.ui.UiState
import com.example.ui.theme.CloudDroidTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_DEVICES = "devices"
const val ROUTE_MACROS = "macros"
const val ROUTE_STUDIO = "studio"
const val ROUTE_EMULATOR = "emulator/{deviceId}"

private data class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }
        enableEdgeToEdge()
        setContent {
            AppContent()
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    remember(context) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        true
    }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Crossfade(
        targetState = currentUser?.uid,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "auth_workspace_crossfade"
    ) { uid ->
        if (uid == null) {
            CloudDroidTheme(darkTheme = true) {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            }
        } else {
            key(uid) {
                AuthenticatedWorkspace(
                    currentUserId = uid,
                    userEmail = currentUser?.email ?: ""
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CloudDroidViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CloudDroidViewModel(
                    repository = CloudDroidRepository(db),
                    prefsRepository = StudioPreferencesRepository(app.applicationContext),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val studioPrefs by viewModel.studioPrefs.collectAsStateWithLifecycle()
    val devicesState by viewModel.devicesState.collectAsStateWithLifecycle()
    val macrosState by viewModel.macrosState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopNav = currentRoute in setOf(ROUTE_DEVICES, ROUTE_MACROS, ROUTE_STUDIO)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val destinations = remember {
        listOf(
            TopDestination(
                route = ROUTE_DEVICES,
                labelRes = R.string.tab_devices,
                selectedIcon = Icons.Filled.Devices,
                unselectedIcon = Icons.Outlined.Devices,
                testTag = "nav_tab_devices"
            ),
            TopDestination(
                route = ROUTE_MACROS,
                labelRes = R.string.tab_macros,
                selectedIcon = Icons.Filled.Terminal,
                unselectedIcon = Icons.Outlined.Terminal,
                testTag = "nav_tab_macros"
            ),
            TopDestination(
                route = ROUTE_STUDIO,
                labelRes = R.string.tab_settings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_tab_studio"
            )
        )
    }

    CloudDroidTheme(darkTheme = studioPrefs.darkStudioTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    AnimatedVisibility(
                        visible = showTopNav && !useRail,
                        enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            navController.navigate(dest.route) {
                                                popUpTo(ROUTE_DEVICES) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AnimatedVisibility(
                        visible = showTopNav && useRail,
                        enter = expandHorizontally(tween(200)) + fadeIn(tween(180)),
                        exit = shrinkHorizontally(tween(180)) + fadeOut(tween(140))
                    ) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            navController.navigate(dest.route) {
                                                popUpTo(ROUTE_DEVICES) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DEVICES,
                        modifier = Modifier.weight(1f),
                        enterTransition = {
                            fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))
                        },
                        exitTransition = {
                            fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
                        },
                        popEnterTransition = {
                            fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing))
                        },
                        popExitTransition = {
                            fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
                        }
                    ) {
                        composable(ROUTE_DEVICES) {
                            DashboardScreen(
                                devicesState = devicesState,
                                userEmail = userEmail,
                                currentUserId = currentUserId,
                                onBootDevice = { device ->
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    navController.navigate("emulator/${device.id}")
                                },
                                onSaveDevice = { device -> viewModel.saveDevice(device) },
                                onQuickProvision = { preset, mode ->
                                    viewModel.provisionQuickPreset(preset, mode)
                                },
                                onDeleteDevice = { device -> viewModel.deleteDevice(device) }
                            )
                        }

                        composable(ROUTE_MACROS) {
                            MacrosScreen(
                                macrosState = macrosState,
                                currentUserId = currentUserId,
                                onSaveMacro = { viewModel.saveMacro(it) },
                                onDeleteMacro = { viewModel.deleteMacro(it) },
                                onLoadStarters = { viewModel.loadStarterMacros() }
                            )
                        }

                        composable(ROUTE_STUDIO) {
                            StudioSettingsScreen(
                                userEmail = userEmail,
                                studioPrefs = studioPrefs,
                                onToggleDarkTheme = { viewModel.setDarkStudioTheme(it) },
                                onToggleBezel = { viewModel.setShowHardwareBezel(it) },
                                onToggleGrid = { viewModel.setShowGridOverlay(it) },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }

                        composable(
                            route = ROUTE_EMULATOR,
                            arguments = listOf(navArgument("deviceId") { type = NavType.StringType }),
                            enterTransition = {
                                slideIntoContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(220))
                            },
                            exitTransition = {
                                fadeOut(animationSpec = tween(180))
                            },
                            popEnterTransition = {
                                fadeIn(animationSpec = tween(200))
                            },
                            popExitTransition = {
                                slideOutOfContainer(
                                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(180))
                            }
                        ) { entry ->
                            val deviceId = entry.arguments?.getString("deviceId").orEmpty()
                            val devices = (devicesState as? UiState.Success)?.data.orEmpty()
                            val device = devices.firstOrNull { it.id == deviceId }
                            val macros = (macrosState as? UiState.Success)?.data.orEmpty()
                            val notes = (notesState as? UiState.Success)?.data.orEmpty()

                            if (device == null) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            } else {
                                EmulatorScreen(
                                    device = device,
                                    macros = macros,
                                    notes = notes,
                                    studioPrefs = studioPrefs,
                                    onBack = { navController.popBackStack() },
                                    onUpdateDeviceState = { state, dark, wallpaper, url ->
                                        viewModel.updateDeviceRuntimeState(
                                            deviceId = device.id,
                                            lastState = state,
                                            darkMode = dark,
                                            wallpaperStyle = wallpaper,
                                            remoteUrl = url
                                        )
                                    },
                                    onSaveNote = { viewModel.saveNote(it) },
                                    onDeleteNote = { viewModel.deleteNote(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
