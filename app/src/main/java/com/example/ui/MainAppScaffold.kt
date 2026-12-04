package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppUpdateDownloadState
import com.example.data.AppUpdateInfo
import com.example.data.AppUpdateManager
import com.example.data.ProduceCatalogSuggester
import com.example.data.SyncStatus
import com.example.model.BarcodeLookupResult
import com.example.model.PresetThemeId
import com.example.model.Product
import com.example.model.UiState
import com.example.ui.components.AppUpdatePromptDialog
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.CurrencyMigrationReviewDialog
import com.example.ui.components.seasonal.SeasonalHeaderIcon
import com.example.ui.components.seasonal.SeasonalTopBarOverlay
import com.example.ui.components.seasonal.supportsSeasonalExperience
import com.example.ui.components.LogoutConfirmationDialog
import com.example.ui.components.ProductDraft
import com.example.ui.components.ProductEditorBottomSheet
import com.example.ui.components.ProductImageOrigin
import com.example.ui.components.QuickProductsBottomSheet
import com.example.ui.components.SyncAndUpdateStatusDialog
import com.example.ui.components.ThermalReceiptDialog
import com.example.ui.components.nandePressScale
import com.example.ui.screens.AuditLogScreen
import com.example.ui.screens.BalanceScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PosScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartAlertsScreen
import com.example.ui.screens.SuppliersScreen
import com.example.ui.theme.LocalNandeAppearance
import com.example.ui.theme.LocalPosPerformanceMode
import com.example.viewmodel.StoreViewModel
import kotlinx.coroutines.launch

const val ROUTE_POS = "pos"
const val ROUTE_INVENTORY = "inventory"
const val ROUTE_BALANCE = "balance"
const val ROUTE_CUSTOMERS = "customers"
const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_SUPPLIERS = "suppliers"
const val ROUTE_ALERTS = "alerts"
const val ROUTE_AUDIT = "audit"
const val ROUTE_SETTINGS = "settings"

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private enum class ScanOrigin {
    POS, INVENTORY, EDITOR
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    viewModel: StoreViewModel,
    username: String,
    appLockEnabled: Boolean = false,
    isCloudLinked: Boolean = false,
    onConnectCloudAccount: () -> Unit = {},
    onDisconnectCloudAccount: () -> Unit = {},
    onChangePassword: suspend (String, String) -> Result<Unit> = { _, _ -> Result.success(Unit) },
    onSetAppLockPin: suspend (String?) -> Unit = {},
    onLogout: () -> Unit
) {
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val allTransactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.filteredTransactionsState.collectAsStateWithLifecycle()
    val balanceSummary by viewModel.balanceSummary.collectAsStateWithLifecycle()
    val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
    val customDateRange by viewModel.customDateRange.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val suppliersState by viewModel.suppliersState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val customCategories by viewModel.customCategoriesState.collectAsStateWithLifecycle()
    val customQuickTemplates by viewModel.customQuickTemplatesState.collectAsStateWithLifecycle()
    val smartAlerts by viewModel.smartAlertsState.collectAsStateWithLifecycle()
    val dashboardMetrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val isLookingUpBarcode by viewModel.isLookingUpBarcode.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val lastReceiptText by viewModel.lastReceiptText.collectAsStateWithLifecycle()
    val activeReceipt by viewModel.activeReceipt.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val connectedDevices by viewModel.connectedDevices.collectAsStateWithLifecycle()
    val isDeviceUnlinked by viewModel.isDeviceUnlinked.collectAsStateWithLifecycle()
    val appUpdateInfo by viewModel.appUpdateInfo.collectAsStateWithLifecycle()
    val lastUpdateCheckMillis by viewModel.lastUpdateCheckMillis.collectAsStateWithLifecycle()
    val legacyCurrencyCandidates by viewModel.legacyCurrencyCandidates.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route

    var showScanner by rememberSaveable { mutableStateOf(false) }
    var scanOriginName by rememberSaveable { mutableStateOf(ScanOrigin.POS.name) }
    val scanOrigin = runCatching { ScanOrigin.valueOf(scanOriginName) }.getOrDefault(ScanOrigin.POS)
    var editorDraft by rememberSaveable(stateSaver = ProductDraft.NullableSaver) {
        mutableStateOf<ProductDraft?>(null)
    }
    var editorPreferredProductId by rememberSaveable { mutableStateOf<String?>(null) }
    var showQuickCreator by remember { mutableStateOf(false) }
    var pendingDraftBeforeScan by rememberSaveable(stateSaver = ProductDraft.NullableSaver) {
        mutableStateOf<ProductDraft?>(null)
    }
    var weightPromptProduct by remember { mutableStateOf<Product?>(null) }
    var showHubSheet by remember { mutableStateOf(false) }
    var showHubLogoutConfirm by remember { mutableStateOf(false) }
    var showSyncDialog by remember { mutableStateOf(false) }
    var showCurrencyReviewDialog by remember { mutableStateOf(false) }
    var dismissedCurrencyBanner by remember { mutableStateOf(false) }
    var showAppUpdateDialog by remember { mutableStateOf(false) }
    var dismissedUpdateCode by remember { mutableStateOf<Int?>(null) }
    var updateDownloadState by remember { mutableStateOf<AppUpdateDownloadState>(AppUpdateDownloadState.Idle) }
    val appearance = LocalNandeAppearance.current

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedbackMessage, showScanner) {
        val msg = feedbackMessage
        if (!msg.isNullOrBlank() && !showScanner) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    fun openExternalUpdateUrl(url: String) {
        val safeUrl = url.trim()
        if (safeUrl.startsWith("https://", ignoreCase = true)) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
            }
        }
    }

    fun startInAppUpdate(info: AppUpdateInfo) {
        openExternalUpdateUrl(info.downloadUrl)
    }

    LaunchedEffect(appUpdateInfo) {
        val info = appUpdateInfo
        if (
            info != null &&
            info.hasUpdate &&
            (info.mandatoryUpdate || info.latestVersionCode != dismissedUpdateCode)
        ) {
            showAppUpdateDialog = true
        }
    }

    DisposableEffect(lifecycleOwner, updateDownloadState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val awaiting = updateDownloadState as? AppUpdateDownloadState.NeedsInstallPermission
                if (awaiting != null && AppUpdateManager.canInstallPackages(context)) {
                    updateDownloadState = AppUpdateDownloadState.ReadyToInstall(awaiting.apkFile)
                    AppUpdateManager.launchApkInstaller(context, awaiting.apkFile)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navItems = remember {
        listOf(
            NavTabItem(ROUTE_POS, "Vender", Icons.Rounded.PointOfSale, Icons.Outlined.PointOfSale, "nav_pos"),
            NavTabItem(ROUTE_INVENTORY, "Inventario", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "nav_inventory"),
            NavTabItem(ROUTE_BALANCE, "Balance", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_balance"),
            NavTabItem(ROUTE_CUSTOMERS, "Fiados", Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_customers")
        )
    }

    val isSecondaryRoute = currentRoute in setOf(
        ROUTE_DASHBOARD,
        ROUTE_SUPPLIERS,
        ROUTE_ALERTS,
        ROUTE_AUDIT,
        ROUTE_SETTINGS
    )

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToSecondary(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                val showTopSeasonalOverlay = appearance.areSeasonalEffectsEnabledForTheme &&
                    appearance.activePresetId.supportsSeasonalExperience()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .clipToBounds()
                ) {
                    if (showTopSeasonalOverlay) {
                        SeasonalTopBarOverlay(
                            presetId = appearance.activePresetId,
                            animate = appearance.shouldAnimateSeasonalMotion,
                            intensity = appearance.effectIntensity,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        navigationIcon = {
                            if (isSecondaryRoute) {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.testTag("top_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Volver"
                                    )
                                }
                            }
                        },
                        title = {
                            val headerTitle = when (currentRoute) {
                                ROUTE_DASHBOARD -> "Inicio"
                                ROUTE_SUPPLIERS -> "Proveedores y Compras"
                                ROUTE_ALERTS -> "Alertas Inteligentes"
                                ROUTE_AUDIT -> "Historial y Auditoría"
                                ROUTE_SETTINGS -> "Configuración"
                                else -> settings.storeName
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = if (!isSecondaryRoute) {
                                    Modifier.clickable { navigateToSecondary(ROUTE_DASHBOARD) }
                                } else {
                                    Modifier
                                }
                            ) {
                                if (!isSecondaryRoute) {
                                    if (!settings.storeLogoUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = settings.storeLogoUri,
                                            contentDescription = settings.storeName,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(width = 48.dp, height = 38.dp)
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_nande_mercadito_logo),
                                            contentDescription = settings.storeName,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(width = 52.dp, height = 40.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = headerTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (appearance.shouldShowHeaderIcon) {
                                            AnimatedContent(
                                                targetState = appearance.activePresetId,
                                                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                                                label = "seasonal_header_icon_transition"
                                            ) { targetPreset ->
                                                SeasonalHeaderIcon(
                                                    presetId = targetPreset,
                                                    animated = appearance.shouldAnimateSeasonalMotion,
                                                    sizeDp = 17.dp
                                                )
                                            }
                                        }
                                    }
                                    if (!isSecondaryRoute) {
                                        Text(
                                            text = settings.storeSubtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        },
                    actions = {
                        IconButton(
                            onClick = { navigateToSecondary(ROUTE_DASHBOARD) },
                            modifier = Modifier.testTag("top_dashboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "Inicio / Panel principal",
                                tint = if (currentRoute == ROUTE_DASHBOARD) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        IconButton(
                            onClick = { navigateToSecondary(ROUTE_ALERTS) },
                            modifier = Modifier.testTag("top_alerts_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (smartAlerts.isNotEmpty()) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        ) {
                                            Text(
                                                text = if (smartAlerts.size > 99) "99+" else "${smartAlerts.size}"
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Alertas del negocio",
                                    tint = if (currentRoute == ROUTE_ALERTS) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        IconButton(
                            onClick = { showHubSheet = true },
                            modifier = Modifier.testTag("account_button")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_daisy_avatar),
                                contentDescription = "Menú y perfil de $username",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            )
                        }

                        // Modern Settings Gear Button located next to profile avatar
                        val isSettingsActive = currentRoute == ROUTE_SETTINGS
                        Surface(
                            onClick = { navigateToSecondary(ROUTE_SETTINGS) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSettingsActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSettingsActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                }
                            ),
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .minimumInteractiveComponentSize()
                                .nandePressScale()
                                .testTag("top_settings_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Abrir configuración",
                                    tint = if (isSettingsActive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = appearance.navBackgroundColor,
                        tonalElevation = 4.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = if (appearance.showNavLabels) {
                                    { Text(item.label) }
                                } else null,
                                alwaysShowLabel = appearance.showNavLabels,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = appearance.navSelectionColor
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
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = appearance.navBackgroundColor,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(0.1f))
                        navItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = if (appearance.showNavLabels) {
                                    { Text(item.label) }
                                } else null,
                                alwaysShowLabel = appearance.showNavLabels,
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    LiveSyncStatusStrip(
                        syncStatus = syncStatus,
                        isCloudLinked = isCloudLinked,
                        deviceCount = connectedDevices.size,
                        updateAvailableName = appUpdateInfo?.takeIf { it.hasUpdate }?.latestVersionName,
                        showLegacyCurrencyAlert = !settings.currencyMigrationReviewed &&
                            legacyCurrencyCandidates.isNotEmpty() &&
                            !dismissedCurrencyBanner,
                        legacyCount = legacyCurrencyCandidates.size,
                        onOpenSyncDialog = { showSyncDialog = true },
                        onOpenCurrencyReview = { showCurrencyReviewDialog = true },
                        onDismissCurrencyBanner = { dismissedCurrencyBanner = true }
                    )

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_POS,
                    enterTransition = {
                        if (appearance.reduceAnimations) {
                            EnterTransition.None
                        } else {
                            fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 10 }
                        }
                    },
                    exitTransition = {
                        if (appearance.reduceAnimations) {
                            ExitTransition.None
                        } else {
                            fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { -it / 12 }
                        }
                    },
                    popEnterTransition = {
                        if (appearance.reduceAnimations) {
                            EnterTransition.None
                        } else {
                            fadeIn(tween(220)) + slideInHorizontally(tween(240)) { -it / 10 }
                        }
                    },
                    popExitTransition = {
                        if (appearance.reduceAnimations) {
                            ExitTransition.None
                        } else {
                            fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { it / 10 }
                        }
                    },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                    composable(ROUTE_POS) {
                        CompositionLocalProvider(LocalPosPerformanceMode provides true) {
                            PosScreen(
                            productsState = productsState,
                            customersState = customersState,
                            customCategories = customCategories,
                            transactionsState = allTransactionsState,
                            favoriteProductIds = settings.favoriteProductIds,
                            cartItems = cartItems,
                            isBusy = isBusy,
                            lastReceiptText = if (activeReceipt == null) lastReceiptText else null,
                            savedPrinterAddress = settings.savedPrinterAddress,
                            savedPrinterName = settings.savedPrinterName,
                            enabledPaymentMethods = settings.enabledPaymentMethods,
                            allowDiscounts = settings.allowDiscounts,
                            maxDiscountPercent = settings.maxDiscountPercent,
                            onToggleFavoriteProduct = { productId -> viewModel.toggleFavoriteProduct(productId) },
                            onSavePrinter = { addr, name -> viewModel.savePrinter(addr, name) },
                            onShowMessage = { msg -> viewModel.showMessage(msg) },
                            onOpenScanner = {
                                scanOriginName = ScanOrigin.POS.name
                                showScanner = true
                            },
                            onOpenAddProduct = {
                                val nextDraft = ProductDraft(minStock = settings.defaultMinStock.toString())
                                editorPreferredProductId = nextDraft.pendingProductId
                                editorDraft = nextDraft
                            },
                            onSetCartQuantity = { product, qty ->
                                viewModel.addOrUpdateCartItem(product, qty)
                            },
                            onIncrementUnit = { product ->
                                viewModel.incrementUnitInCart(product)
                            },
                            onDecrementUnit = { product ->
                                viewModel.decrementUnitInCart(product)
                            },
                            onSetCartQuantityByKey = { key, qty ->
                                viewModel.setCartQuantityByKey(key, qty)
                            },
                            onIncrementCartKey = { key ->
                                viewModel.incrementCartKey(key)
                            },
                            onDecrementCartKey = { key ->
                                viewModel.decrementCartKey(key)
                            },
                            onRemoveFromCartKey = { key ->
                                viewModel.removeFromCartKey(key)
                            },
                            onAddPresentationToCart = { product, presentation, qty ->
                                viewModel.addPresentationToCart(product, presentation, qty)
                            },
                            onReturnSale = { tx ->
                                viewModel.returnSale(tx)
                            },
                            onReprintReceipt = { tx ->
                                viewModel.openReceiptForTransaction(tx)
                            },
                            onClearCart = { viewModel.clearCart() },
                            onCheckout = { method, customer, discount, onDone ->
                                viewModel.checkoutCart(
                                    paymentMethod = method,
                                    customer = customer,
                                    discountAmount = discount,
                                    onSuccess = onDone
                                )
                            },
                            onCheckoutWithCash = { method, customer, discount, cashReceived, onDone ->
                                viewModel.checkoutCart(
                                    paymentMethod = method,
                                    customer = customer,
                                    discountAmount = discount,
                                    cashReceived = cashReceived,
                                    onSuccess = onDone
                                )
                            },
                            onCreateQuickCustomer = { name, phone, onCreated ->
                                viewModel.saveCustomer(
                                    existingId = null,
                                    name = name,
                                    phone = phone,
                                    onSaved = onCreated
                                )
                            },
                            onDismissReceipt = { viewModel.clearReceipt() },
                            weightPromptProduct = weightPromptProduct,
                            onSetWeightPromptProduct = { weightPromptProduct = it },
                            onSubmitBarcodeQuery = { code, onClear ->
                                viewModel.handlePosBarcode(code)
                                onClear()
                            }
                        )
                        }
                    }

                    composable(ROUTE_INVENTORY) {
                        InventoryScreen(
                            productsState = productsState,
                            customCategories = customCategories,
                            expiryAlertDays = settings.expiryAlertDays,
                            transactionsState = allTransactionsState,
                            auditLogsState = auditLogsState,
                            favoriteProductIds = settings.favoriteProductIds,
                            onToggleFavoriteProduct = { productId -> viewModel.toggleFavoriteProduct(productId) },
                            onOpenScanner = {
                                scanOriginName = ScanOrigin.INVENTORY.name
                                showScanner = true
                            },
                            onOpenAddProduct = {
                                editorDraft = ProductDraft(minStock = settings.defaultMinStock.toString())
                            },
                            onOpenQuickCreate = {
                                showQuickCreator = true
                            },
                            onEditProduct = { product ->
                                editorDraft = ProductDraft.fromProduct(product)
                            },
                            onDuplicateProduct = { product ->
                                viewModel.duplicateProduct(product)
                            },
                            onAdjustStock = { product, delta ->
                                viewModel.adjustProductStock(product, delta)
                            },
                            onDeleteProduct = { productId ->
                                viewModel.deleteProduct(productId)
                            },
                            onCreateCustomCategory = { name, iconKey ->
                                viewModel.saveCustomCategory(name, iconKey)
                            }
                        )
                    }

                    composable(ROUTE_BALANCE) {
                        BalanceScreen(
                            transactionsState = transactionsState,
                            allTransactionsState = allTransactionsState,
                            summary = balanceSummary,
                            selectedPeriod = selectedPeriod,
                            customDateRange = customDateRange,
                            isBusy = isBusy,
                            onSelectPeriod = { viewModel.setBalancePeriod(it) },
                            onSelectCustomDateRange = { s, e -> viewModel.setCustomDateRange(s, e) },
                            onRecordExpense = { amount, desc, method, onDone ->
                                viewModel.recordExpense(amount, desc, method, onDone)
                            },
                            onReturnSale = { tx ->
                                viewModel.returnSale(tx)
                            },
                            onInspectReceipt = { tx ->
                                viewModel.openReceiptForTransaction(tx)
                            },
                            onDeleteTransaction = { txId ->
                                viewModel.deleteTransaction(txId)
                            }
                        )
                    }

                    composable(ROUTE_CUSTOMERS) {
                        CustomersScreen(
                            customersState = customersState,
                            transactionsState = allTransactionsState,
                            isBusy = isBusy,
                            onSaveCustomer = { existingId, name, phone, documentId, initialDebt, onDone ->
                                viewModel.saveCustomer(
                                    existingId = existingId,
                                    name = name,
                                    phone = phone,
                                    initialDebt = initialDebt,
                                    documentId = documentId
                                ) {
                                    onDone()
                                }
                            },
                            onRecordPayment = { customer, amount, method, onDone ->
                                viewModel.recordDebtPayment(customer, amount, method, onDone)
                            },
                            onDeleteCustomer = { id ->
                                viewModel.deleteCustomer(id)
                            }
                        )
                    }

                    composable(ROUTE_DASHBOARD) {
                        DashboardScreen(
                            metrics = dashboardMetrics,
                            alerts = smartAlerts,
                            settings = settings,
                            username = username,
                            onNavigateToPos = { navigateToTab(ROUTE_POS) },
                            onNavigateToInventory = { navigateToTab(ROUTE_INVENTORY) },
                            onOpenQuickCreate = { showQuickCreator = true },
                            onOpenScanner = {
                                scanOriginName = ScanOrigin.POS.name
                                showScanner = true
                            },
                            onNavigateToBalance = { navigateToTab(ROUTE_BALANCE) },
                            onNavigateToCustomers = { navigateToTab(ROUTE_CUSTOMERS) },
                            onNavigateToSuppliers = { navigateToSecondary(ROUTE_SUPPLIERS) },
                            onNavigateToAlerts = { navigateToSecondary(ROUTE_ALERTS) },
                            onNavigateToAudit = { navigateToSecondary(ROUTE_AUDIT) },
                            onNavigateToSettings = { navigateToSecondary(ROUTE_SETTINGS) },
                            onInspectSale = { tx ->
                                viewModel.openReceiptForTransaction(tx)
                            }
                        )
                    }

                    composable(ROUTE_SUPPLIERS) {
                        SuppliersScreen(
                            suppliersState = suppliersState,
                            productsState = productsState,
                            transactionsState = allTransactionsState,
                            isBusy = isBusy,
                            onBack = { navController.popBackStack() },
                            onSaveSupplier = { existingId, name, phone, address, note, initialDebt, onDone ->
                                viewModel.saveSupplier(
                                    existingId = existingId,
                                    name = name,
                                    phone = phone,
                                    address = address,
                                    suppliedProductsNote = note,
                                    initialDebt = initialDebt,
                                    onSaved = onDone
                                )
                            },
                            onRecordStockPurchase = { product, qty, unitCost, supplier, onCredit, method, onDone ->
                                viewModel.recordStockPurchase(
                                    product = product,
                                    addedQuantity = qty,
                                    unitCost = unitCost,
                                    supplier = supplier,
                                    onCredit = onCredit,
                                    paymentMethod = method,
                                    onSuccess = onDone
                                )
                            },
                            onRecordSupplierPayment = { supplier, amount, method, onDone ->
                                viewModel.recordSupplierPayment(supplier, amount, method, onDone)
                            },
                            onDeleteSupplier = { id ->
                                viewModel.deleteSupplier(id)
                            }
                        )
                    }

                    composable(ROUTE_ALERTS) {
                        SmartAlertsScreen(
                            alerts = smartAlerts,
                            onBack = { navController.popBackStack() },
                            onSelectProductAlert = { productId ->
                                val products = (productsState as? UiState.Success)?.data ?: emptyList()
                                products.firstOrNull { it.id == productId }?.let { prod ->
                                    editorDraft = ProductDraft.fromProduct(prod)
                                }
                            }
                        )
                    }

                    composable(ROUTE_AUDIT) {
                        AuditLogScreen(
                            auditState = auditLogsState,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            customCategories = customCategories,
                            username = username,
                            appLockEnabled = appLockEnabled,
                            isBusy = isBusy,
                            syncStatus = syncStatus,
                            connectedDevices = connectedDevices,
                            isCloudLinked = isCloudLinked,
                            isDeviceUnlinked = isDeviceUnlinked,
                            appUpdateInfo = appUpdateInfo,
                            lastUpdateCheckMillis = lastUpdateCheckMillis,
                            legacyCurrencyCandidatesCount = legacyCurrencyCandidates.size,
                            onBack = { navController.popBackStack() },
                            onSaveStoreIdentity = { name, subtitle, footer ->
                                viewModel.updateStoreIdentity(name, subtitle, footer)
                            },
                            onSaveBusinessDetails = { name, subtitle, phone, address, footer ->
                                viewModel.updateBusinessDetails(name, subtitle, phone, address, footer)
                            },
                            onSaveBusinessDetailsWithRuc = { name, subtitle, phone, address, ruc, footer ->
                                viewModel.updateBusinessDetails(name, subtitle, phone, address, footer, ruc)
                            },
                            onUpdateLogoUri = { uri -> viewModel.updateStoreLogoUri(uri) },
                            onSaveAlertThresholds = { minS, days, lowEnabled, expEnabled ->
                                viewModel.updateAlertThresholds(minS, days, lowEnabled, expEnabled)
                            },
                            onToggleDarkTheme = { dark ->
                                viewModel.setUseDarkTheme(dark)
                            },
                            onSelectPresetTheme = { presetId ->
                                viewModel.selectPresetTheme(presetId)
                            },
                            onUpdateAppearance = { nextAppearance, msg ->
                                viewModel.updateAppearance(nextAppearance, msg)
                            },
                            onSaveCustomTheme = { cfg, applyNow ->
                                viewModel.saveOrUpdateCustomTheme(cfg, applyNow)
                            },
                            onDuplicateCustomTheme = { cfg ->
                                viewModel.duplicateCustomTheme(cfg)
                            },
                            onDeleteCustomTheme = { id ->
                                viewModel.deleteCustomTheme(id)
                            },
                            onApplyCustomTheme = { cfg ->
                                viewModel.applyCustomTheme(cfg)
                            },
                            onResetAppearance = { viewModel.resetAppearanceToDefault() },
                            onCreateCustomCategory = { name, iconKey ->
                                viewModel.saveCustomCategory(name, iconKey)
                            },
                            onDeleteCustomCategory = { id ->
                                viewModel.deleteCustomCategory(id)
                            },
                            onUpdateSalesSettings = { methods, allowDisc, maxDisc, showLogo ->
                                viewModel.updateSalesSettings(methods, allowDisc, maxDisc, showLogo)
                            },
                            onSavePrinter = { addr, name -> viewModel.savePrinter(addr, name) },
                            onClearPrinter = { viewModel.savePrinter(null, null) },
                            onUpdateTicketPaperWidth = { width -> viewModel.updateTicketPaperWidth(width) },
                            onChangePassword = onChangePassword,
                            onPasswordChangedSuccess = {
                                viewModel.showMessage("Contraseña actualizada con éxito")
                            },
                            onSetAppLockPin = { pin ->
                                onSetAppLockPin(pin)
                                viewModel.showMessage(
                                    if (pin.isNullOrBlank()) "Bloqueo PIN desactivado" else "Bloqueo PIN activado"
                                )
                            },
                            onExportBackup = { onReady -> viewModel.exportBackupJson(onReady) },
                            onImportBackupJson = { json -> viewModel.importBackupJson(json) },
                            onConnectCloudAccount = onConnectCloudAccount,
                            onDisconnectCloudAccount = onDisconnectCloudAccount,
                            onForceSync = { viewModel.forceSyncNow() },
                            onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
                            onTriggerInAppUpdate = {
                                if (appUpdateInfo?.hasUpdate == true) {
                                    updateDownloadState = AppUpdateDownloadState.Idle
                                    showAppUpdateDialog = true
                                }
                            },
                            onOpenCurrencyReview = { showCurrencyReviewDialog = true },
                            onShowMessage = { msg -> viewModel.showMessage(msg) },
                            onLogout = onLogout
                        )
                    }
                    }
                }
            }
        }
    }

    if (showScanner) {
        BarcodeScannerDialog(
            isLookingUp = isLookingUpBarcode,
            feedbackMessage = feedbackMessage,
            onClearFeedback = { viewModel.clearFeedback() },
            onDismiss = {
                showScanner = false
                if (scanOrigin == ScanOrigin.EDITOR && pendingDraftBeforeScan != null) {
                    editorDraft = pendingDraftBeforeScan
                    pendingDraftBeforeScan = null
                }
            },
            onBarcodeDetected = { barcode ->
                if (scanOrigin == ScanOrigin.POS) {
                    viewModel.handlePosBarcode(barcode)
                } else {
                    viewModel.lookupBarcode(barcode) { result ->
                        showScanner = false
                        when (result) {
                            is BarcodeLookupResult.ExistingProduct -> {
                                when (scanOrigin) {
                                    ScanOrigin.POS -> Unit
                                    ScanOrigin.INVENTORY -> {
                                        val draft = ProductDraft.fromProduct(result.product)
                                        editorPreferredProductId = draft.pendingProductId
                                        editorDraft = draft
                                    }
                                    ScanOrigin.EDITOR -> {
                                        val base = pendingDraftBeforeScan ?: ProductDraft()
                                        pendingDraftBeforeScan = null
                                        editorPreferredProductId = base.pendingProductId
                                        editorDraft = base.copy(
                                            barcode = barcode,
                                            name = base.name.ifBlank { result.product.name },
                                            suggestedImageKey = result.product.suggestedImageKey,
                                            imageUrl = base.imageUrl ?: result.product.imageUrl
                                        )
                                    }
                                }
                            }
                            is BarcodeLookupResult.SuggestedNewProduct -> {
                                if (scanOrigin == ScanOrigin.EDITOR && pendingDraftBeforeScan != null) {
                                    val base = pendingDraftBeforeScan!!
                                    pendingDraftBeforeScan = null
                                    val keepUserPhoto = base.imageOrigin == ProductImageOrigin.GALLERY ||
                                        base.imageOrigin == ProductImageOrigin.CAMERA
                                    val finalName = base.name.ifBlank { result.suggestedName }
                                    val finalCategory = if (base.name.isBlank()) result.category else base.category
                                    val resolvedImage = if (keepUserPhoto && !base.imageUrl.isNullOrBlank()) {
                                        base.imageUrl
                                    } else {
                                        result.imageUrl ?: base.imageUrl
                                    }
                                    val resolvedOrigin = when {
                                        keepUserPhoto && !base.imageUrl.isNullOrBlank() -> base.imageOrigin
                                        !result.imageUrl.isNullOrBlank() -> ProductImageOrigin.AUTO_WEB
                                        else -> base.imageOrigin
                                    }
                                    editorPreferredProductId = base.pendingProductId
                                    editorDraft = base.copy(
                                        barcode = result.barcode,
                                        name = finalName,
                                        category = finalCategory,
                                        unit = if (base.name.isBlank()) result.unit else base.unit,
                                        suggestedImageKey = if (base.name.isBlank()) {
                                            result.suggestedImageKey
                                        } else {
                                            ProduceCatalogSuggester.suggestImageKey(finalName, finalCategory)
                                        },
                                        imageUrl = resolvedImage,
                                        imageOrigin = resolvedOrigin,
                                        detectionNote = result.sourceLabel
                                    )
                                } else {
                                    val nextDraft = ProductDraft.fromSuggestion(result)
                                    editorPreferredProductId = nextDraft.pendingProductId
                                    editorDraft = nextDraft
                                }
                            }
                        }
                    }
                }
            }
        )
    }

    if (editorDraft != null) {
        val currentProducts = (productsState as? UiState.Success)?.data ?: emptyList()
        val currentSuppliers = (suppliersState as? UiState.Success)?.data ?: emptyList()
        ProductEditorBottomSheet(
            initialDraft = editorDraft!!,
            existingProducts = currentProducts,
            customCategories = customCategories,
            suppliers = currentSuppliers,
            isBusy = isBusy,
            onDismiss = {
                editorDraft = null
                editorPreferredProductId = null
            },
            onRequestScanBarcode = { currentDraft ->
                pendingDraftBeforeScan = currentDraft
                editorDraft = null
                scanOriginName = ScanOrigin.EDITOR.name
                showScanner = true
            },
            onSearchCatalogByBarcode = { code, cb ->
                viewModel.lookupExternalCatalogByBarcode(code, cb)
            },
            onSearchCatalogByQuery = { query, cb ->
                viewModel.searchCatalogByQuery(query, cb)
            },
            onPreferredProductIdChanged = { editorPreferredProductId = it },
            onSave = { existingId, name, barcode, category, customCategoryName, description, unit, salePrice, costPrice, stock, minStock, imageKey, imageUrl, entryDateMillis, expirationDateMillis, supplierId, supplierName, presentations, keepOpenForMore, onError, onSaved ->
                viewModel.saveProduct(
                    existingId = existingId,
                    name = name,
                    barcode = barcode,
                    category = category,
                    customCategoryName = customCategoryName,
                    description = description,
                    unit = unit,
                    salePrice = salePrice,
                    costPrice = costPrice,
                    stock = stock,
                    minStock = minStock,
                    suggestedImageKey = imageKey,
                    imageUrl = imageUrl,
                    entryDateMillis = entryDateMillis,
                    expirationDateMillis = expirationDateMillis,
                    supplierId = supplierId,
                    supplierName = supplierName,
                    presentations = presentations,
                    preferredId = if (existingId.isNullOrBlank()) editorPreferredProductId else null,
                    onError = onError,
                    onSaved = {
                        onSaved()
                        if (!keepOpenForMore) {
                            editorDraft = null
                            editorPreferredProductId = null
                        }
                    }
                )
            },
            onDuplicate = {
                val targetId = editorDraft?.existingId
                val existing = currentProducts.firstOrNull { it.id == targetId }
                if (existing != null) {
                    viewModel.duplicateProduct(existing)
                    editorDraft = null
                    editorPreferredProductId = null
                }
            },
            onDelete = { id ->
                viewModel.deleteProduct(id)
                editorDraft = null
                editorPreferredProductId = null
            }
        )
    }

    if (showQuickCreator) {
        QuickProductsBottomSheet(
            customTemplates = customQuickTemplates,
            isBusy = isBusy,
            onDismiss = { showQuickCreator = false },
            onCreateProduct = { name, category, unit, salePrice, costPrice, stock, minStock, imageKey, expirationDateMillis, presentations, keepOpenForMore, onError, onSaved ->
                viewModel.saveProduct(
                    existingId = null,
                    name = name,
                    barcode = "",
                    category = category,
                    unit = unit,
                    salePrice = salePrice,
                    costPrice = costPrice,
                    stock = stock,
                    minStock = minStock,
                    suggestedImageKey = imageKey,
                    imageUrl = null,
                    expirationDateMillis = expirationDateMillis,
                    presentations = presentations,
                    onError = onError,
                    onSaved = {
                        onSaved()
                        if (!keepOpenForMore) {
                            showQuickCreator = false
                        }
                    }
                )
            },
            onSaveCustomTemplate = { name, category, unit, imageKey, salePrice, costPrice, stock, minStock, presentations ->
                viewModel.saveCustomQuickTemplate(
                    name = name,
                    category = category,
                    unit = unit,
                    suggestedImageKey = imageKey,
                    defaultSalePrice = salePrice,
                    defaultCostPrice = costPrice,
                    defaultStock = stock,
                    defaultMinStock = minStock,
                    presentations = presentations
                )
            },
            onDeleteCustomTemplate = { templateId ->
                viewModel.deleteCustomQuickTemplate(templateId)
            }
        )
    }

    if (showHubSheet) {
        ManagementHubBottomSheet(
            username = username,
            storeName = settings.storeName,
            alertCount = smartAlerts.size,
            onDismiss = { showHubSheet = false },
            onNavigate = { route ->
                showHubSheet = false
                navigateToSecondary(route)
            },
            onOpenQuickCreate = {
                showHubSheet = false
                showQuickCreator = true
            },
            onLogout = {
                showHubSheet = false
                showHubLogoutConfirm = true
            }
        )
    }

    if (showHubLogoutConfirm) {
        LogoutConfirmationDialog(
            onConfirmLogout = {
                showHubLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showHubLogoutConfirm = false }
        )
    }

    if (showSyncDialog) {
        SyncAndUpdateStatusDialog(
            syncStatus = syncStatus,
            connectedDevices = connectedDevices,
            updateInfo = appUpdateInfo,
            isBusy = isBusy,
            isCloudLinked = isCloudLinked,
            onConnectCloudAccount = onConnectCloudAccount,
            onForceSync = { viewModel.forceSyncNow() },
            onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
            onOpenDownloadUrl = { url -> openExternalUpdateUrl(url) },
            onTriggerInAppUpdate = if (appUpdateInfo?.hasUpdate == true) {
                {
                    showSyncDialog = false
                    updateDownloadState = AppUpdateDownloadState.Idle
                    showAppUpdateDialog = true
                }
            } else null,
            onOpenSettings = { navigateToSecondary(ROUTE_SETTINGS) },
            onDismiss = { showSyncDialog = false }
        )
    }

    if (showAppUpdateDialog && appUpdateInfo?.hasUpdate == true) {
        val currentUpdate = appUpdateInfo!!
        AppUpdatePromptDialog(
            updateInfo = currentUpdate,
            onOpenBrowserFallback = { url -> openExternalUpdateUrl(url) },
            onDismiss = {
                if (!currentUpdate.mandatoryUpdate) {
                    dismissedUpdateCode = currentUpdate.latestVersionCode
                    showAppUpdateDialog = false
                }
            }
        )
    }

    if (showCurrencyReviewDialog) {
        CurrencyMigrationReviewDialog(
            candidates = legacyCurrencyCandidates,
            isBusy = isBusy,
            onKeepExactNumbers = {
                viewModel.markCurrencyMigrationReviewed()
                showCurrencyReviewDialog = false
            },
            onApplyExplicitFactor = { factor ->
                viewModel.applyExplicitCurrencyFactor(factor) {
                    showCurrencyReviewDialog = false
                }
            },
            onDismiss = { showCurrencyReviewDialog = false }
        )
    }

    if (activeReceipt != null) {
        val receiptData = activeReceipt!!
        ThermalReceiptDialog(
            transaction = receiptData.transaction,
            settings = settings,
            cashReceivedOverride = receiptData.cashReceived,
            onSavePrinter = { addr, name -> viewModel.savePrinter(addr, name) },
            onReturnSale = { tx -> viewModel.returnSale(tx) },
            onShowMessage = { msg -> viewModel.showMessage(msg) },
            onDismiss = { viewModel.clearReceipt() }
        )
    }
}

@Composable
private fun LiveSyncStatusStrip(
    syncStatus: SyncStatus,
    isCloudLinked: Boolean,
    deviceCount: Int,
    updateAvailableName: String?,
    showLegacyCurrencyAlert: Boolean,
    legacyCount: Int,
    onOpenSyncDialog: () -> Unit,
    onOpenCurrencyReview: () -> Unit,
    onDismissCurrencyBanner: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Surface(
                onClick = onOpenSyncDialog,
                shape = RoundedCornerShape(999.dp),
                color = when (syncStatus) {
                    SyncStatus.SYNCED -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    SyncStatus.SYNCING -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                    SyncStatus.OFFLINE -> if (isCloudLinked) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                    }
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = when (syncStatus) {
                        SyncStatus.SYNCED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        SyncStatus.SYNCING -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                        SyncStatus.OFFLINE -> if (isCloudLinked) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        }
                    }
                ),
                modifier = Modifier.testTag("top_sync_status_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = when (syncStatus) {
                            SyncStatus.SYNCED -> Icons.Rounded.CloudDone
                            SyncStatus.SYNCING -> Icons.Rounded.CloudSync
                            SyncStatus.OFFLINE -> Icons.Rounded.CloudOff
                        },
                        contentDescription = "Estado de sincronización",
                        tint = when (syncStatus) {
                            SyncStatus.SYNCED -> MaterialTheme.colorScheme.onPrimaryContainer
                            SyncStatus.SYNCING -> MaterialTheme.colorScheme.onSecondaryContainer
                            SyncStatus.OFFLINE -> if (isCloudLinked) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        },
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    val statusLabel = if (!isCloudLinked) {
                        "Local · Conectar nube"
                    } else {
                        val devText = if (deviceCount > 1) " · $deviceCount dispositivos" else ""
                        "${syncStatus.label}$devText"
                    }
                    Text(
                        text = "$statusLabel · ₲ PYG",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = when (syncStatus) {
                            SyncStatus.SYNCED -> MaterialTheme.colorScheme.onPrimaryContainer
                            SyncStatus.SYNCING -> MaterialTheme.colorScheme.onSecondaryContainer
                            SyncStatus.OFFLINE -> if (isCloudLinked) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        }
                    )
                }
            }

            if (updateAvailableName != null) {
                Surface(
                    onClick = onOpenSyncDialog,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("top_update_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "Actualización disponible",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Nueva v$updateAvailableName",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (showLegacyCurrencyAlert) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("legacy_currency_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CurrencyExchange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Revisión a ₲: $legacyCount monto(s) pequeño(s) sin modificar.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenCurrencyReview) {
                        Text("Revisar")
                    }
                    TextButton(onClick = onDismissCurrencyBanner) {
                        Text("Ocultar")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManagementHubBottomSheet(
    username: String,
    storeName: String,
    alertCount: Int,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit,
    onOpenQuickCreate: () -> Unit,
    onLogout: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.img_daisy_avatar),
                    contentDescription = "Perfil de $username",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = storeName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Sesión activa: $username",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            HubMenuItem("Inicio (Panel Principal)", "Resumen de ventas, ganancias y gráficos", Icons.Rounded.Home) {
                onNavigate(ROUTE_DASHBOARD)
            }
            HubMenuItem("Proveedores y Compras", "Registrar proveedores, entradas de mercadería y pagos", Icons.Rounded.LocalShipping) {
                onNavigate(ROUTE_SUPPLIERS)
            }
            HubMenuItem("Alertas Inteligentes ($alertCount)", "Stock bajo, agotados y vencimientos", Icons.Rounded.NotificationsActive) {
                onNavigate(ROUTE_ALERTS)
            }
            HubMenuItem("Productos rápidos", "Crear huevos, bebidas, almacén o plantillas", Icons.Rounded.Bolt) {
                onOpenQuickCreate()
            }
            HubMenuItem("Historial y Auditoría", "Cambios de precio, entradas, ventas y devoluciones", Icons.Rounded.History) {
                onNavigate(ROUTE_AUDIT)
            }
            HubMenuItem("Configuración", "Datos del negocio, categorías, impresora y alertas", Icons.Rounded.Settings) {
                onNavigate(ROUTE_SETTINGS)
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        }
    }
}

@Composable
private fun HubMenuItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
