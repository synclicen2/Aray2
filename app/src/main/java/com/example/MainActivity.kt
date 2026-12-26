package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.hardware.usb.UsbManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SettingsInputComponent
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppDestination
import com.example.data.model.CaptureFlowState
import com.example.ui.MainViewModel
import com.example.ui.screens.BoothScreen
import com.example.ui.screens.ConnectionSettingsScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.AlphaAmber
import com.example.ui.theme.AlphaAmberMuted
import com.example.ui.theme.AlphaBoothTheme
import com.example.ui.theme.IvoryText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        handleUsbIntent(intent)

        setContent {
            AlphaBoothTheme {
                AlphaBoothRoot(
                    viewModel = viewModel,
                    onPrintRequest = { event ->
                        viewModel.dispatchAndroidPrint(this@MainActivity, event)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleUsbIntent(intent)
    }

    private fun handleUsbIntent(intent: Intent?) {
        if (intent?.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            viewModel.refreshUsb()
            viewModel.connectUsb(null)
        }
    }
}

private data class NavItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavItem(
        destination = AppDestination.BOOTH,
        labelRes = R.string.nav_booth,
        selectedIcon = Icons.Filled.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt,
        testTag = "nav_booth"
    ),
    NavItem(
        destination = AppDestination.TEMPLATES,
        labelRes = R.string.nav_templates,
        selectedIcon = Icons.Filled.Style,
        unselectedIcon = Icons.Outlined.Style,
        testTag = "nav_templates"
    ),
    NavItem(
        destination = AppDestination.GALLERY,
        labelRes = R.string.nav_gallery,
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        testTag = "nav_gallery"
    ),
    NavItem(
        destination = AppDestination.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.SettingsInputComponent,
        unselectedIcon = Icons.Outlined.SettingsInputComponent,
        testTag = "nav_settings"
    )
)

@Composable
private fun AlphaBoothRoot(
    viewModel: MainViewModel,
    onPrintRequest: (com.example.ui.PrintRequestEvent) -> Unit
) {
    val destination by viewModel.currentDestination.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val liveFrame by viewModel.liveFrame.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val activeTemplate by viewModel.activeTemplate.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val captureFlow by viewModel.captureFlow.collectAsStateWithLifecycle()
    val sessionRawPaths by viewModel.sessionRawPaths.collectAsStateWithLifecycle()
    val flashAlpha by viewModel.flashAlpha.collectAsStateWithLifecycle()
    val usbDevices by viewModel.usbDevices.collectAsStateWithLifecycle()
    val diagnosticLogs by viewModel.diagnosticLogs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.printEvents.collect { event ->
            onPrintRequest(event)
        }
    }

    // Back navigation from secondary tabs back to Booth
    if (destination != AppDestination.BOOTH) {
        BackHandler {
            viewModel.navigateTo(AppDestination.BOOTH)
        }
    }

    val hideChromeForKiosk = destination == AppDestination.BOOTH && captureFlow !is CaptureFlowState.Idle

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val isExpanded = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (isExpanded || hideChromeForKiosk) 12.dp else 4.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = StudioSurfaceElevated,
                        contentColor = IvoryText,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            bottomBar = {
                if (!isExpanded && !hideChromeForKiosk) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = destination == item.destination
                            val label = stringResource(item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AlphaAmber,
                                    selectedTextColor = IvoryText,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted,
                                    indicatorColor = AlphaAmberMuted
                                ),
                                modifier = Modifier.testTag(item.testTag)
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
                if (isExpanded && !hideChromeForKiosk) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        navItems.forEach { item ->
                            val selected = destination == item.destination
                            val label = stringResource(item.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AlphaAmber,
                                    selectedTextColor = IvoryText,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted,
                                    indicatorColor = AlphaAmberMuted
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (destination) {
                        AppDestination.BOOTH -> {
                            BoothScreen(
                                connectionState = connectionState,
                                liveFrame = liveFrame,
                                settings = settings,
                                activeTemplate = activeTemplate,
                                captureFlow = captureFlow,
                                sessionRawPaths = sessionRawPaths,
                                flashAlpha = flashAlpha,
                                isExpanded = isExpanded,
                                onStartSession = viewModel::startBoothSession,
                                onCancelSession = viewModel::cancelCaptureSession,
                                onConnectUsb = { viewModel.connectUsb(null) },
                                onConnectWifi = { viewModel.connectWifi() },
                                onEnablePreviewMode = viewModel::enablePreviewStudioMode,
                                onToggleGrid = {
                                    viewModel.updateSettings { it.copy(showGridOverlay = !it.showGridOverlay) }
                                },
                                onToggleMirror = {
                                    viewModel.updateSettings { it.copy(mirrorLiveView = !it.mirrorLiveView) }
                                },
                                onToggleAutoPrint = {
                                    viewModel.updateSettings { it.copy(autoPrintEnabled = !it.autoPrintEnabled) }
                                },
                                onChangeCountdown = { sec ->
                                    viewModel.updateSettings { it.copy(countdownSeconds = sec) }
                                },
                                onOpenTemplates = { viewModel.navigateTo(AppDestination.TEMPLATES) },
                                onOpenSettings = { viewModel.navigateTo(AppDestination.SETTINGS) },
                                onRetryLiveView = viewModel::retryLiveView,
                                onPrintNow = { viewModel.printReviewNow() },
                                onCancelAutoPrint = viewModel::cancelAutoPrint,
                                onSaveReview = { path ->
                                    viewModel.savePathToGallery(path, "AlphaBooth_${System.currentTimeMillis()}")
                                },
                                onShareReview = { path, title -> viewModel.shareFile(path, title) },
                                onFinishReview = viewModel::finishReviewToIdle
                            )
                        }
                        AppDestination.TEMPLATES -> {
                            TemplatesScreen(
                                templates = templates,
                                activeTemplate = activeTemplate,
                                isExpanded = isExpanded,
                                onSelectTemplate = viewModel::selectTemplate,
                                onSaveTemplate = viewModel::saveTemplateCustomization,
                                onApplyAndGoToBooth = { updated ->
                                    viewModel.saveTemplateCustomization(updated)
                                    viewModel.selectTemplate(updated)
                                    viewModel.navigateTo(AppDestination.BOOTH)
                                }
                            )
                        }
                        AppDestination.GALLERY -> {
                            GalleryScreen(
                                sessions = sessions,
                                defaultCopies = settings.defaultCopies,
                                isExpanded = isExpanded,
                                onReprint = viewModel::reprintSession,
                                onSaveToGallery = viewModel::saveSessionToGallery,
                                onShare = { session ->
                                    viewModel.shareFile(session.composedPath, session.eventTitle)
                                },
                                onDelete = viewModel::deleteSession,
                                onGoToBooth = { viewModel.navigateTo(AppDestination.BOOTH) }
                            )
                        }
                        AppDestination.SETTINGS -> {
                            ConnectionSettingsScreen(
                                connectionState = connectionState,
                                settings = settings,
                                usbDevices = usbDevices,
                                diagnosticLogs = diagnosticLogs,
                                onRefreshUsb = viewModel::refreshUsb,
                                onConnectUsb = viewModel::connectUsb,
                                onConnectWifi = { host, port -> viewModel.connectWifi(host, port) },
                                onEnablePreviewMode = viewModel::enablePreviewStudioMode,
                                onDisconnect = viewModel::disconnectCamera,
                                onUpdateSettings = viewModel::updateSettings
                            )
                        }
                    }
                }
            }
        }
    }
}
