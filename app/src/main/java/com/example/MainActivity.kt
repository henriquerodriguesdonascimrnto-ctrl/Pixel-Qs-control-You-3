package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ThemeMode
import com.example.service.PixelNotificationListener
import com.example.system.PermissionHelper
import com.example.ui.AppViewModel
import com.example.ui.components.ControlCenterOverlayHost
import com.example.ui.components.ExpressiveSplashScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ExpressiveColorDatabase
import com.example.ui.theme.PixelQsTheme
import com.example.ui.theme.PixelQsThemeTokens

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()
    private var openSettingsRequest = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true) {
            openSettingsRequest.value = true
        }

        setContent {
            val prefs by viewModel.prefsState.collectAsState()
            val serviceRunning by viewModel.serviceRunning.collectAsState()
            val systemStatus by viewModel.systemStatus.collectAsState()
            val battery by viewModel.batteryState.collectAsState()
            val permissions by viewModel.permissions.collectAsState()
            val notifications by viewModel.notifications.collectAsState()
            val wallpaperAccessible by viewModel.wallpaperAccessible.collectAsState()
            val banner by viewModel.statusBanner.collectAsState()

            val palette = ExpressiveColorDatabase.getById(prefs.activePaletteId)
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val amoledLowBattery = prefs.pauseAtLowBatteryEnabled && battery.isLowAndNotCharging

            var showSplash by remember { mutableStateOf(true) }
            var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
            var showInAppPanel by remember { mutableStateOf(false) }
            val snackbarHostState = remember { SnackbarHostState() }

            // Hide native status bar while in-app Control Center is open; restore on close
            DisposableEffect(showInAppPanel) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (showInAppPanel) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
                onDispose {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
            }

            val openSettingsFlag by openSettingsRequest
            LaunchedEffect(openSettingsFlag) {
                if (openSettingsFlag) {
                    showSplash = false
                    currentScreen = AppScreen.SETTINGS
                    openSettingsRequest.value = false
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshAll()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(banner) {
                val message = banner ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(message)
                viewModel.clearBanner()
            }

            val photoPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    viewModel.extractFromSelectedImage(uri)
                }
            }

            val launchPhotoPicker = {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }

            PixelQsTheme(
                palette = palette,
                darkTheme = darkTheme,
                amoledLowBatteryMode = amoledLowBattery
            ) {
                val tokens = PixelQsThemeTokens.current
                val reducedMotion = PixelQsThemeTokens.reducedMotion

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.panelBackground)
                ) {
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(snap()) togetherWith fadeOut(snap())
                            } else {
                                fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(160, easing = FastOutSlowInEasing))
                            }
                        },
                        label = "screen_nav"
                    ) { screen ->
                        when (screen) {
                            AppScreen.HOME -> {
                                HomeScreen(
                                    prefs = prefs,
                                    serviceRunning = serviceRunning,
                                    battery = battery,
                                    permissions = permissions,
                                    wallpaperAccessible = wallpaperAccessible,
                                    onToggleService = { enabled ->
                                        viewModel.setServiceEnabled(enabled)
                                    },
                                    onOpenSettings = {
                                        currentScreen = AppScreen.SETTINGS
                                    },
                                    onOpenPreview = {
                                        viewModel.controller.dismissNativeShade()
                                        viewModel.refreshAll()
                                        showInAppPanel = true
                                    },
                                    onGrantOverlay = {
                                        PermissionHelper.openOverlaySettings(this@MainActivity)
                                    },
                                    onGrantWriteSettings = {
                                        PermissionHelper.openWriteSettings(this@MainActivity)
                                    },
                                    onGrantNotifications = {
                                        PermissionHelper.openNotificationListenerSettings(this@MainActivity)
                                    },
                                    onPickWallpaperImage = launchPhotoPicker,
                                    onGrantAccessibility = {
                                        PermissionHelper.openAccessibilitySettings(this@MainActivity)
                                    }
                                )
                            }

                            AppScreen.SETTINGS -> {
                                SettingsScreen(
                                    prefs = prefs,
                                    onBack = { currentScreen = AppScreen.HOME },
                                    onToggleDynamicWallpaper = {
                                        viewModel.setDynamicWallpaperEnabled(it)
                                    },
                                    onTogglePauseAtLowBattery = {
                                        viewModel.setPauseAtLowBatteryEnabled(it)
                                    },
                                    onChangeThemeMode = {
                                        viewModel.setThemeMode(it)
                                    },
                                    onChangeSplashDuration = {
                                        viewModel.setSplashDuration(it)
                                    },
                                    onSelectPalette = {
                                        viewModel.selectPaletteManually(it)
                                    },
                                    onChangeGestureHeight = {
                                        viewModel.setGestureHeightDp(it)
                                    },
                                    onChangeTriggerPosition = {
                                        viewModel.setTriggerPosition(it)
                                    },
                                    onRefreshWallpaperNow = {
                                        viewModel.extractWallpaperColors(
                                            ignoreBatteryRule = true,
                                            showToast = true
                                        )
                                    },
                                    onPickWallpaperImage = launchPhotoPicker
                                )
                            }
                        }
                    }

                    // Live in-app Control Center preview with status bar auto-hide & clickable notifications
                    AnimatedVisibility(
                        visible = showInAppPanel,
                        enter = if (reducedMotion) fadeIn(snap()) else slideInVertically(
                            initialOffsetY = { -it },
                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                        ) + fadeIn(tween(180)),
                        exit = if (reducedMotion) fadeOut(snap()) else slideOutVertically(
                            targetOffsetY = { -it },
                            animationSpec = tween(190, easing = FastOutSlowInEasing)
                        ) + fadeOut(tween(150))
                    ) {
                        BackHandler(enabled = showInAppPanel) {
                            showInAppPanel = false
                        }
                        ControlCenterOverlayHost(
                            systemStatus = systemStatus,
                            notifications = notifications,
                            tileLayout = prefs.tileLayout,
                            controller = viewModel.controller,
                            initialStage = 1,
                            onUpdateTileLayout = { updated ->
                                viewModel.updateTileLayout(updated)
                            },
                            onResetTileLayout = {
                                viewModel.resetTileLayout()
                            },
                            onOpenSettings = {
                                showInAppPanel = false
                                currentScreen = AppScreen.SETTINGS
                            },
                            onNotificationClick = { item ->
                                showInAppPanel = false
                                PixelNotificationListener.openNotification(this@MainActivity, item)
                            },
                            onDismissNotification = { key ->
                                PixelNotificationListener.instance?.dismissNotification(key)
                            },
                            onClearAllNotifications = {
                                PixelNotificationListener.instance?.clearAllNotifications()
                            },
                            onRequestNotificationAccess = {
                                PermissionHelper.openNotificationListenerSettings(this@MainActivity)
                            },
                            onClose = {
                                showInAppPanel = false
                            }
                        )
                    }

                    // Configurable M3 Expressive Splash Screen (default 5500ms / 5s)
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(snap()),
                        exit = fadeOut(
                            animationSpec = if (reducedMotion) snap() else tween(260, easing = FastOutSlowInEasing)
                        )
                    ) {
                        ExpressiveSplashScreen(
                            durationMs = prefs.splashDuration.durationMs,
                            onFinished = { showSplash = false }
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 20.dp, start = 16.dp, end = 16.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = tokens.surfaceCardElevated,
                            contentColor = tokens.textPrimary,
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_SETTINGS, false)) {
            openSettingsRequest.value = true
        }
    }

    private enum class AppScreen {
        HOME,
        SETTINGS
    }

    companion object {
        const val EXTRA_OPEN_SETTINGS = "extra_open_settings"
    }
}
