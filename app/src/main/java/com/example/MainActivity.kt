package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AnimationSpeed
import com.example.data.AppLanguage
import com.example.data.BackupManager
import com.example.data.LocaleHelper
import com.example.data.ThemeMode
import com.example.service.PixelNotificationListener
import com.example.system.PermissionHelper
import com.example.ui.AppViewModel
import com.example.ui.components.ControlCenterOverlayHost
import com.example.ui.components.ExpressiveFloatingToolbar
import com.example.ui.components.ExpressiveSplashScreen
import com.example.ui.components.FloatingTab
import com.example.ui.components.openAndroidSystemSettings
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageOnboardingScreen
import com.example.ui.screens.NameWelcomeScreen
import com.example.ui.screens.PermissionsRequiredScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ExpressiveColorDatabase
import com.example.ui.theme.PixelQsTheme
import com.example.ui.theme.PixelQsThemeTokens

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()
    private var openSettingsRequest = mutableStateOf(false)

    override fun attachBaseContext(newBase: Context) {
        val savedLanguage = runCatching {
            val prefs = newBase.getSharedPreferences("pixel_qs_control_prefs", Context.MODE_PRIVATE)
            val ordinal = prefs.getInt("app_language", AppLanguage.SYSTEM.ordinal)
                .coerceIn(0, AppLanguage.entries.lastIndex)
            AppLanguage.entries[ordinal]
        }.getOrDefault(AppLanguage.SYSTEM)
        super.attachBaseContext(LocaleHelper.wrapContext(newBase, savedLanguage))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true) {
            openSettingsRequest.value = true
        }

        setContent {
            val prefs by viewModel.prefsState.collectAsState()
            val serviceRunning by viewModel.serviceRunning.collectAsState()
            val usingA11yOverlay by viewModel.usingAccessibilityOverlay.collectAsState()
            val systemStatus by viewModel.systemStatus.collectAsState()
            val permissions by viewModel.permissions.collectAsState()
            val notifications by viewModel.notifications.collectAsState()
            val mediaState by viewModel.mediaState.collectAsState()
            val bannerRes by viewModel.statusBannerRes.collectAsState()

            val localizedContext = remember(prefs.appLanguage) {
                LocaleHelper.wrapContext(this@MainActivity, prefs.appLanguage)
            }

            val palette = ExpressiveColorDatabase.getById(prefs.activePaletteId)
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            var showSplash by remember { mutableStateOf(true) }
            var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
            var showInAppPanel by remember { mutableStateOf(false) }
            val snackbarHostState = remember { SnackbarHostState() }

            // Hide status bar & bottom navigation/gesture bar while in-app Control Center preview is open
            DisposableEffect(showInAppPanel) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (showInAppPanel) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(
                        WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
                    )
                } else {
                    controller.show(
                        WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
                    )
                }
                onDispose {
                    controller.show(
                        WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars()
                    )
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

            LaunchedEffect(bannerRes, localizedContext) {
                val resId = bannerRes ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(localizedContext.getString(resId))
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

            val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (!granted) {
                    viewModel.postBanner(R.string.msg_bt_perm_needed)
                }
            }

            val requestBluetoothPermission: () -> Unit = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                }
            }

            val exportBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    viewModel.exportBackup(uri)
                }
            }

            val importBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.importBackup(uri)
                }
            }

            CompositionLocalProvider(LocalContext provides localizedContext) {
                key(prefs.appLanguage) {
                    PixelQsTheme(
                        palette = palette,
                        darkTheme = darkTheme,
                        amoledDeepBlack = prefs.amoledDeepBlack
                    ) {
                        val tokens = PixelQsThemeTokens.current

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(tokens.panelBackground)
                        ) {
                            if (prefs.isFirstLaunch && !showSplash) {
                                LanguageOnboardingScreen(
                                    initialSelection = prefs.appLanguage,
                                    onConfirm = { chosen ->
                                        viewModel.completeFirstLaunchLanguage(chosen)
                                    }
                                )
                            } else if (!prefs.hasCompletedNameOnboarding && !showSplash) {
                                val keyboardController = LocalSoftwareKeyboardController.current
                                val focusManager = LocalFocusManager.current
                                NameWelcomeScreen(
                                    initialName = prefs.userName,
                                    onContinue = { chosenName ->
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        viewModel.completeNameOnboarding(chosenName)
                                    }
                                )
                            } else if (!permissions.allRequiredGranted && !showSplash) {
                                PermissionsRequiredScreen(
                                    permissions = permissions,
                                    onGrantOverlay = {
                                        PermissionHelper.openOverlaySettings(this@MainActivity)
                                    },
                                    onGrantWriteSettings = {
                                        PermissionHelper.openWriteSettings(this@MainActivity)
                                    },
                                    onGrantNotifications = {
                                        PermissionHelper.openNotificationListenerSettings(this@MainActivity)
                                    },
                                    onGrantAccessibility = {
                                        PermissionHelper.openAccessibilitySettings(this@MainActivity)
                                    }
                                )
                            } else {
                                AnimatedContent(
                                    targetState = currentScreen,
                                    transitionSpec = {
                                        fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                                            fadeOut(tween(160, easing = FastOutSlowInEasing))
                                    },
                                    label = "screen_nav"
                                ) { screen ->
                                    when (screen) {
                                        AppScreen.HOME -> {
                                            HomeScreen(
                                                prefs = prefs,
                                                serviceRunning = serviceRunning,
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
                                                onToggleAmoledDeepBlack = {
                                                    viewModel.setAmoledDeepBlack(it)
                                                },
                                                onToggleHolidayDecorations = {
                                                    viewModel.setHolidayDecorationsEnabled(it)
                                                },
                                                onToggleBlockSystemShade = {
                                                    viewModel.setBlockSystemShade(it)
                                                },
                                                onChangeLanguage = {
                                                    viewModel.setAppLanguage(it)
                                                },
                                                onChangeThemeMode = {
                                                    viewModel.setThemeMode(it)
                                                },
                                                onSelectPalette = {
                                                    viewModel.selectPaletteManually(it)
                                                },
                                                onChangeTriggerPosition = {
                                                    viewModel.setTriggerPosition(it)
                                                },
                                                onChangeTriggerHeight = {
                                                    viewModel.setTriggerHeightDp(it)
                                                },
                                                onToggleShowTriggerGuide = {
                                                    viewModel.setShowTriggerGuide(it)
                                                },
                                                onChangeTileHeight = {
                                                    viewModel.setTileHeightDp(it)
                                                },
                                                onChangeBrightnessHeight = {
                                                    viewModel.setBrightnessHeightDp(it)
                                                },
                                                onChangePanelOpacity = {
                                                    viewModel.setPanelOpacity(it)
                                                },
                                                onResetPanelOpacity = {
                                                    viewModel.resetPanelOpacity()
                                                },
                                                onChangeTileExpandStrength = {
                                                    viewModel.setTileExpandStrength(it)
                                                },
                                                onResetTileExpandStrength = {
                                                    viewModel.resetTileExpandStrength()
                                                },
                                                onChangeAnimationSpeed = {
                                                    viewModel.setAnimationSpeed(it)
                                                },
                                                onResetDimensions = {
                                                    viewModel.resetDimensions()
                                                },
                                                onResetAllSettings = {
                                                    viewModel.resetAllSettings()
                                                },
                                                onExportBackup = {
                                                    exportBackupLauncher.launch(BackupManager.SUGGESTED_FILENAME)
                                                },
                                                onImportBackup = {
                                                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                                },
                                                onRefreshWallpaperNow = {
                                                    viewModel.extractWallpaperColors(showToast = true)
                                                },
                                                onPickWallpaperImage = launchPhotoPicker,
                                                usingAccessibilityOverlay = usingA11yOverlay
                                            )
                                        }
                                    }
                                }

                                // M3 Expressive Floating Pill Toolbar (Home & Settings)
                                if (!showSplash && !showInAppPanel) {
                                    ExpressiveFloatingToolbar(
                                        selectedTab = if (currentScreen == AppScreen.HOME) FloatingTab.HOME else FloatingTab.SETTINGS,
                                        onSelectTab = { tab ->
                                            currentScreen = when (tab) {
                                                FloatingTab.HOME -> AppScreen.HOME
                                                FloatingTab.SETTINGS -> AppScreen.SETTINGS
                                            }
                                        },
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    )
                                }
                            }

                            // Live in-app Control Center preview (GPU slide/fade respecting animation speed)
                            val previewEnterSpec = when (prefs.animationSpeed) {
                                AnimationSpeed.STANDARD -> tween<androidx.compose.ui.unit.IntOffset>(160, easing = FastOutSlowInEasing)
                                AnimationSpeed.FAST -> tween(90, easing = FastOutSlowInEasing)
                                AnimationSpeed.DISABLED -> snap()
                            }
                            val previewExitSpec = when (prefs.animationSpeed) {
                                AnimationSpeed.STANDARD -> tween<androidx.compose.ui.unit.IntOffset>(140, easing = FastOutSlowInEasing)
                                AnimationSpeed.FAST -> tween(80, easing = FastOutSlowInEasing)
                                AnimationSpeed.DISABLED -> snap()
                            }
                            val previewFadeSpec = when (prefs.animationSpeed) {
                                AnimationSpeed.STANDARD -> tween<Float>(160, easing = FastOutSlowInEasing)
                                AnimationSpeed.FAST -> tween(90, easing = FastOutSlowInEasing)
                                AnimationSpeed.DISABLED -> snap()
                            }
                            AnimatedVisibility(
                                visible = showInAppPanel,
                                enter = slideInVertically(
                                    initialOffsetY = { -it },
                                    animationSpec = previewEnterSpec
                                ) + fadeIn(previewFadeSpec),
                                exit = slideOutVertically(
                                    targetOffsetY = { -it },
                                    animationSpec = previewExitSpec
                                ) + fadeOut(previewFadeSpec)
                            ) {
                                BackHandler(enabled = showInAppPanel) {
                                    showInAppPanel = false
                                }
                                ControlCenterOverlayHost(
                                    systemStatus = systemStatus,
                                    notifications = notifications,
                                    mediaState = mediaState,
                                    tileLayout = prefs.tileLayout,
                                    controller = viewModel.controller,
                                    initialStage = 1,
                                    isPanelVisible = showInAppPanel,
                                    tileHeightDp = prefs.tileHeightDp,
                                    brightnessHeightDp = prefs.brightnessHeightDp,
                                    panelOpacity = prefs.panelOpacity,
                                    tileExpandStrength = prefs.tileExpandStrength,
                                    animationSpeed = prefs.animationSpeed,
                                    onRequestBluetoothPermission = requestBluetoothPermission,
                                    onUpdateTileLayout = { updated ->
                                        viewModel.updateTileLayout(updated)
                                    },
                                    onResetTileLayout = {
                                        viewModel.resetTileLayout()
                                    },
                                    onOpenSettings = {
                                        showInAppPanel = false
                                        openAndroidSystemSettings(this@MainActivity)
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

                            // Fixed 5-second M3 Expressive Splash Screen showing "v4.0"
                            AnimatedVisibility(
                                visible = showSplash,
                                enter = fadeIn(snap()),
                                exit = fadeOut(
                                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                                )
                            ) {
                                ExpressiveSplashScreen(
                                    holidayDecorationsEnabled = prefs.holidayDecorationsEnabled,
                                    onFinished = { showSplash = false }
                                )
                            }

                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 94.dp, start = 16.dp, end = 16.dp)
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
