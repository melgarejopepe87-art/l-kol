package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppearanceSettings
import com.example.model.CustomThemeConfig
import com.example.model.PaymentMethod
import com.example.model.PresetThemeId
import com.example.model.StoreSettings
import com.example.model.TicketPaperWidth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.storeSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nande_mercadito_settings"
)

class StoreSettingsManager(private val context: Context) {

    val settingsFlow: Flow<StoreSettings> = context.storeSettingsDataStore.data.map { prefs ->
        buildStoreSettings(prefs)
    }

    val lastUpdateCheckMillisFlow: Flow<Long> = context.storeSettingsDataStore.data.map { prefs ->
        prefs[KEY_LAST_UPDATE_CHECK_MILLIS]?.toLongOrNull() ?: 0L
    }

    private fun overlayLocalAnimationPrefs(base: AppearanceSettings, prefs: Preferences): AppearanceSettings {
        val disabledRaw = prefs[KEY_LOCAL_DISABLED_THEMES_ANIMATIONS]
        val disabledSet = if (disabledRaw != null) {
            disabledRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        } else {
            base.disabledThemesAnimations
        }
        return base.copy(
            effectsEnabled = prefs[KEY_LOCAL_ANIMATIONS_ENABLED] ?: base.effectsEnabled,
            ambientEffectsEnabled = prefs[KEY_LOCAL_AMBIENT_EFFECTS_ENABLED] ?: base.ambientEffectsEnabled,
            headerIconAnimated = prefs[KEY_LOCAL_HEADER_ICON_ANIMATED] ?: base.headerIconAnimated,
            effectIntensity = prefs[KEY_LOCAL_EFFECT_INTENSITY] ?: base.effectIntensity,
            particleDensity = prefs[KEY_LOCAL_PARTICLE_DENSITY] ?: base.particleDensity,
            animationSpeed = prefs[KEY_LOCAL_ANIMATION_SPEED] ?: base.animationSpeed,
            reduceAnimations = prefs[KEY_LOCAL_REDUCE_ANIMATIONS] ?: base.reduceAnimations,
            seasonalSuggestionsEnabled = prefs[KEY_LOCAL_SEASONAL_SUGGESTIONS_ENABLED] ?: base.seasonalSuggestionsEnabled,
            disabledThemesAnimations = disabledSet,
            unknownRemotePresetRaw = prefs[KEY_UNKNOWN_REMOTE_PRESET_RAW] ?: base.unknownRemotePresetRaw
        )
    }

    private fun saveLocalAnimationPrefs(prefs: androidx.datastore.preferences.core.MutablePreferences, next: AppearanceSettings) {
        prefs[KEY_LOCAL_ANIMATIONS_ENABLED] = next.effectsEnabled
        prefs[KEY_LOCAL_AMBIENT_EFFECTS_ENABLED] = next.ambientEffectsEnabled
        prefs[KEY_LOCAL_HEADER_ICON_ANIMATED] = next.headerIconAnimated
        prefs[KEY_LOCAL_EFFECT_INTENSITY] = next.effectIntensity
        prefs[KEY_LOCAL_PARTICLE_DENSITY] = next.particleDensity
        prefs[KEY_LOCAL_ANIMATION_SPEED] = next.animationSpeed
        prefs[KEY_LOCAL_REDUCE_ANIMATIONS] = next.reduceAnimations
        prefs[KEY_LOCAL_SEASONAL_SUGGESTIONS_ENABLED] = next.seasonalSuggestionsEnabled
        prefs[KEY_LOCAL_DISABLED_THEMES_ANIMATIONS] = next.disabledThemesAnimations.sorted().joinToString(",")
    }

    private fun buildStoreSettings(prefs: Preferences): StoreSettings {
        val legacyUseDark = prefs[KEY_USE_DARK_THEME] ?: true
        val rawAppearance = prefs[KEY_APPEARANCE_JSON]
        val baseAppearance = if (rawAppearance != null) {
            AppearanceSettings.fromJson(rawAppearance)
        } else {
            AppearanceSettings(
                selectedPresetId = if (legacyUseDark) PresetThemeId.DARK_ORIGINAL else PresetThemeId.LIGHT
            )
        }
        val parsedAppearance = overlayLocalAnimationPrefs(baseAppearance, prefs)
        val rawCustomThemes = prefs[KEY_CUSTOM_THEMES_JSON]
        val customThemes = CustomThemeConfig.decodeList(rawCustomThemes)

        val enabledMethodsRaw = prefs[KEY_ENABLED_PAYMENT_METHODS]
        val enabledMethods = if (enabledMethodsRaw.isNullOrBlank()) {
            PaymentMethod.entries.map { it.name }.toSet()
        } else {
            enabledMethodsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        }

        return StoreSettings(
            storeName = prefs[KEY_STORE_NAME] ?: "Ñande Mercadito",
            storeSubtitle = prefs[KEY_STORE_SUBTITLE] ?: "Frutas · Verduras · Almacén",
            receiptFooterNote = prefs[KEY_RECEIPT_FOOTER] ?: "¡Gracias por tu compra! Te esperamos pronto.",
            defaultMinStock = prefs[KEY_DEFAULT_MIN_STOCK] ?: 2.0,
            expiryAlertDays = prefs[KEY_EXPIRY_ALERT_DAYS] ?: 7,
            useDarkTheme = parsedAppearance.selectedPresetId != PresetThemeId.LIGHT,
            savedPrinterAddress = prefs[KEY_PRINTER_ADDRESS],
            savedPrinterName = prefs[KEY_PRINTER_NAME],
            storePhone = prefs[KEY_STORE_PHONE] ?: "",
            storeAddress = prefs[KEY_STORE_ADDRESS] ?: "",
            storeRuc = prefs[KEY_STORE_RUC] ?: "",
            storeLogoUri = prefs[KEY_STORE_LOGO_URI],
            enabledPaymentMethods = enabledMethods,
            allowDiscounts = prefs[KEY_ALLOW_DISCOUNTS] ?: true,
            maxDiscountPercent = prefs[KEY_MAX_DISCOUNT_PERCENT] ?: 50,
            showLogoOnReceipt = prefs[KEY_SHOW_LOGO_RECEIPT] ?: true,
            ticketPaperWidth = TicketPaperWidth.fromRaw(prefs[KEY_TICKET_PAPER_WIDTH]),
            lowStockAlertsEnabled = prefs[KEY_LOW_STOCK_ALERTS_ENABLED] ?: true,
            expiryAlertsEnabled = prefs[KEY_EXPIRY_ALERTS_ENABLED] ?: true,
            appearance = parsedAppearance,
            savedCustomThemes = customThemes,
            currencyCode = prefs[KEY_CURRENCY_CODE] ?: "PYG",
            currencyMigrationReviewed = prefs[KEY_CURRENCY_MIGRATION_REVIEWED] ?: false,
            favoriteProductIds = (prefs[KEY_FAVORITE_PRODUCT_IDS].orEmpty())
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        )
    }

    suspend fun getOrCreateDeviceId(): String {
        var existing: String? = null
        context.storeSettingsDataStore.edit { prefs ->
            val current = prefs[KEY_DEVICE_ID]
            if (current.isNullOrBlank()) {
                val created = "dev_${java.util.UUID.randomUUID()}"
                prefs[KEY_DEVICE_ID] = created
                existing = created
            } else {
                existing = current
            }
        }
        return existing ?: "dev_${java.util.UUID.randomUUID()}"
    }

    suspend fun getLastSyncedUid(): String? {
        var uid: String? = null
        context.storeSettingsDataStore.edit { prefs ->
            uid = prefs[KEY_LAST_SYNCED_UID]
        }
        return uid
    }

    suspend fun setLastSyncedUid(uid: String?) {
        context.storeSettingsDataStore.edit { prefs ->
            if (uid.isNullOrBlank()) {
                prefs.remove(KEY_LAST_SYNCED_UID)
            } else {
                prefs[KEY_LAST_SYNCED_UID] = uid
            }
        }
    }

    suspend fun isUidInitiallySeeded(uid: String): Boolean {
        var seeded = false
        context.storeSettingsDataStore.edit { prefs ->
            val raw = prefs[KEY_INITIAL_CLOUD_SEEDED_UIDS].orEmpty()
            seeded = raw.split(",").any { it == uid }
        }
        return seeded
    }

    suspend fun markUidInitiallySeeded(uid: String) {
        context.storeSettingsDataStore.edit { prefs ->
            val current = prefs[KEY_INITIAL_CLOUD_SEEDED_UIDS].orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .toMutableSet()
            current.add(uid)
            prefs[KEY_INITIAL_CLOUD_SEEDED_UIDS] = current.joinToString(",")
        }
    }

    suspend fun setCurrencyMigrationReviewed(reviewed: Boolean): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            prefs[KEY_CURRENCY_CODE] = "PYG"
            prefs[KEY_CURRENCY_MIGRATION_REVIEWED] = reviewed
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun recordUpdateCheck(timestampMillis: Long = System.currentTimeMillis()) {
        context.storeSettingsDataStore.edit { prefs ->
            prefs[KEY_LAST_UPDATE_CHECK_MILLIS] = timestampMillis.toString()
        }
    }

    suspend fun applyRemoteStoreConfig(
        data: Map<String, Any?>,
        isFromCache: Boolean = false,
        remoteUpdatedAtMillis: Long = 0L,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        context.storeSettingsDataStore.edit { prefs ->
            (data["storeName"] as? String)?.takeIf { it.isNotBlank() }?.let {
                prefs[KEY_STORE_NAME] = it.take(100)
            }
            ((data["storeSubtitle"] as? String) ?: (data["subtitle"] as? String))?.let {
                prefs[KEY_STORE_SUBTITLE] = it.take(160)
            }
            ((data["receiptFooterNote"] as? String) ?: (data["ticketFooter"] as? String))?.let {
                prefs[KEY_RECEIPT_FOOTER] = it.take(240)
            }
            ((data["defaultMinStock"] as? Number) ?: (data["lowStockDefault"] as? Number))?.toDouble()?.let {
                prefs[KEY_DEFAULT_MIN_STOCK] = it.coerceIn(0.0, 1_000_000.0)
            }
            (data["expiryAlertDays"] as? Number)?.toInt()?.let {
                prefs[KEY_EXPIRY_ALERT_DAYS] = it.coerceIn(1, 365)
            }
            ((data["storePhone"] as? String) ?: (data["phone"] as? String))?.let {
                prefs[KEY_STORE_PHONE] = it.take(40)
            }
            ((data["storeAddress"] as? String) ?: (data["address"] as? String))?.let {
                prefs[KEY_STORE_ADDRESS] = it.take(200)
            }
            ((data["storeRuc"] as? String) ?: (data["ruc"] as? String))?.let {
                prefs[KEY_STORE_RUC] = it.take(40)
            }
            (data["enabledPaymentMethodsJson"] as? String)?.takeIf { it.isNotBlank() }?.let {
                prefs[KEY_ENABLED_PAYMENT_METHODS] = it.take(500)
            }
            (data["allowDiscounts"] as? Boolean)?.let {
                prefs[KEY_ALLOW_DISCOUNTS] = it
            }
            (data["maxDiscountPercent"] as? Number)?.toInt()?.let {
                prefs[KEY_MAX_DISCOUNT_PERCENT] = it.coerceIn(0, 100)
            }
            (data["showLogoOnReceipt"] as? Boolean)?.let {
                prefs[KEY_SHOW_LOGO_RECEIPT] = it
            }
            ((data["ticketPaperWidth"] as? String) ?: (data["defaultTicketWidth"] as? String))?.let {
                prefs[KEY_TICKET_PAPER_WIDTH] = TicketPaperWidth.fromRaw(it).name
            }
            (data["lowStockAlertsEnabled"] as? Boolean)?.let {
                prefs[KEY_LOW_STOCK_ALERTS_ENABLED] = it
            }
            (data["expiryAlertsEnabled"] as? Boolean)?.let {
                prefs[KEY_EXPIRY_ALERTS_ENABLED] = it
            }

            // Anti-rollback & echo protection for theme / appearance configuration
            val hasLocalAppearance = prefs[KEY_APPEARANCE_JSON] != null
            val localAppearanceUpdatedAt = prefs[KEY_LOCAL_APPEARANCE_UPDATED_AT] ?: 0L
            val remoteAppearanceJson = (data["appearanceJson"] as? String)?.takeIf { it.isNotBlank() }
            val remoteCustomThemesJson = data["savedCustomThemesJson"] as? String
            val prevRemoteAppearanceJson = prefs[KEY_LAST_REMOTE_APPEARANCE_JSON]

            if (!isFromCache) {
                if (remoteAppearanceJson != null) {
                    val isNewRemoteValue = prevRemoteAppearanceJson == null ||
                        remoteAppearanceJson != prevRemoteAppearanceJson
                    val remoteIsStrictlyNewer = remoteUpdatedAtMillis > 0L &&
                        remoteUpdatedAtMillis > (localAppearanceUpdatedAt + APPEARANCE_CLOCK_TOLERANCE_MS)
                    val graceExpiredWithNewRemoteValue = isNewRemoteValue &&
                        (localAppearanceUpdatedAt == 0L || (nowMillis - localAppearanceUpdatedAt) > APPEARANCE_SYNC_GRACE_MS)

                    val shouldApplyRemoteAppearance = when {
                        !hasLocalAppearance && localAppearanceUpdatedAt == 0L -> true
                        remoteAppearanceJson == prefs[KEY_APPEARANCE_JSON] -> false
                        !isNewRemoteValue -> false
                        remoteIsStrictlyNewer -> true
                        graceExpiredWithNewRemoteValue -> true
                        else -> false
                    }

                    prefs[KEY_LAST_REMOTE_APPEARANCE_JSON] = remoteAppearanceJson

                    if (shouldApplyRemoteAppearance) {
                        val rawRemotePreset = AppearanceSettings.extractRawPreset(remoteAppearanceJson)
                        val knownRemotePreset = PresetThemeId.tryFromRaw(rawRemotePreset)
                        val parsedRemote = AppearanceSettings.fromJson(remoteAppearanceJson)
                        val currentLocal = overlayLocalAnimationPrefs(
                            prefs[KEY_APPEARANCE_JSON]?.let { AppearanceSettings.fromJson(it) } ?: AppearanceSettings(),
                            prefs
                        )
                        // Keep local animation engine preferences intact while applying synced preset & compactTables
                        val merged = currentLocal.copy(
                            selectedPresetId = parsedRemote.selectedPresetId,
                            compactTables = parsedRemote.compactTables,
                            activeCustomThemeId = parsedRemote.activeCustomThemeId,
                            customPaletteOverrides = parsedRemote.customPaletteOverrides ?: currentLocal.customPaletteOverrides.takeIf { parsedRemote.activeCustomThemeId != null },
                            unknownRemotePresetRaw = if (rawRemotePreset != null && knownRemotePreset == null) rawRemotePreset else null
                        )
                        if (rawRemotePreset != null && knownRemotePreset == null) {
                            prefs[KEY_UNKNOWN_REMOTE_PRESET_RAW] = rawRemotePreset
                        } else {
                            prefs.remove(KEY_UNKNOWN_REMOTE_PRESET_RAW)
                        }
                        prefs[KEY_APPEARANCE_JSON] = merged.toJson().toString()
                        prefs[KEY_USE_DARK_THEME] = merged.selectedPresetId != PresetThemeId.LIGHT
                    }
                } else if (!hasLocalAppearance && localAppearanceUpdatedAt == 0L) {
                    (data["useDarkTheme"] as? Boolean)?.let {
                        prefs[KEY_USE_DARK_THEME] = it
                    }
                }

                if (remoteCustomThemesJson != null) {
                    val allowCustomThemeOverwrite = !hasLocalAppearance ||
                        localAppearanceUpdatedAt == 0L ||
                        (remoteUpdatedAtMillis > (localAppearanceUpdatedAt + APPEARANCE_CLOCK_TOLERANCE_MS)) ||
                        ((nowMillis - localAppearanceUpdatedAt) > APPEARANCE_SYNC_GRACE_MS &&
                            remoteCustomThemesJson != prefs[KEY_LAST_REMOTE_CUSTOM_THEMES_JSON])
                    prefs[KEY_LAST_REMOTE_CUSTOM_THEMES_JSON] = remoteCustomThemesJson
                    if (allowCustomThemeOverwrite) {
                        prefs[KEY_CUSTOM_THEMES_JSON] = remoteCustomThemesJson
                    }
                }
            }

            prefs[KEY_CURRENCY_CODE] = "PYG"
            (data["currencyMigrationReviewed"] as? Boolean)?.let {
                prefs[KEY_CURRENCY_MIGRATION_REVIEWED] = it
            }
        }
    }

    suspend fun updateStoreIdentity(name: String, subtitle: String, footerNote: String): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            prefs[KEY_STORE_NAME] = name.trim().ifBlank { "Ñande Mercadito" }.take(60)
            prefs[KEY_STORE_SUBTITLE] = subtitle.trim().ifBlank { "Frutas · Verduras · Almacén" }.take(80)
            prefs[KEY_RECEIPT_FOOTER] = footerNote.trim().take(120)
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun updateBusinessDetails(
        name: String,
        subtitle: String,
        phone: String,
        address: String,
        footerNote: String,
        ruc: String = ""
    ): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            prefs[KEY_STORE_NAME] = name.trim().ifBlank { "Ñande Mercadito" }.take(60)
            prefs[KEY_STORE_SUBTITLE] = subtitle.trim().ifBlank { "Frutas · Verduras · Almacén" }.take(80)
            prefs[KEY_STORE_PHONE] = phone.trim().take(30)
            prefs[KEY_STORE_ADDRESS] = address.trim().take(120)
            prefs[KEY_STORE_RUC] = ruc.trim().take(40)
            prefs[KEY_RECEIPT_FOOTER] = footerNote.trim().take(120)
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun updateStoreLogoUri(uri: String?) {
        context.storeSettingsDataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(KEY_STORE_LOGO_URI)
            } else {
                prefs[KEY_STORE_LOGO_URI] = uri.take(500)
            }
        }
    }

    suspend fun updateAlertThresholds(
        defaultMinStock: Double,
        expiryAlertDays: Int,
        lowStockAlertsEnabled: Boolean = true,
        expiryAlertsEnabled: Boolean = true
    ): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            prefs[KEY_DEFAULT_MIN_STOCK] = defaultMinStock.coerceIn(0.0, 10000.0)
            prefs[KEY_EXPIRY_ALERT_DAYS] = expiryAlertDays.coerceIn(1, 90)
            prefs[KEY_LOW_STOCK_ALERTS_ENABLED] = lowStockAlertsEnabled
            prefs[KEY_EXPIRY_ALERTS_ENABLED] = expiryAlertsEnabled
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun updateSalesSettings(
        enabledPaymentMethods: Set<String>,
        allowDiscounts: Boolean,
        maxDiscountPercent: Int,
        showLogoOnReceipt: Boolean
    ): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            val safeMethods = if (enabledPaymentMethods.isEmpty()) {
                setOf(PaymentMethod.CASH.name)
            } else {
                enabledPaymentMethods
            }
            prefs[KEY_ENABLED_PAYMENT_METHODS] = safeMethods.joinToString(",")
            prefs[KEY_ALLOW_DISCOUNTS] = allowDiscounts
            prefs[KEY_MAX_DISCOUNT_PERCENT] = maxDiscountPercent.coerceIn(0, 100)
            prefs[KEY_SHOW_LOGO_RECEIPT] = showLogoOnReceipt
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun updateTicketPaperWidth(width: TicketPaperWidth): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            prefs[KEY_TICKET_PAPER_WIDTH] = width.name
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun setUseDarkTheme(useDark: Boolean): StoreSettings {
        return updateAppearanceTransform { current ->
            current.copy(
                selectedPresetId = if (useDark) PresetThemeId.DARK_ORIGINAL else PresetThemeId.LIGHT,
                activeCustomThemeId = null,
                customPaletteOverrides = null
            )
        }
    }

    suspend fun updateAppearance(appearance: AppearanceSettings): StoreSettings {
        return updateAppearanceTransform { appearance }
    }

    suspend fun updateAppearanceTransform(
        transform: (AppearanceSettings) -> AppearanceSettings
    ): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            val legacyUseDark = prefs[KEY_USE_DARK_THEME] ?: true
            val base = prefs[KEY_APPEARANCE_JSON]?.let { AppearanceSettings.fromJson(it) }
                ?: AppearanceSettings(
                    selectedPresetId = if (legacyUseDark) PresetThemeId.DARK_ORIGINAL else PresetThemeId.LIGHT
                )
            val current = overlayLocalAnimationPrefs(base, prefs)
            val next = transform(current).copy(unknownRemotePresetRaw = null)
            prefs.remove(KEY_UNKNOWN_REMOTE_PRESET_RAW)
            saveLocalAnimationPrefs(prefs, next)
            prefs[KEY_APPEARANCE_JSON] = next.toJson().toString()
            prefs[KEY_USE_DARK_THEME] = next.selectedPresetId != PresetThemeId.LIGHT
            prefs[KEY_LOCAL_APPEARANCE_UPDATED_AT] = System.currentTimeMillis()
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun updateLocalAnimationSettingsTransform(
        transform: (AppearanceSettings) -> AppearanceSettings
    ): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            val legacyUseDark = prefs[KEY_USE_DARK_THEME] ?: true
            val base = prefs[KEY_APPEARANCE_JSON]?.let { AppearanceSettings.fromJson(it) }
                ?: AppearanceSettings(
                    selectedPresetId = if (legacyUseDark) PresetThemeId.DARK_ORIGINAL else PresetThemeId.LIGHT
                )
            val current = overlayLocalAnimationPrefs(base, prefs)
            val next = transform(current)
            saveLocalAnimationPrefs(prefs, next)
            prefs[KEY_APPEARANCE_JSON] = next.toJson().toString()
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun saveCustomThemes(themes: List<CustomThemeConfig>): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            prefs[KEY_CUSTOM_THEMES_JSON] = CustomThemeConfig.encodeList(themes)
            prefs[KEY_LOCAL_APPEARANCE_UPDATED_AT] = System.currentTimeMillis()
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun updateCustomThemesAndAppearance(
        themesTransform: (List<CustomThemeConfig>) -> List<CustomThemeConfig>,
        appearanceTransform: (AppearanceSettings) -> AppearanceSettings
    ): StoreSettings {
        var result = StoreSettings()
        context.storeSettingsDataStore.edit { prefs ->
            val currentThemes = CustomThemeConfig.decodeList(prefs[KEY_CUSTOM_THEMES_JSON])
            val nextThemes = themesTransform(currentThemes)
            prefs[KEY_CUSTOM_THEMES_JSON] = CustomThemeConfig.encodeList(nextThemes)

            val legacyUseDark = prefs[KEY_USE_DARK_THEME] ?: true
            val base = prefs[KEY_APPEARANCE_JSON]?.let { AppearanceSettings.fromJson(it) }
                ?: AppearanceSettings(
                    selectedPresetId = if (legacyUseDark) PresetThemeId.DARK_ORIGINAL else PresetThemeId.LIGHT
                )
            val currentAppearance = overlayLocalAnimationPrefs(base, prefs)
            val nextAppearance = appearanceTransform(currentAppearance).copy(unknownRemotePresetRaw = null)
            prefs.remove(KEY_UNKNOWN_REMOTE_PRESET_RAW)
            saveLocalAnimationPrefs(prefs, nextAppearance)
            prefs[KEY_APPEARANCE_JSON] = nextAppearance.toJson().toString()
            prefs[KEY_USE_DARK_THEME] = nextAppearance.selectedPresetId != PresetThemeId.LIGHT
            prefs[KEY_LOCAL_APPEARANCE_UPDATED_AT] = System.currentTimeMillis()
            result = buildStoreSettings(prefs)
        }
        return result
    }

    suspend fun savePrinter(address: String?, name: String?) {
        context.storeSettingsDataStore.edit { prefs ->
            if (address.isNullOrBlank()) {
                prefs.remove(KEY_PRINTER_ADDRESS)
                prefs.remove(KEY_PRINTER_NAME)
            } else {
                prefs[KEY_PRINTER_ADDRESS] = address
                prefs[KEY_PRINTER_NAME] = name ?: "Impresora térmica"
            }
        }
    }

    suspend fun toggleFavoriteProduct(productId: String): Boolean {
        val cleanId = productId.trim()
        if (cleanId.isEmpty()) return false
        var nowFavorite = false
        context.storeSettingsDataStore.edit { prefs ->
            val current = prefs[KEY_FAVORITE_PRODUCT_IDS].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            nowFavorite = if (cleanId in current) {
                current.remove(cleanId)
                false
            } else {
                current.add(cleanId)
                true
            }
            prefs[KEY_FAVORITE_PRODUCT_IDS] = current.joinToString(",")
        }
        return nowFavorite
    }

    companion object {
        private const val APPEARANCE_SYNC_GRACE_MS = 25_000L
        private const val APPEARANCE_CLOCK_TOLERANCE_MS = 1_500L

        private val KEY_STORE_NAME = stringPreferencesKey("store_name")
        private val KEY_STORE_SUBTITLE = stringPreferencesKey("store_subtitle")
        private val KEY_RECEIPT_FOOTER = stringPreferencesKey("receipt_footer")
        private val KEY_DEFAULT_MIN_STOCK = doublePreferencesKey("default_min_stock")
        private val KEY_EXPIRY_ALERT_DAYS = intPreferencesKey("expiry_alert_days")
        private val KEY_USE_DARK_THEME = booleanPreferencesKey("use_dark_theme")
        private val KEY_PRINTER_ADDRESS = stringPreferencesKey("printer_address")
        private val KEY_PRINTER_NAME = stringPreferencesKey("printer_name")

        private val KEY_STORE_PHONE = stringPreferencesKey("store_phone")
        private val KEY_STORE_ADDRESS = stringPreferencesKey("store_address")
        private val KEY_STORE_RUC = stringPreferencesKey("store_ruc")
        private val KEY_STORE_LOGO_URI = stringPreferencesKey("store_logo_uri")
        private val KEY_ENABLED_PAYMENT_METHODS = stringPreferencesKey("enabled_payment_methods")
        private val KEY_ALLOW_DISCOUNTS = booleanPreferencesKey("allow_discounts")
        private val KEY_MAX_DISCOUNT_PERCENT = intPreferencesKey("max_discount_percent")
        private val KEY_SHOW_LOGO_RECEIPT = booleanPreferencesKey("show_logo_receipt")
        private val KEY_TICKET_PAPER_WIDTH = stringPreferencesKey("ticket_paper_width")
        private val KEY_LOW_STOCK_ALERTS_ENABLED = booleanPreferencesKey("low_stock_alerts_enabled")
        private val KEY_EXPIRY_ALERTS_ENABLED = booleanPreferencesKey("expiry_alerts_enabled")
        private val KEY_APPEARANCE_JSON = stringPreferencesKey("appearance_json")
        private val KEY_CUSTOM_THEMES_JSON = stringPreferencesKey("custom_themes_json")
        private val KEY_LOCAL_APPEARANCE_UPDATED_AT = longPreferencesKey("local_appearance_updated_at")
        private val KEY_LAST_REMOTE_APPEARANCE_JSON = stringPreferencesKey("last_remote_appearance_json")
        private val KEY_LAST_REMOTE_CUSTOM_THEMES_JSON = stringPreferencesKey("last_remote_custom_themes_json")
        private val KEY_CURRENCY_CODE = stringPreferencesKey("currency_code")
        private val KEY_CURRENCY_MIGRATION_REVIEWED = booleanPreferencesKey("currency_migration_reviewed")
        private val KEY_DEVICE_ID = stringPreferencesKey("device_id")
        private val KEY_LAST_SYNCED_UID = stringPreferencesKey("last_synced_uid")
        private val KEY_INITIAL_CLOUD_SEEDED_UIDS = stringPreferencesKey("initial_cloud_seeded_uids")
        private val KEY_LAST_UPDATE_CHECK_MILLIS = stringPreferencesKey("last_update_check_millis")
        private val KEY_FAVORITE_PRODUCT_IDS = stringPreferencesKey("favorite_product_ids")

        // Local-only animated theme engine preferences (never overwritten or pushed to Firestore)
        private val KEY_LOCAL_ANIMATIONS_ENABLED = booleanPreferencesKey("local_animations_enabled")
        private val KEY_LOCAL_AMBIENT_EFFECTS_ENABLED = booleanPreferencesKey("local_ambient_effects_enabled")
        private val KEY_LOCAL_HEADER_ICON_ANIMATED = booleanPreferencesKey("local_header_icon_animated")
        private val KEY_LOCAL_EFFECT_INTENSITY = floatPreferencesKey("local_effect_intensity")
        private val KEY_LOCAL_PARTICLE_DENSITY = floatPreferencesKey("local_particle_density")
        private val KEY_LOCAL_ANIMATION_SPEED = floatPreferencesKey("local_animation_speed")
        private val KEY_LOCAL_REDUCE_ANIMATIONS = booleanPreferencesKey("local_reduce_animations")
        private val KEY_LOCAL_SEASONAL_SUGGESTIONS_ENABLED = booleanPreferencesKey("local_seasonal_suggestions_enabled")
        private val KEY_LOCAL_DISABLED_THEMES_ANIMATIONS = stringPreferencesKey("local_disabled_themes_animations")
        private val KEY_UNKNOWN_REMOTE_PRESET_RAW = stringPreferencesKey("unknown_remote_preset_raw")
    }
}
