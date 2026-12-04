package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.auth.SessionManager
import com.example.data.AppUpdateInfo
import com.example.data.ConnectedDevice
import com.example.data.SyncStatus
import com.example.model.AppearanceSettings
import com.example.model.CustomCategory
import com.example.model.CustomThemeConfig
import com.example.model.PresetThemeId
import com.example.model.StoreSettings
import com.example.model.TicketPaperWidth
import com.example.model.formatLocalDate
import com.example.ui.components.CategoryIconHelper
import com.example.ui.components.LogoutConfirmationDialog
import com.example.ui.components.NandeCard
import com.example.ui.components.NandeGradientBackground
import com.example.ui.theme.LocalNandeAppearance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SettingsSectionTab(
    val label: String,
    val icon: ImageVector
) {
    ALL("Todo", Icons.Rounded.Storefront),
    APPEARANCE("Apariencia", Icons.Rounded.Palette),
    ACCOUNT("Cuenta", Icons.Rounded.AccountCircle),
    BUSINESS("Negocio", Icons.Rounded.Storefront),
    INVENTORY("Inventario", Icons.Rounded.Inventory2),
    SALES("Ventas", Icons.Rounded.PointOfSale),
    PRINTING("Impresión", Icons.Rounded.Print),
    SECURITY("Seguridad", Icons.Rounded.Security),
    DATA("Datos", Icons.Rounded.Backup),
    ABOUT("Acerca de", Icons.Rounded.Info)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: StoreSettings,
    customCategories: List<CustomCategory>,
    username: String,
    appLockEnabled: Boolean = false,
    isBusy: Boolean = false,
    syncStatus: SyncStatus = SyncStatus.OFFLINE,
    connectedDevices: List<ConnectedDevice> = emptyList(),
    isCloudLinked: Boolean = false,
    isDeviceUnlinked: Boolean = false,
    appUpdateInfo: AppUpdateInfo? = null,
    lastUpdateCheckMillis: Long = 0L,
    legacyCurrencyCandidatesCount: Int = 0,
    onBack: () -> Unit,
    onSaveStoreIdentity: (String, String, String) -> Unit = { _, _, _ -> },
    onSaveBusinessDetails: (name: String, subtitle: String, phone: String, address: String, footer: String) -> Unit = { n, s, _, _, f ->
        onSaveStoreIdentity(n, s, f)
    },
    onSaveBusinessDetailsWithRuc: ((name: String, subtitle: String, phone: String, address: String, ruc: String, footer: String) -> Unit)? = null,
    onUpdateLogoUri: (String?) -> Unit = {},
    onSaveAlertThresholds: (Double, Int, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onSelectPresetTheme: (PresetThemeId) -> Unit = { onToggleDarkTheme(it != PresetThemeId.LIGHT) },
    onUpdateAppearance: (AppearanceSettings, String?) -> Unit = { _, _ -> },
    onSaveCustomTheme: (CustomThemeConfig, Boolean) -> Unit = { _, _ -> },
    onDuplicateCustomTheme: (CustomThemeConfig) -> Unit = {},
    onDeleteCustomTheme: (String) -> Unit = {},
    onApplyCustomTheme: (CustomThemeConfig) -> Unit = {},
    onResetAppearance: () -> Unit = {},
    onCreateCustomCategory: (String, String) -> Unit,
    onDeleteCustomCategory: (String) -> Unit,
    onUpdateSalesSettings: (Set<String>, Boolean, Int, Boolean) -> Unit = { _, _, _, _ -> },
    onSavePrinter: (String?, String?) -> Unit = { _, _ -> },
    onClearPrinter: () -> Unit = { onSavePrinter(null, null) },
    onUpdateTicketPaperWidth: (TicketPaperWidth) -> Unit = {},
    onChangePassword: suspend (String, String) -> Result<Unit> = { _, _ -> Result.success(Unit) },
    onPasswordChangedSuccess: () -> Unit = {},
    onSetAppLockPin: suspend (String?) -> Unit = {},
    onExportBackup: ((Result<String>) -> Unit) -> Unit = {},
    onImportBackupJson: (String) -> Unit = {},
    onConnectCloudAccount: () -> Unit = {},
    onDisconnectCloudAccount: () -> Unit = {},
    onForceSync: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    onTriggerInAppUpdate: (() -> Unit)? = null,
    onOpenCurrencyReview: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onLogout: () -> Unit
) {
    BackHandler(onBack = onBack)

    val appearance = LocalNandeAppearance.current
    var selectedSection by remember { mutableStateOf(SettingsSectionTab.ALL) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    fun sectionVisible(tab: SettingsSectionTab): Boolean =
        selectedSection == SettingsSectionTab.ALL || selectedSection == tab

    NandeGradientBackground {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_screen")
        ) {
            // Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Centro de Configuración",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Personaliza el estilo, administra tu cuenta, inventario, ventas y respaldos de ${settings.storeName}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Daisy Mabel Primary Account Card (always visible at top for identity clarity & quick logout)
            item {
                PrimaryAccountProfileCard(
                    username = username,
                    onRequestLogout = { showLogoutDialog = true }
                )
            }

            // Section Quick Filter Pills
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    SettingsSectionTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedSection == tab,
                            onClick = { selectedSection = tab },
                            leadingIcon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("settings_tab_${tab.name}")
                        )
                    }
                }
            }

            // 1. Appearance & Theme Customizer
            item {
                AnimatedVisibility(
                    visible = sectionVisible(SettingsSectionTab.APPEARANCE),
                    enter = if (appearance.reduceAnimations) fadeIn() else fadeIn() + expandVertically(),
                    exit = if (appearance.reduceAnimations) fadeOut() else fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = "Apariencia y Personalización", icon = Icons.Rounded.Palette)
                        SettingsAppearanceSection(
                            settings = settings,
                            onSelectPresetTheme = onSelectPresetTheme,
                            onUpdateAppearance = onUpdateAppearance,
                            onSaveCustomTheme = onSaveCustomTheme,
                            onDuplicateCustomTheme = onDuplicateCustomTheme,
                            onDeleteCustomTheme = onDeleteCustomTheme,
                            onApplyCustomTheme = onApplyCustomTheme,
                            onResetAppearance = onResetAppearance
                        )
                    }
                }
            }

            // 2. Account Info & Real Logout
            item {
                AnimatedVisibility(
                    visible = sectionVisible(SettingsSectionTab.ACCOUNT),
                    enter = if (appearance.reduceAnimations) fadeIn() else fadeIn() + expandVertically(),
                    exit = if (appearance.reduceAnimations) fadeOut() else fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = "Cuenta", icon = Icons.Rounded.AccountCircle)
                        NandeCard {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = SessionManager.OWNER_DISPLAY_NAME,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Usuario de acceso: $username · Rol: ${SessionManager.OWNER_ROLE_LABEL}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = SessionManager.ACCOUNT_TYPE_LABEL,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                Text(
                                    text = "Cerrar sesión finalizará el acceso actual de forma segura manteniendo intactos todos los productos, ventas, clientes y respaldos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { showLogoutDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_logout_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cerrar sesión")
                                }
                            }
                        }

                        ConnectedDevicesSyncCard(
                            syncStatus = syncStatus,
                            connectedDevices = connectedDevices,
                            fallbackUserName = username,
                            isCloudLinked = isCloudLinked,
                            isDeviceUnlinked = isDeviceUnlinked,
                            isBusy = isBusy,
                            onConnectCloudAccount = onConnectCloudAccount,
                            onDisconnectCloudAccount = onDisconnectCloudAccount,
                            onForceSync = onForceSync
                        )
                    }
                }
            }

            // 3. Business Info
            item {
                AnimatedVisibility(
                    visible = sectionVisible(SettingsSectionTab.BUSINESS),
                    enter = if (appearance.reduceAnimations) fadeIn() else fadeIn() + expandVertically(),
                    exit = if (appearance.reduceAnimations) fadeOut() else fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = "Negocio", icon = Icons.Rounded.Storefront)
                        SettingsBusinessSection(
                            settings = settings,
                            onSaveBusinessDetails = { name, subtitle, phone, address, ruc, footer ->
                                val handler = onSaveBusinessDetailsWithRuc
                                if (handler != null) {
                                    handler(name, subtitle, phone, address, ruc, footer)
                                } else {
                                    onSaveBusinessDetails(name, subtitle, phone, address, footer)
                                }
                            },
                            onUpdateLogoUri = onUpdateLogoUri
                        )
                    }
                }
            }

            // 4. Inventory
            item {
                AnimatedVisibility(
                    visible = sectionVisible(SettingsSectionTab.INVENTORY),
                    enter = if (appearance.reduceAnimations) fadeIn() else fadeIn() + expandVertically(),
                    exit = if (appearance.reduceAnimations) fadeOut() else fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeading(title = "Inventario y Alertas", icon = Icons.Rounded.Inventory2)
                        SettingsInventorySection(
                            settings = settings,
                            customCategories = customCategories,
                            onSaveAlertThresholds = onSaveAlertThresholds,
                            onCreateCustomCategory = onCreateCustomCategory,
                            onDeleteCustomCategory = onDeleteCustomCategory
                        )
                    }
                }
            }

            // 5 & 6. Sales + Printing
            item {
                val showSales = sectionVisible(SettingsSectionTab.SALES)
                val showPrint = sectionVisible(SettingsSectionTab.PRINTING)
                AnimatedVisibility(
                    visible = showSales || showPrint,
                    enter = if (appearance.reduceAnimations) fadeIn() else fadeIn() + expandVertically(),
                    exit = if (appearance.reduceAnimations) fadeOut() else fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val title = when {
                            showSales && showPrint -> "Ventas e Impresión"
                            showSales -> "Ventas"
                            else -> "Impresión"
                        }
                        SectionHeading(title = title, icon = if (showSales) Icons.Rounded.PointOfSale else Icons.Rounded.Print)
                        SettingsSalesAndPrintingSection(
                            settings = settings,
                            includeSales = showSales,
                            includePrinting = showPrint,
                            onUpdateSalesSettings = onUpdateSalesSettings,
                            onSavePrinter = { addr, name ->
                                if (addr == null) onClearPrinter() else onSavePrinter(addr, name)
                            },
                            onUpdateTicketPaperWidth = onUpdateTicketPaperWidth
                        )
                    }
                }
            }

            // 7, 8, 9. Security + Data + About
            item {
                val showSec = sectionVisible(SettingsSectionTab.SECURITY)
                val showData = sectionVisible(SettingsSectionTab.DATA)
                val showAbout = sectionVisible(SettingsSectionTab.ABOUT)
                AnimatedVisibility(
                    visible = showSec || showData || showAbout,
                    enter = if (appearance.reduceAnimations) fadeIn() else fadeIn() + expandVertically(),
                    exit = if (appearance.reduceAnimations) fadeOut() else fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val title = when {
                            selectedSection == SettingsSectionTab.SECURITY -> "Seguridad"
                            selectedSection == SettingsSectionTab.DATA -> "Datos y Respaldo"
                            selectedSection == SettingsSectionTab.ABOUT -> "Acerca de"
                            else -> "Seguridad, Respaldo e Información"
                        }
                        SectionHeading(title = title, icon = Icons.Rounded.Security)
                        SettingsSecurityDataAboutSection(
                            includeSecurity = showSec,
                            includeData = showData,
                            includeAbout = showAbout,
                            appLockEnabled = appLockEnabled,
                            isBusy = isBusy,
                            appUpdateInfo = appUpdateInfo,
                            lastUpdateCheckMillis = lastUpdateCheckMillis,
                            legacyCurrencyCandidatesCount = legacyCurrencyCandidatesCount,
                            onCheckUpdates = onCheckUpdates,
                            onTriggerInAppUpdate = onTriggerInAppUpdate,
                            onOpenCurrencyReview = onOpenCurrencyReview,
                            onChangePassword = onChangePassword,
                            onPasswordChangedSuccess = onPasswordChangedSuccess,
                            onSetAppLockPin = onSetAppLockPin,
                            onExportBackup = onExportBackup,
                            onImportBackupJson = onImportBackupJson,
                            onShowMessage = onShowMessage
                        )
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        LogoutConfirmationDialog(
            ownerName = SessionManager.OWNER_DISPLAY_NAME,
            onConfirmLogout = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrimaryAccountProfileCard(
    username: String,
    onRequestLogout: () -> Unit
) {
    NandeCard(
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("primary_account_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_daisy_avatar),
                            contentDescription = "Foto de perfil de ${SessionManager.OWNER_DISPLAY_NAME}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Cuenta principal verificada",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = SessionManager.OWNER_DISPLAY_NAME,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = SessionManager.ACCOUNT_TYPE_LABEL,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = SessionManager.OWNER_ROLE_LABEL,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = "Usuario: $username",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Button(
                    onClick = onRequestLogout,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_card_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cerrar sesión", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ConnectedDevicesSyncCard(
    syncStatus: SyncStatus,
    connectedDevices: List<ConnectedDevice>,
    fallbackUserName: String,
    isCloudLinked: Boolean,
    isDeviceUnlinked: Boolean = false,
    isBusy: Boolean,
    onConnectCloudAccount: () -> Unit,
    onDisconnectCloudAccount: () -> Unit,
    onForceSync: () -> Unit
) {
    val displayedDevices = remember(connectedDevices, fallbackUserName, syncStatus) {
        if (connectedDevices.isNotEmpty()) {
            connectedDevices
        } else {
            listOf(
                ConnectedDevice(
                    id = "local_current",
                    deviceName = android.os.Build.MODEL?.takeIf { it.isNotBlank() } ?: "Este dispositivo",
                    userName = fallbackUserName.substringBefore("@").ifBlank { SessionManager.OWNER_DISPLAY_NAME },
                    appVersionName = BuildConfig.VERSION_NAME,
                    appVersionCode = BuildConfig.VERSION_CODE,
                    isOnline = syncStatus != SyncStatus.OFFLINE,
                    syncStatus = syncStatus,
                    lastSeenAtMillis = System.currentTimeMillis(),
                    isCurrentDevice = true
                )
            )
        }
    }

    NandeCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("connected_devices_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Dispositivos y usuarios iniciados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isCloudLinked) {
                                "${displayedDevices.size} dispositivo(s) con la misma tienda"
                            } else {
                                "Trabajando localmente como ${SessionManager.OWNER_DISPLAY_NAME}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when (syncStatus) {
                        SyncStatus.SYNCED -> MaterialTheme.colorScheme.primaryContainer
                        SyncStatus.SYNCING -> MaterialTheme.colorScheme.secondaryContainer
                        SyncStatus.OFFLINE -> MaterialTheme.colorScheme.errorContainer
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = when (syncStatus) {
                                SyncStatus.SYNCED -> Icons.Rounded.CloudDone
                                SyncStatus.SYNCING -> Icons.Rounded.CloudSync
                                SyncStatus.OFFLINE -> Icons.Rounded.CloudOff
                            },
                            contentDescription = null,
                            tint = when (syncStatus) {
                                SyncStatus.SYNCED -> MaterialTheme.colorScheme.onPrimaryContainer
                                SyncStatus.SYNCING -> MaterialTheme.colorScheme.onSecondaryContainer
                                SyncStatus.OFFLINE -> MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCloudLinked) syncStatus.label else "Modo local",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (syncStatus) {
                                SyncStatus.SYNCED -> MaterialTheme.colorScheme.onPrimaryContainer
                                SyncStatus.SYNCING -> MaterialTheme.colorScheme.onSecondaryContainer
                                SyncStatus.OFFLINE -> MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                }
            }

            displayedDevices.forEach { device ->
                val cleanUser = device.userName.substringBefore("@").ifBlank { SessionManager.OWNER_DISPLAY_NAME }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = if (device.isCurrentDevice) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (device.isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (device.isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = device.deviceName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (device.isCurrentDevice) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "Este dispositivo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            val timeStr = remember(device.lastSeenAtMillis) {
                                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(device.lastSeenAtMillis))
                            }
                            val stateText = if (device.isOnline) device.syncStatus.label else "Local / Desconectado"
                            Text(
                                text = "$cleanUser · $stateText · ${formatLocalDate(device.lastSeenAtMillis)} $timeStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${device.platform.uppercase(Locale.US)} · v${device.appVersionName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (isCloudLinked && isDeviceUnlinked) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("device_unlinked_notice")
                ) {
                    Text(
                        text = "Este dispositivo fue desvinculado desde PC. Pulsa \"Sincronizar ahora\" o vuelve a iniciar sesión para registrarlo nuevamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!isCloudLinked) {
                Button(
                    onClick = onConnectCloudAccount,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connect_google_sync_button")
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Conectar Google para sincronizar dispositivos")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onForceSync,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("force_sync_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sincronizar ahora")
                    }
                    OutlinedButton(
                        onClick = onDisconnectCloudAccount,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Desvincular")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(
    title: String,
    icon: ImageVector
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCustomCategoryDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf("otros") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva categoría personalizada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de categoría *") },
                    placeholder = { Text("Ej. Panadería, Carnicería, Mascotas...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_category_name_input")
                )
                Text("Icono representativo", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryIconHelper.customIconChoices.forEach { choice ->
                        val selected = selectedIconKey == choice.key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.clickable { selectedIconKey = choice.key }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = choice.icon,
                                    contentDescription = choice.label,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(choice.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), selectedIconKey) },
                enabled = name.isNotBlank()
            ) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
