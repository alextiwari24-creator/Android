package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.auth.AuthScreen
import com.example.data.DeviceLifecycleState
import com.example.data.EmulatorMode
import com.example.data.EmulatorNote
import com.example.data.ModelPreset
import com.example.data.ShellMacro
import com.example.data.StudioPreferences
import com.example.data.VirtualDevice
import com.example.data.WallpaperStyle
import com.example.ui.DashboardScreen
import com.example.ui.EmulatorScreen
import com.example.ui.MacrosScreen
import com.example.ui.StudioSettingsScreen
import com.example.ui.UiState
import com.example.ui.theme.CloudDroidTheme
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class CloudDroidUiSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mainActivity_launchesWithoutCrashing() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(controller.get())
    }

    @Test
    fun authScreen_rendersSignInButton() {
        composeRule.setContent {
            CloudDroidTheme(darkTheme = true) {
                AuthScreen(onAuthSuccess = {})
            }
        }
        composeRule.onNodeWithTag("google_sign_in_button")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun dashboardScreen_rendersDevicesAndQuickPresets() {
        val sampleDevice = VirtualDevice(
            id = "dev_1",
            userId = "user_1",
            name = "Pixel 9 Pro Cloud",
            modelPreset = ModelPreset.PIXEL_9_PRO.name,
            mode = EmulatorMode.LOCAL_SANDBOX.name,
            lastState = DeviceLifecycleState.STOPPED.name
        )
        composeRule.setContent {
            CloudDroidTheme(darkTheme = true) {
                DashboardScreen(
                    devicesState = UiState.Success(listOf(sampleDevice)),
                    userEmail = "tester@example.com",
                    currentUserId = "user_1",
                    onBootDevice = {},
                    onSaveDevice = {},
                    onQuickProvision = { _, _ -> },
                    onDeleteDevice = {}
                )
            }
        }
        composeRule.onNodeWithTag("quick_preset_pixel").assertIsDisplayed()
        composeRule.onNodeWithTag("device_card_dev_1").assertIsDisplayed()
        composeRule.onNodeWithTag("boot_device_dev_1").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun emulatorScreen_bootsAndSwitchesVirtualApps() {
        val sampleDevice = VirtualDevice(
            id = "dev_1",
            userId = "user_1",
            name = "Pixel 9 Pro Cloud",
            modelPreset = ModelPreset.PIXEL_9_PRO.name,
            mode = EmulatorMode.LOCAL_SANDBOX.name,
            wallpaperStyle = WallpaperStyle.AURORA.name,
            lastState = DeviceLifecycleState.RUNNING.name
        )
        composeRule.setContent {
            CloudDroidTheme(darkTheme = true) {
                EmulatorScreen(
                    device = sampleDevice,
                    macros = listOf(ShellMacro(id = "m1", userId = "user_1", title = "Props", command = "getprop")),
                    notes = listOf(EmulatorNote(id = "n1", userId = "user_1", title = "Log", content = "OK")),
                    studioPrefs = StudioPreferences(),
                    onBack = {},
                    onUpdateDeviceState = { _, _, _, _ -> },
                    onSaveNote = {},
                    onDeleteNote = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(1500L)
        composeRule.onNodeWithTag("virtual_app_terminal").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("virtual_nav_home").performClick()
        composeRule.onNodeWithTag("virtual_app_calculator").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("virtual_nav_home").performClick()
        composeRule.onNodeWithTag("virtual_app_files").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("virtual_nav_home").performClick()
        composeRule.onNodeWithTag("virtual_app_notes").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("virtual_nav_home").performClick()
        composeRule.onNodeWithTag("virtual_app_settings").performScrollTo().assertIsDisplayed().performClick()
    }

    @Test
    fun macrosAndStudioScreens_renderCleanly() {
        composeRule.setContent {
            CloudDroidTheme(darkTheme = true) {
                MacrosScreen(
                    macrosState = UiState.Success(emptyList()),
                    currentUserId = "user_1",
                    onSaveMacro = {},
                    onDeleteMacro = {},
                    onLoadStarters = {}
                )
            }
        }
        composeRule.onNodeWithTag("load_starter_macros_button").assertIsDisplayed()
    }

    @Test
    fun studioSettingsScreen_rendersSignOutButton() {
        composeRule.setContent {
            CloudDroidTheme(darkTheme = true) {
                StudioSettingsScreen(
                    userEmail = "tester@example.com",
                    studioPrefs = StudioPreferences(),
                    onToggleDarkTheme = {},
                    onToggleBezel = {},
                    onToggleGrid = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.onNodeWithTag("sign_out_button").performScrollTo().assertIsDisplayed()
    }
}
