package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.example.BuildConfig
import com.example.model.StoreSettings
import com.example.model.roundGuaranies
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class CloudSyncManager(
    context: Context,
    private val db: FirebaseFirestore,
    private val dao: MercadoDao,
    private val settingsManager: StoreSettingsManager
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val startStopMutex = Mutex()

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isNetworkAvailable = MutableStateFlow(checkCurrentConnectivity())
    val isNetworkAvailable: StateFlow<Boolean> = _isNetworkAvailable.asStateFlow()

    private val _syncStatus = MutableStateFlow(SyncStatus.OFFLINE)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _connectedDevices = MutableStateFlow<List<ConnectedDevice>>(emptyList())
    val connectedDevices: StateFlow<List<ConnectedDevice>> = _connectedDevices.asStateFlow()

    private val _appUpdateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val appUpdateInfo: StateFlow<AppUpdateInfo?> = _appUpdateInfo.asStateFlow()

    private val _syncErrorMessage = MutableStateFlow<String?>(null)
    val syncErrorMessage: StateFlow<String?> = _syncErrorMessage.asStateFlow()

    private val _isDeviceUnlinked = MutableStateFlow(false)
    val isDeviceUnlinked: StateFlow<Boolean> = _isDeviceUnlinked.asStateFlow()

    @Volatile
    private var activeUid: String? = null

    @Volatile
    private var activeDisplayName: String = "Daisy Mabel"

    @Volatile
    private var currentDeviceId: String = ""

    @Volatile
    private var isSeeding: Boolean = false

    @Volatile
    private var wasCurrentDeviceRegistered: Boolean = false

    private val registrations = mutableListOf<ListenerRegistration>()
    private val collectionHasPendingWrites = mutableMapOf<String, Boolean>()
    private val collectionInitialLoaded = mutableSetOf<String>()
    private val recentLocalProductSaves = ConcurrentHashMap<String, Long>()
    private val settingsPushMutex = Mutex()
    private var heartbeatJob: Job? = null

    private var networkCallbackRegistered = false
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isNetworkAvailable.value = true
            recomputeSyncStatus()
            scope.launch {
                val uid = activeUid ?: return@launch
                if (!settingsManager.isUidInitiallySeeded(uid)) {
                    seedLocalDataIfMissingInCloud(uid)
                }
                updateDevicePresence(uid = uid, online = true)
                checkForUpdates(manual = false)
            }
        }

        override fun onLost(network: Network) {
            val online = checkCurrentConnectivity()
            _isNetworkAvailable.value = online
            recomputeSyncStatus()
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val prev = _isNetworkAvailable.value
            val hasNet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            _isNetworkAvailable.value = hasNet
            recomputeSyncStatus()
            if (!prev && hasNet) {
                val uid = activeUid ?: return
                scope.launch {
                    updateDevicePresence(uid = uid, online = true)
                    checkForUpdates(manual = false)
                }
            }
        }
    }

    init {
        registerConnectivityCallback()
    }

    private fun registerConnectivityCallback() {
        val cm = connectivityManager ?: return
        if (networkCallbackRegistered) return
        runCatching {
            cm.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        }
    }

    private fun checkCurrentConnectivity(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun recomputeSyncStatus() {
        val online = _isNetworkAvailable.value
        val next = when {
            !online -> SyncStatus.OFFLINE
            isSeeding -> SyncStatus.SYNCING
            activeUid == null -> SyncStatus.OFFLINE
            collectionHasPendingWrites.values.any { it } -> SyncStatus.SYNCING
            collectionInitialLoaded.size < 7 -> SyncStatus.SYNCING
            else -> SyncStatus.SYNCED
        }
        val previous = _syncStatus.value
        _syncStatus.value = next
        val uid = activeUid
        if (previous != next && uid != null && next != SyncStatus.OFFLINE) {
            scope.launch {
                updateDevicePresence(uid = uid, online = true, statusOverride = next)
            }
        }
    }

    private fun startHeartbeatLoop(uid: String) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive) {
                delay(45_000L)
                if (activeUid != uid) break
                val online = checkCurrentConnectivity()
                if (_isNetworkAvailable.value != online) {
                    _isNetworkAvailable.value = online
                    recomputeSyncStatus()
                }
                if (online) {
                    updateDevicePresence(uid = uid, online = true)
                }
            }
        }
    }

    fun onAppForeground() {
        val uid = activeUid ?: return
        val online = checkCurrentConnectivity()
        _isNetworkAvailable.value = online
        recomputeSyncStatus()
        if (online) {
            scope.launch {
                updateDevicePresence(uid = uid, online = true)
                checkForUpdates(manual = false)
            }
        }
    }

    suspend fun startSync(uid: String, displayName: String) {
        startStopMutex.withLock {
            if (activeUid == uid && registrations.isNotEmpty()) {
                activeDisplayName = FirestoreSyncMappers.sanitizeDisplayName(displayName)
                updateDevicePresence(uid = uid, online = _isNetworkAvailable.value)
                if (heartbeatJob?.isActive != true) {
                    startHeartbeatLoop(uid)
                }
                return
            }

            clearListenersLocked()
            activeUid = uid
            activeDisplayName = FirestoreSyncMappers.sanitizeDisplayName(displayName)
            currentDeviceId = settingsManager.getOrCreateDeviceId()
            _isDeviceUnlinked.value = false
            wasCurrentDeviceRegistered = false

            val previousUid = settingsManager.getLastSyncedUid()
            if (previousUid != null && previousUid != uid) {
                // Prevent cross-account local Room data leakage on shared device
                dao.clearAllUserData()
            }
            settingsManager.setLastSyncedUid(uid)

            recomputeSyncStatus()

            // One-time safe migration of any pre-existing local Room records into user's cloud workspace
            if (_isNetworkAvailable.value && !settingsManager.isUidInitiallySeeded(uid)) {
                seedLocalDataIfMissingInCloud(uid)
            }

            attachRealtimeListeners(uid)
            updateDevicePresence(
                uid = uid,
                online = _isNetworkAvailable.value,
                allowRegisterIfUnlinked = true
            )
            startHeartbeatLoop(uid)
            if (_isNetworkAvailable.value) {
                checkForUpdates(manual = false)
            }
        }
    }

    suspend fun stopSync() {
        startStopMutex.withLock {
            val uid = activeUid
            heartbeatJob?.cancel()
            heartbeatJob = null
            if (uid != null && _isNetworkAvailable.value && currentDeviceId.isNotBlank() && !_isDeviceUnlinked.value) {
                runCatching {
                    val devRef = db.collection("users").document(uid)
                        .collection("devices").document(currentDeviceId)
                    withTimeoutOrNull(1200L) {
                        val exists = runCatching { docExistsLocallyOrOnServer(devRef) }.getOrDefault(false)
                        if (exists) {
                            devRef.update(
                                mapOf(
                                    "isOnline" to false,
                                    "syncStatus" to SyncStatus.OFFLINE.wireValue,
                                    "lastSeenAtMillis" to System.currentTimeMillis(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).awaitTask()
                        }
                    }
                }
            }
            clearListenersLocked()
            activeUid = null
            wasCurrentDeviceRegistered = false
            _isDeviceUnlinked.value = false
            _connectedDevices.value = emptyList()
            _syncStatus.value = SyncStatus.OFFLINE
        }
    }

    private fun clearListenersLocked() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        registrations.forEach { runCatching { it.remove() } }
        registrations.clear()
        collectionHasPendingWrites.clear()
        collectionInitialLoaded.clear()
    }

    private suspend fun seedLocalDataIfMissingInCloud(uid: String) {
        if (isSeeding) return
        isSeeding = true
        recomputeSyncStatus()
        try {
            val userDoc = db.collection("users").document(uid)

            val localProducts = dao.getAllProducts()
            val localTransactions = dao.getAllTransactions()
            val localCustomers = dao.getAllCustomers()
            val localSuppliers = dao.getAllSuppliers()
            val localAuditLogs = dao.getAllAuditLogs()
            val localCategories = dao.getAllCustomCategories()
            val localTemplates = dao.getAllCustomQuickTemplates()
            val localSettings = settingsManager.settingsFlow.first()

            val operations = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()

            suspend fun existingIds(col: String): Set<String> =
                userDoc.collection(col).get().awaitTask().documents.map { it.id }.toSet()

            if (localProducts.isNotEmpty()) {
                val remoteIds = existingIds("products")
                localProducts.filter { it.id !in remoteIds }.forEach { entity ->
                    operations += userDoc.collection("products").document(entity.id) to
                        FirestoreSyncMappers.productToCreateMap(entity, uid)
                }
            }
            if (localTransactions.isNotEmpty()) {
                val remoteIds = existingIds("transactions")
                localTransactions.filter { it.id !in remoteIds }.forEach { entity ->
                    operations += userDoc.collection("transactions").document(entity.id) to
                        FirestoreSyncMappers.transactionToCreateMap(entity, uid)
                }
            }
            if (localCustomers.isNotEmpty()) {
                val remoteIds = existingIds("customers")
                localCustomers.filter { it.id !in remoteIds }.forEach { entity ->
                    operations += userDoc.collection("customers").document(entity.id) to
                        FirestoreSyncMappers.customerToCreateMap(entity, uid)
                }
            }
            if (localSuppliers.isNotEmpty()) {
                val remoteIds = existingIds("suppliers")
                localSuppliers.filter { it.id !in remoteIds }.forEach { entity ->
                    operations += userDoc.collection("suppliers").document(entity.id) to
                        FirestoreSyncMappers.supplierToCreateMap(entity, uid)
                }
            }
            if (localAuditLogs.isNotEmpty()) {
                val remoteIds = existingIds("audit_logs")
                localAuditLogs.filter { it.id !in remoteIds }.forEach { entity ->
                    operations += userDoc.collection("audit_logs").document(entity.id) to
                        FirestoreSyncMappers.auditLogToCreateMap(entity, uid)
                }
            }
            if (localCategories.isNotEmpty()) {
                val remoteIds = existingIds("custom_categories")
                localCategories.filter { it.id !in remoteIds }.forEach { entity ->
                    operations += userDoc.collection("custom_categories").document(entity.id) to
                        FirestoreSyncMappers.customCategoryToCreateMap(entity, uid)
                }
            }
            if (localTemplates.isNotEmpty()) {
                val remoteIds = existingIds("custom_quick_templates")
                localTemplates.filter { it.id !in remoteIds }.forEach { entity ->
                    operations += userDoc.collection("custom_quick_templates").document(entity.id) to
                        FirestoreSyncMappers.customTemplateToCreateMap(entity, uid)
                }
            }

            val mainConfigRef = userDoc.collection("store_config").document("main")
            val mainConfigSnap = mainConfigRef.get().awaitTask()
            if (!mainConfigSnap.exists()) {
                val configData = FirestoreSyncMappers.storeSettingsToFieldsMap(localSettings).toMutableMap()
                configData["userId"] = uid
                configData["createdAt"] = FieldValue.serverTimestamp()
                configData["updatedAt"] = FieldValue.serverTimestamp()
                operations += mainConfigRef to configData
            }

            operations.chunked(380).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, map) -> batch.set(ref, map) }
                batch.commit().awaitTask()
            }

            settingsManager.markUidInitiallySeeded(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _syncErrorMessage.value = handleFirestoreError(e, OperationType.WRITE, "users/$uid/seed")
        } finally {
            isSeeding = false
            recomputeSyncStatus()
        }
    }

    private fun attachRealtimeListeners(uid: String) {
        val userDoc = db.collection("users").document(uid)

        // 1. Products
        registrations += userDoc.collection("products")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    _syncErrorMessage.value = handleFirestoreError(error, OperationType.LIST, "users/$uid/products")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                collectionInitialLoaded += "products"
                collectionHasPendingWrites["products"] = snapshot.metadata.hasPendingWrites()
                recomputeSyncStatus()

                scope.launch {
                    val existing = dao.getAllProducts().associateBy { it.id }
                    val remoteDocs = snapshot.documents
                    val remoteIds = remoteDocs.map { it.id }.toSet()
                    val toUpsert = mutableListOf<ProductEntity>()
                    remoteDocs.forEach { doc ->
                        if (doc.metadata.hasPendingWrites()) return@forEach
                        val parsed = FirestoreSyncMappers.snapshotToProductEntity(doc) ?: return@forEach
                        val local = existing[parsed.id]
                        if (local == null) {
                            toUpsert += parsed
                        } else if (!doc.metadata.isFromCache) {
                            val recentLocalTs = recentLocalProductSaves[parsed.id] ?: 0L
                            if (parsed.updatedAtMillis > local.updatedAtMillis &&
                                parsed.updatedAtMillis > recentLocalTs
                            ) {
                                val keepLocalGalleryImage = parsed.imageUrl.isNullOrBlank() &&
                                    ProductImageStorage.isLocalAppImageUri(local.imageUrl) &&
                                    ProductImageStorage.localFileFromUri(local.imageUrl)?.exists() == true
                                toUpsert += if (keepLocalGalleryImage) {
                                    parsed.copy(imageUrl = local.imageUrl)
                                } else {
                                    parsed
                                }
                            }
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.upsertProducts(toUpsert)
                    if (!snapshot.metadata.hasPendingWrites() && !snapshot.metadata.isFromCache) {
                        val graceCutoff = System.currentTimeMillis() - 20_000L
                        existing.keys.filter { id ->
                            id !in remoteIds && (recentLocalProductSaves[id] ?: 0L) < graceCutoff
                        }.forEach { removedId ->
                            dao.deleteProductById(removedId)
                        }
                    }
                }
            }

        // 2. Transactions
        registrations += userDoc.collection("transactions")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    _syncErrorMessage.value = handleFirestoreError(error, OperationType.LIST, "users/$uid/transactions")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                collectionInitialLoaded += "transactions"
                collectionHasPendingWrites["transactions"] = snapshot.metadata.hasPendingWrites()
                recomputeSyncStatus()

                scope.launch {
                    val existing = dao.getAllTransactions().associateBy { it.id }
                    val existingOpIds = existing.values
                        .mapNotNull { it.operationId.takeIf { op -> op.isNotBlank() }?.let { op -> op to it.id } }
                        .toMap()
                    val remoteDocs = snapshot.documents
                    val remoteIds = remoteDocs.map { it.id }.toSet()
                    val toUpsert = mutableListOf<TransactionEntity>()
                    remoteDocs.forEach { doc ->
                        val parsed = FirestoreSyncMappers.snapshotToTransactionEntity(doc) ?: return@forEach
                        val existingIdForOp = parsed.operationId.takeIf { it.isNotBlank() }?.let { existingOpIds[it] }
                        if (existingIdForOp != null && existingIdForOp != parsed.id) {
                            return@forEach
                        }
                        val local = existing[parsed.id]
                        if (local == null || !doc.metadata.hasPendingWrites()) {
                            toUpsert += parsed
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.insertTransactions(toUpsert)
                    if (!snapshot.metadata.hasPendingWrites()) {
                        existing.keys.filter { it !in remoteIds }.forEach { removedId ->
                            dao.deleteTransactionById(removedId)
                        }
                    }
                }
            }

        // 3. Customers
        registrations += userDoc.collection("customers")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    _syncErrorMessage.value = handleFirestoreError(error, OperationType.LIST, "users/$uid/customers")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                collectionInitialLoaded += "customers"
                collectionHasPendingWrites["customers"] = snapshot.metadata.hasPendingWrites()
                recomputeSyncStatus()

                scope.launch {
                    val existing = dao.getAllCustomers().associateBy { it.id }
                    val remoteDocs = snapshot.documents
                    val remoteIds = remoteDocs.map { it.id }.toSet()
                    val toUpsert = mutableListOf<CustomerEntity>()
                    remoteDocs.forEach { doc ->
                        val parsed = FirestoreSyncMappers.snapshotToCustomerEntity(doc) ?: return@forEach
                        val local = existing[parsed.id]
                        if (local == null || (!doc.metadata.hasPendingWrites() && parsed.updatedAtMillis >= local.updatedAtMillis)) {
                            toUpsert += parsed
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.upsertCustomers(toUpsert)
                    if (!snapshot.metadata.hasPendingWrites()) {
                        existing.keys.filter { it !in remoteIds }.forEach { removedId ->
                            dao.deleteCustomerById(removedId)
                        }
                    }
                }
            }

        // 4. Suppliers
        registrations += userDoc.collection("suppliers")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    _syncErrorMessage.value = handleFirestoreError(error, OperationType.LIST, "users/$uid/suppliers")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                collectionInitialLoaded += "suppliers"
                collectionHasPendingWrites["suppliers"] = snapshot.metadata.hasPendingWrites()
                recomputeSyncStatus()

                scope.launch {
                    val existing = dao.getAllSuppliers().associateBy { it.id }
                    val remoteDocs = snapshot.documents
                    val remoteIds = remoteDocs.map { it.id }.toSet()
                    val toUpsert = mutableListOf<SupplierEntity>()
                    remoteDocs.forEach { doc ->
                        val parsed = FirestoreSyncMappers.snapshotToSupplierEntity(doc) ?: return@forEach
                        val local = existing[parsed.id]
                        if (local == null || (!doc.metadata.hasPendingWrites() && parsed.updatedAtMillis >= local.updatedAtMillis)) {
                            toUpsert += parsed
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.upsertSuppliers(toUpsert)
                    if (!snapshot.metadata.hasPendingWrites()) {
                        existing.keys.filter { it !in remoteIds }.forEach { removedId ->
                            dao.deleteSupplierById(removedId)
                        }
                    }
                }
            }

        // 5. Audit Logs
        registrations += userDoc.collection("audit_logs")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    _syncErrorMessage.value = handleFirestoreError(error, OperationType.LIST, "users/$uid/audit_logs")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                collectionInitialLoaded += "audit_logs"
                collectionHasPendingWrites["audit_logs"] = snapshot.metadata.hasPendingWrites()
                recomputeSyncStatus()

                scope.launch {
                    val remoteLogs = snapshot.documents.mapNotNull { FirestoreSyncMappers.snapshotToAuditLogEntity(it) }
                    if (remoteLogs.isNotEmpty()) dao.insertAuditLogs(remoteLogs)
                }
            }

        // 6. Custom Categories
        registrations += userDoc.collection("custom_categories")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    _syncErrorMessage.value = handleFirestoreError(error, OperationType.LIST, "users/$uid/custom_categories")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                collectionInitialLoaded += "custom_categories"
                collectionHasPendingWrites["custom_categories"] = snapshot.metadata.hasPendingWrites()
                recomputeSyncStatus()

                scope.launch {
                    val existingIds = dao.getAllCustomCategories().map { it.id }.toSet()
                    val remoteCats = snapshot.documents.mapNotNull { FirestoreSyncMappers.snapshotToCustomCategoryEntity(it) }
                    val remoteIds = remoteCats.map { it.id }.toSet()
                    if (remoteCats.isNotEmpty()) dao.upsertCustomCategories(remoteCats)
                    if (!snapshot.metadata.hasPendingWrites()) {
                        existingIds.filter { it !in remoteIds }.forEach { dao.deleteCustomCategoryById(it) }
                    }
                }
            }

        // 7. Custom Quick Templates
        registrations += userDoc.collection("custom_quick_templates")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    _syncErrorMessage.value = handleFirestoreError(error, OperationType.LIST, "users/$uid/custom_quick_templates")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                collectionInitialLoaded += "custom_quick_templates"
                collectionHasPendingWrites["custom_quick_templates"] = snapshot.metadata.hasPendingWrites()
                recomputeSyncStatus()

                scope.launch {
                    val existingIds = dao.getAllCustomQuickTemplates().map { it.id }.toSet()
                    val remoteTpls = snapshot.documents.mapNotNull { FirestoreSyncMappers.snapshotToCustomQuickTemplateEntity(it) }
                    val remoteIds = remoteTpls.map { it.id }.toSet()
                    if (remoteTpls.isNotEmpty()) dao.upsertCustomQuickTemplates(remoteTpls)
                    if (!snapshot.metadata.hasPendingWrites()) {
                        existingIds.filter { it !in remoteIds }.forEach { dao.deleteCustomQuickTemplateById(it) }
                    }
                }
            }

        // 8. Store Config (shared settings across all devices)
        registrations += userDoc.collection("store_config").document("main")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    _syncErrorMessage.value = handleFirestoreError(error, OperationType.GET, "users/$uid/store_config/main")
                    return@addSnapshotListener
                }
                val data = snapshot?.data ?: return@addSnapshotListener
                if (!snapshot.metadata.hasPendingWrites()) {
                    val isFromCache = snapshot.metadata.isFromCache
                    val remoteUpdatedAtMillis = snapshot
                        .getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.toDate()?.time ?: 0L
                    scope.launch {
                        settingsManager.applyRemoteStoreConfig(
                            data = data,
                            isFromCache = isFromCache,
                            remoteUpdatedAtMillis = remoteUpdatedAtMillis
                        )
                    }
                }
            }

        // 9. Connected Devices
        registrations += userDoc.collection("devices")
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    _syncErrorMessage.value = handleFirestoreError(error, OperationType.LIST, "users/$uid/devices")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val devices = snapshot.documents
                    .mapNotNull { FirestoreSyncMappers.snapshotToConnectedDevice(it, currentDeviceId) }
                    .sortedWith(
                        compareByDescending<ConnectedDevice> { it.isCurrentDevice }
                            .thenByDescending { it.isOnline }
                            .thenByDescending { it.lastSeenAtMillis }
                    )
                val containsCurrentDevice = devices.any { it.isCurrentDevice }
                if (containsCurrentDevice) {
                    wasCurrentDeviceRegistered = true
                    _isDeviceUnlinked.value = false
                } else if (wasCurrentDeviceRegistered && !snapshot.metadata.hasPendingWrites() && !snapshot.metadata.isFromCache) {
                    // Device was unlinked/deleted remotely (e.g. from PC): handle cleanly without errors
                    wasCurrentDeviceRegistered = false
                    _isDeviceUnlinked.value = true
                }
                _connectedDevices.value = devices
            }

        // 10. Store Release Target + Global Android Version Metadata
        registrations += userDoc.collection("store_config").document("app_release")
            .addSnapshotListener { _, error ->
                if (error == null && _isNetworkAvailable.value) {
                    scope.launch { checkForUpdates(manual = false) }
                }
            }

        registrations += db.collection("app_config").document("android")
            .addSnapshotListener { _, error ->
                if (error == null && _isNetworkAvailable.value) {
                    scope.launch { checkForUpdates(manual = false) }
                }
            }
    }

    private suspend fun fetchServerOrCache(docRef: DocumentReference): DocumentSnapshot? {
        if (_isNetworkAvailable.value) {
            val serverSnap = runCatching {
                withTimeoutOrNull(4000L) {
                    docRef.get(Source.SERVER).awaitTask()
                }
            }.getOrNull()
            if (serverSnap != null) return serverSnap
        }
        return runCatching {
            docRef.get(Source.CACHE).awaitTask()
        }.getOrNull()
    }

    suspend fun forceSyncNow(): Result<Unit> {
        val uid = activeUid ?: return Result.failure(
            IllegalStateException("Conecta una cuenta Google en Configuración para sincronizar dispositivos.")
        )
        if (!_isNetworkAvailable.value) {
            recomputeSyncStatus()
            return Result.failure(IllegalStateException("Sin conexión a internet. Los cambios están guardados localmente."))
        }
        return try {
            _syncStatus.value = SyncStatus.SYNCING
            _isDeviceUnlinked.value = false
            if (!settingsManager.isUidInitiallySeeded(uid)) {
                seedLocalDataIfMissingInCloud(uid)
            }
            updateDevicePresence(
                uid = uid,
                online = true,
                statusOverride = SyncStatus.SYNCING,
                allowRegisterIfUnlinked = true
            )
            withTimeoutOrNull(4000L) {
                db.waitForPendingWrites().awaitTask()
            }
            checkForUpdates(manual = true)
            updateDevicePresence(
                uid = uid,
                online = true,
                statusOverride = SyncStatus.SYNCED,
                allowRegisterIfUnlinked = true
            )
            _syncErrorMessage.value = null
            recomputeSyncStatus()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = handleFirestoreError(e, OperationType.WRITE, "users/$uid/forceSync")
            _syncErrorMessage.value = msg
            recomputeSyncStatus()
            Result.failure(e)
        }
    }

    suspend fun checkForUpdates(manual: Boolean = false): AppUpdateInfo {
        val now = System.currentTimeMillis()
        settingsManager.recordUpdateCheck(now)
        val localCode = BuildConfig.VERSION_CODE
        val localName = BuildConfig.VERSION_NAME

        var latestCode = localCode
        var latestName = localName
        var releaseNotes = ""
        var downloadUrl = ""
        var sha256 = ""
        var fileSizeBytes = 0L
        var mandatory = false
        var sourceLabel = "Estás al día (v$localName)"

        val uid = activeUid
        val hasFirebaseSession = uid != null && runCatching { FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)
        if (uid != null && hasFirebaseSession && _isNetworkAvailable.value) {
            val releaseDoc = fetchServerOrCache(
                db.collection("users").document(uid)
                    .collection("store_config").document("app_release")
            )
            val selectedDoc = if (releaseDoc != null && releaseDoc.exists()) {
                releaseDoc
            } else {
                val globalDoc = fetchServerOrCache(db.collection("app_config").document("android"))
                if (globalDoc != null && globalDoc.exists()) globalDoc else null
            }

            if (selectedDoc != null && selectedDoc.exists()) {
                val rawCode = (selectedDoc.get("latestVersionCode") as? Number)?.toInt() ?: 0
                val rawName = selectedDoc.getString("latestVersionName").orEmpty().trim()
                if (rawCode > 0) {
                    latestCode = rawCode
                    latestName = rawName.ifBlank { "$rawCode" }
                }
                releaseNotes = selectedDoc.getString("releaseNotes").orEmpty().trim()
                downloadUrl = selectedDoc.getString("downloadUrl").orEmpty().trim()
                sha256 = selectedDoc.getString("sha256").orEmpty().trim()
                fileSizeBytes = (selectedDoc.get("fileSizeBytes") as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                mandatory = selectedDoc.getBoolean("mandatoryUpdate") ?: false
                sourceLabel = if (selectedDoc === releaseDoc) {
                    "Actualización del negocio"
                } else {
                    "Canal oficial Ñande Mercadito"
                }
            }
        }

        val info = AppUpdateInfo(
            localVersionCode = localCode,
            localVersionName = localName,
            latestVersionCode = latestCode,
            latestVersionName = latestName,
            releaseNotes = releaseNotes,
            downloadUrl = downloadUrl,
            sha256 = sha256,
            fileSizeBytes = fileSizeBytes,
            mandatoryUpdate = mandatory,
            sourceLabel = sourceLabel,
            peerOutdatedCount = 0,
            peerNewerVersionName = null,
            checkedAtMillis = now
        )
        _appUpdateInfo.value = info
        return info
    }

    private suspend fun updateDevicePresence(
        uid: String,
        online: Boolean,
        statusOverride: SyncStatus? = null,
        allowRegisterIfUnlinked: Boolean = false
    ) {
        if (_isDeviceUnlinked.value && !allowRegisterIfUnlinked) return
        if (currentDeviceId.isBlank()) {
            currentDeviceId = settingsManager.getOrCreateDeviceId()
        }
        val effectiveStatus = statusOverride ?: _syncStatus.value
        val docRef = db.collection("users").document(uid)
            .collection("devices").document(currentDeviceId)

        val updateMap = mapOf(
            "deviceName" to FirestoreSyncMappers.buildDeviceDisplayName(),
            "userName" to activeDisplayName,
            "platform" to "ANDROID",
            "appVersionName" to BuildConfig.VERSION_NAME.take(40),
            "appVersionCode" to BuildConfig.VERSION_CODE.coerceAtLeast(1),
            "isOnline" to online,
            "syncStatus" to effectiveStatus.wireValue,
            "lastSeenAtMillis" to System.currentTimeMillis(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        runCatching {
            upsertDocumentPreservingCreatedAt(docRef, uid, updateMap)
            wasCurrentDeviceRegistered = true
            _isDeviceUnlinked.value = false
        }
    }

    private suspend fun docExistsLocallyOrOnServer(docRef: DocumentReference): Boolean {
        val cached = runCatching { docRef.get(Source.CACHE).awaitTask().exists() }.getOrDefault(false)
        if (cached) return true
        if (!_isNetworkAvailable.value) return false
        return runCatching {
            withTimeoutOrNull(2000L) { docRef.get().awaitTask().exists() } ?: false
        }.getOrDefault(false)
    }

    private suspend fun upsertDocumentPreservingCreatedAt(
        docRef: DocumentReference,
        uid: String,
        fieldsWithoutCreatedAt: Map<String, Any>
    ) {
        val exists = docExistsLocallyOrOnServer(docRef)
        if (exists) {
            try {
                val updateTask = docRef.update(fieldsWithoutCreatedAt)
                if (_isNetworkAvailable.value) {
                    withTimeoutOrNull(6000L) { updateTask.awaitTask() }
                }
                return
            } catch (e: FirebaseFirestoreException) {
                if (e.code != FirebaseFirestoreException.Code.NOT_FOUND) throw e
            }
        }
        val createMap = fieldsWithoutCreatedAt.toMutableMap().apply {
            put("userId", uid)
            put("createdAt", FieldValue.serverTimestamp())
        }
        val createTask = docRef.set(createMap)
        if (_isNetworkAvailable.value) {
            withTimeoutOrNull(6000L) { createTask.awaitTask() }
        }
    }

    private suspend fun commitTaskOrQueue(task: Task<Void>, operationType: OperationType, path: String) {
        try {
            if (_isNetworkAvailable.value) {
                withTimeoutOrNull(6000L) { task.awaitTask() }
            }
            _syncErrorMessage.value = null
            recomputeSyncStatus()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _syncErrorMessage.value = handleFirestoreError(e, operationType, path)
            recomputeSyncStatus()
        }
    }

    // ---- Cloud Push Operations called by Repository / ViewModel ----

    suspend fun pushProductSave(entity: ProductEntity, isNew: Boolean, auditLog: AuditLogEntity) {
        recentLocalProductSaves[entity.id] = entity.updatedAtMillis
        val uid = activeUid ?: return
        val userDoc = db.collection("users").document(uid)
        val prodRef = userDoc.collection("products").document(entity.id)
        val auditRef = userDoc.collection("audit_logs").document(auditLog.id)
        val exists = !isNew && docExistsLocallyOrOnServer(prodRef)

        val batch = db.batch()
        if (exists) {
            batch.update(prodRef, FirestoreSyncMappers.productToUpdateMap(entity))
        } else {
            batch.set(prodRef, FirestoreSyncMappers.productToCreateMap(entity, uid))
        }
        batch.set(auditRef, FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid))

        try {
            if (_isNetworkAvailable.value) {
                withTimeoutOrNull(6000L) { batch.commit().awaitTask() }
            }
            _syncErrorMessage.value = null
            recomputeSyncStatus()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (exists && e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                val createBatch = db.batch()
                createBatch.set(prodRef, FirestoreSyncMappers.productToCreateMap(entity, uid))
                createBatch.set(auditRef, FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid))
                commitTaskOrQueue(
                    createBatch.commit(),
                    OperationType.CREATE,
                    "users/$uid/products/${entity.id}"
                )
            } else {
                _syncErrorMessage.value = handleFirestoreError(
                    e,
                    if (exists) OperationType.UPDATE else OperationType.CREATE,
                    "users/$uid/products/${entity.id}"
                )
                recomputeSyncStatus()
            }
        } catch (e: Exception) {
            _syncErrorMessage.value = handleFirestoreError(
                e,
                if (exists) OperationType.UPDATE else OperationType.CREATE,
                "users/$uid/products/${entity.id}"
            )
            recomputeSyncStatus()
        }
    }

    suspend fun pushProductDelete(productId: String, auditLog: AuditLogEntity) {
        val uid = activeUid ?: return
        val userDoc = db.collection("users").document(uid)
        val batch = db.batch()
        batch.delete(userDoc.collection("products").document(productId))
        batch.set(
            userDoc.collection("audit_logs").document(auditLog.id),
            FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid)
        )
        commitTaskOrQueue(batch.commit(), OperationType.DELETE, "users/$uid/products/$productId")
    }

    suspend fun pushSaleAtomic(
        transaction: TransactionEntity,
        stockDeltas: List<Pair<String, Double>>,
        creditCustomerId: String?,
        creditDelta: Double,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        val uid = activeUid ?: return
        val userDoc = db.collection("users").document(uid)
        val batch: WriteBatch = db.batch()

        batch.set(
            userDoc.collection("transactions").document(transaction.id),
            FirestoreSyncMappers.transactionToCreateMap(transaction, uid)
        )
        batch.set(
            userDoc.collection("audit_logs").document(auditLog.id),
            FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid)
        )

        val aggregatedDeltas = stockDeltas
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, quantities) -> quantities.sum() }
        aggregatedDeltas.forEach { (productId, qtySold) ->
            val prodRef = userDoc.collection("products").document(productId)
            if (docExistsLocallyOrOnServer(prodRef)) {
                batch.update(
                    prodRef,
                    mapOf(
                        "stock" to FieldValue.increment(-qtySold),
                        "clientUpdatedAtMillis" to nowMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        if (!creditCustomerId.isNullOrBlank() && creditDelta > 0.0) {
            val custRef = userDoc.collection("customers").document(creditCustomerId)
            if (docExistsLocallyOrOnServer(custRef)) {
                batch.update(
                    custRef,
                    mapOf(
                        "totalDebt" to FieldValue.increment(roundGuaranies(creditDelta)),
                        "clientUpdatedAtMillis" to nowMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        commitTaskOrQueue(batch.commit(), OperationType.CREATE, "users/$uid/transactions/${transaction.id}")
    }

    suspend fun pushReturnAtomic(
        originalSaleId: String,
        returnTransaction: TransactionEntity,
        stockRestores: List<Pair<String, Double>>,
        creditCustomerId: String?,
        creditReduction: Double,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        val uid = activeUid ?: return
        val userDoc = db.collection("users").document(uid)
        val origRef = userDoc.collection("transactions").document(originalSaleId)
        val retRef = userDoc.collection("transactions").document(returnTransaction.id)
        val auditRef = userDoc.collection("audit_logs").document(auditLog.id)
        val aggregatedRestores = stockRestores
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, quantities) -> quantities.sum() }
        val custRef = creditCustomerId?.takeIf { it.isNotBlank() && creditReduction > 0.0 }
            ?.let { userDoc.collection("customers").document(it) }

        if (_isNetworkAvailable.value) {
            try {
                withTimeoutOrNull(4500L) {
                    db.runTransaction { tx ->
                        // 1. All Firestore reads first
                        val origSnap = tx.get(origRef)
                        if (origSnap.exists() && origSnap.getBoolean("isReturned") == true) {
                            return@runTransaction null
                        }
                        val prodSnaps = aggregatedRestores.keys.associateWith { productId ->
                            tx.get(userDoc.collection("products").document(productId))
                        }
                        val custSnap = custRef?.let { tx.get(it) }

                        // 2. All Firestore writes after reads
                        if (origSnap.exists()) {
                            tx.update(
                                origRef,
                                mapOf(
                                    "isReturned" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        tx.set(
                            retRef,
                            FirestoreSyncMappers.transactionToCreateMap(returnTransaction, uid)
                        )
                        tx.set(
                            auditRef,
                            FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid)
                        )
                        aggregatedRestores.forEach { (productId, qtyAdded) ->
                            val prodSnap = prodSnaps[productId]
                            if (prodSnap != null && prodSnap.exists()) {
                                val currentStock = (prodSnap.get("stock") as? Number)?.toDouble() ?: 0.0
                                val nextStock = (currentStock + qtyAdded).coerceIn(-1_000_000.0, 1_000_000.0)
                                tx.update(
                                    prodSnap.reference,
                                    mapOf(
                                        "stock" to nextStock,
                                        "clientUpdatedAtMillis" to nowMillis,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }
                        if (custRef != null && custSnap != null && custSnap.exists()) {
                            val currentDebt = (custSnap.get("totalDebt") as? Number)?.toDouble() ?: 0.0
                            val clampedDebt = maxOf(0.0, roundGuaranies(currentDebt - creditReduction))
                            tx.update(
                                custRef,
                                mapOf(
                                    "totalDebt" to clampedDebt,
                                    "clientUpdatedAtMillis" to nowMillis,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        null
                    }.awaitTask()
                }
                _syncErrorMessage.value = null
                recomputeSyncStatus()
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_isNetworkAvailable.value) {
                    _syncErrorMessage.value = handleFirestoreError(e, OperationType.UPDATE, "users/$uid/transactions/$originalSaleId")
                }
            }
        }

        // Offline queued fallback (respects firestore.rules constraints, including totalDebt >= 0)
        val batch = db.batch()
        if (docExistsLocallyOrOnServer(origRef)) {
            batch.update(
                origRef,
                mapOf(
                    "isReturned" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.set(
            retRef,
            FirestoreSyncMappers.transactionToCreateMap(returnTransaction, uid)
        )
        batch.set(
            auditRef,
            FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid)
        )
        aggregatedRestores.forEach { (productId, qtyAdded) ->
            val prodRef = userDoc.collection("products").document(productId)
            if (docExistsLocallyOrOnServer(prodRef)) {
                batch.update(
                    prodRef,
                    mapOf(
                        "stock" to FieldValue.increment(qtyAdded),
                        "clientUpdatedAtMillis" to nowMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
        if (custRef != null && docExistsLocallyOrOnServer(custRef)) {
            val cachedCustomerDebt = dao.getCustomerById(custRef.id)?.totalDebt
            if (cachedCustomerDebt != null) {
                val clampedDebt = maxOf(0.0, roundGuaranies(cachedCustomerDebt))
                batch.update(
                    custRef,
                    mapOf(
                        "totalDebt" to clampedDebt,
                        "clientUpdatedAtMillis" to nowMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    custRef,
                    mapOf(
                        "totalDebt" to 0.0,
                        "clientUpdatedAtMillis" to nowMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        commitTaskOrQueue(batch.commit(), OperationType.UPDATE, "users/$uid/transactions/$originalSaleId")
    }

    suspend fun pushExpense(transaction: TransactionEntity, auditLog: AuditLogEntity) {
        val uid = activeUid ?: return
        val userDoc = db.collection("users").document(uid)
        val batch = db.batch()
        batch.set(
            userDoc.collection("transactions").document(transaction.id),
            FirestoreSyncMappers.transactionToCreateMap(transaction, uid)
        )
        batch.set(
            userDoc.collection("audit_logs").document(auditLog.id),
            FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid)
        )
        commitTaskOrQueue(batch.commit(), OperationType.CREATE, "users/$uid/transactions/${transaction.id}")
    }

    suspend fun pushTransactionDelete(transactionId: String) {
        val uid = activeUid ?: return
        val ref = db.collection("users").document(uid).collection("transactions").document(transactionId)
        commitTaskOrQueue(ref.delete(), OperationType.DELETE, "users/$uid/transactions/$transactionId")
    }

    suspend fun pushCustomerSave(entity: CustomerEntity, isNew: Boolean) {
        val uid = activeUid ?: return
        val ref = db.collection("users").document(uid).collection("customers").document(entity.id)
        val exists = !isNew && docExistsLocallyOrOnServer(ref)
        val task = if (exists) {
            ref.update(FirestoreSyncMappers.customerToUpdateMap(entity))
        } else {
            ref.set(FirestoreSyncMappers.customerToCreateMap(entity, uid))
        }
        commitTaskOrQueue(
            task,
            if (exists) OperationType.UPDATE else OperationType.CREATE,
            "users/$uid/customers/${entity.id}"
        )
    }

    suspend fun pushDebtPaymentAtomic(
        transaction: TransactionEntity,
        customerId: String,
        paidAmount: Double,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        val uid = activeUid ?: return
        val userDoc = db.collection("users").document(uid)
        val batch = db.batch()
        batch.set(
            userDoc.collection("transactions").document(transaction.id),
            FirestoreSyncMappers.transactionToCreateMap(transaction, uid)
        )
        batch.set(
            userDoc.collection("audit_logs").document(auditLog.id),
            FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid)
        )
        val custRef = userDoc.collection("customers").document(customerId)
        if (docExistsLocallyOrOnServer(custRef)) {
            batch.update(
                custRef,
                mapOf(
                    "totalDebt" to FieldValue.increment(-roundGuaranies(paidAmount)),
                    "clientUpdatedAtMillis" to nowMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        commitTaskOrQueue(batch.commit(), OperationType.UPDATE, "users/$uid/customers/$customerId")
    }

    suspend fun pushCustomerDelete(customerId: String) {
        val uid = activeUid ?: return
        val ref = db.collection("users").document(uid).collection("customers").document(customerId)
        commitTaskOrQueue(ref.delete(), OperationType.DELETE, "users/$uid/customers/$customerId")
    }

    suspend fun pushSupplierSave(entity: SupplierEntity, isNew: Boolean) {
        val uid = activeUid ?: return
        val ref = db.collection("users").document(uid).collection("suppliers").document(entity.id)
        val exists = !isNew && docExistsLocallyOrOnServer(ref)
        val task = if (exists) {
            ref.update(FirestoreSyncMappers.supplierToUpdateMap(entity))
        } else {
            ref.set(FirestoreSyncMappers.supplierToCreateMap(entity, uid))
        }
        commitTaskOrQueue(
            task,
            if (exists) OperationType.UPDATE else OperationType.CREATE,
            "users/$uid/suppliers/${entity.id}"
        )
    }

    suspend fun pushPurchaseStockEntryAtomic(
        purchaseTransaction: TransactionEntity,
        productId: String,
        addedQuantity: Double,
        newCostPrice: Double,
        entryDateMillis: Long,
        supplierId: String?,
        supplierName: String?,
        supplierDebtDelta: Double?,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        val uid = activeUid ?: return
        val userDoc = db.collection("users").document(uid)
        val batch = db.batch()

        batch.set(
            userDoc.collection("transactions").document(purchaseTransaction.id),
            FirestoreSyncMappers.transactionToCreateMap(purchaseTransaction, uid)
        )
        batch.set(
            userDoc.collection("audit_logs").document(auditLog.id),
            FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid)
        )

        val prodRef = userDoc.collection("products").document(productId)
        if (docExistsLocallyOrOnServer(prodRef)) {
            val prodUpdate = mutableMapOf<String, Any>(
                "stock" to FieldValue.increment(addedQuantity),
                "costPrice" to roundGuaranies(newCostPrice),
                "entryDateMillis" to entryDateMillis,
                "clientUpdatedAtMillis" to nowMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            prodUpdate["supplierId"] = supplierId?.takeIf { it.isNotBlank() } ?: FieldValue.delete()
            prodUpdate["supplierName"] = supplierName?.takeIf { it.isNotBlank() } ?: FieldValue.delete()
            batch.update(prodRef, prodUpdate)
        }

        if (!supplierId.isNullOrBlank() && supplierDebtDelta != null && supplierDebtDelta > 0.0) {
            val supRef = userDoc.collection("suppliers").document(supplierId)
            if (docExistsLocallyOrOnServer(supRef)) {
                batch.update(
                    supRef,
                    mapOf(
                        "totalDebt" to FieldValue.increment(roundGuaranies(supplierDebtDelta)),
                        "clientUpdatedAtMillis" to nowMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }

        commitTaskOrQueue(batch.commit(), OperationType.UPDATE, "users/$uid/products/$productId")
    }

    suspend fun pushSupplierPaymentAtomic(
        transaction: TransactionEntity,
        supplierId: String,
        paidAmount: Double,
        auditLog: AuditLogEntity,
        nowMillis: Long
    ) {
        val uid = activeUid ?: return
        val userDoc = db.collection("users").document(uid)
        val batch = db.batch()
        batch.set(
            userDoc.collection("transactions").document(transaction.id),
            FirestoreSyncMappers.transactionToCreateMap(transaction, uid)
        )
        batch.set(
            userDoc.collection("audit_logs").document(auditLog.id),
            FirestoreSyncMappers.auditLogToCreateMap(auditLog, uid)
        )
        val supRef = userDoc.collection("suppliers").document(supplierId)
        if (docExistsLocallyOrOnServer(supRef)) {
            batch.update(
                supRef,
                mapOf(
                    "totalDebt" to FieldValue.increment(-roundGuaranies(paidAmount)),
                    "clientUpdatedAtMillis" to nowMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        commitTaskOrQueue(batch.commit(), OperationType.UPDATE, "users/$uid/suppliers/$supplierId")
    }

    suspend fun pushSupplierDelete(supplierId: String) {
        val uid = activeUid ?: return
        val ref = db.collection("users").document(uid).collection("suppliers").document(supplierId)
        commitTaskOrQueue(ref.delete(), OperationType.DELETE, "users/$uid/suppliers/$supplierId")
    }

    suspend fun pushCustomCategory(entity: CustomCategoryEntity) {
        val uid = activeUid ?: return
        val ref = db.collection("users").document(uid).collection("custom_categories").document(entity.id)
        commitTaskOrQueue(
            ref.set(FirestoreSyncMappers.customCategoryToCreateMap(entity, uid)),
            OperationType.CREATE,
            "users/$uid/custom_categories/${entity.id}"
        )
    }

    suspend fun pushCustomCategoryDelete(categoryId: String) {
        val uid = activeUid ?: return
        val ref = db.collection("users").document(uid).collection("custom_categories").document(categoryId)
        commitTaskOrQueue(ref.delete(), OperationType.DELETE, "users/$uid/custom_categories/$categoryId")
    }

    suspend fun pushCustomTemplate(entity: CustomQuickTemplateEntity) {
        val uid = activeUid ?: return
        val ref = db.collection("users").document(uid).collection("custom_quick_templates").document(entity.id)
        commitTaskOrQueue(
            ref.set(FirestoreSyncMappers.customTemplateToCreateMap(entity, uid)),
            OperationType.CREATE,
            "users/$uid/custom_quick_templates/${entity.id}"
        )
    }

    suspend fun pushCustomTemplateDelete(templateId: String) {
        val uid = activeUid ?: return
        val ref = db.collection("users").document(uid).collection("custom_quick_templates").document(templateId)
        commitTaskOrQueue(ref.delete(), OperationType.DELETE, "users/$uid/custom_quick_templates/$templateId")
    }

    suspend fun pushStoreSettings(settings: StoreSettings) {
        val uid = activeUid ?: return
        settingsPushMutex.withLock {
            val ref = db.collection("users").document(uid).collection("store_config").document("main")
            val fields = FirestoreSyncMappers.storeSettingsToFieldsMap(settings).toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            runCatching {
                upsertDocumentPreservingCreatedAt(ref, uid, fields)
                _syncErrorMessage.value = null
            }.onFailure { err ->
                _syncErrorMessage.value = handleFirestoreError(err, OperationType.WRITE, "users/$uid/store_config/main")
            }
            recomputeSyncStatus()
        }
    }

    suspend fun pushStoreConfigFields(fields: Map<String, Any>) {
        if (fields.isEmpty()) return
        val uid = activeUid ?: return
        settingsPushMutex.withLock {
            val ref = db.collection("users").document(uid).collection("store_config").document("main")
            val exists = docExistsLocallyOrOnServer(ref)
            val payload = if (exists) {
                fields.toMutableMap().apply {
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            } else {
                val current = runCatching { settingsManager.settingsFlow.first() }.getOrDefault(StoreSettings())
                FirestoreSyncMappers.storeSettingsToFieldsMap(current).toMutableMap().apply {
                    putAll(fields)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            }
            runCatching {
                upsertDocumentPreservingCreatedAt(ref, uid, payload)
                _syncErrorMessage.value = null
            }.onFailure { err ->
                _syncErrorMessage.value = handleFirestoreError(err, OperationType.WRITE, "users/$uid/store_config/main")
            }
            recomputeSyncStatus()
        }
    }

    suspend fun pushFullEntitiesBatch(
        products: List<ProductEntity>,
        transactions: List<TransactionEntity>,
        customers: List<CustomerEntity>,
        suppliers: List<SupplierEntity>,
        customCategories: List<CustomCategoryEntity>,
        customTemplates: List<CustomQuickTemplateEntity>,
        auditLogs: List<AuditLogEntity> = emptyList()
    ) {
        val uid = activeUid ?: return
        val userDoc = db.collection("users").document(uid)
        val ops = mutableListOf<suspend (WriteBatch) -> Unit>()

        products.forEach { entity ->
            val ref = userDoc.collection("products").document(entity.id)
            val exists = docExistsLocallyOrOnServer(ref)
            ops += { batch ->
                if (exists) batch.update(ref, FirestoreSyncMappers.productToUpdateMap(entity))
                else batch.set(ref, FirestoreSyncMappers.productToCreateMap(entity, uid))
            }
        }
        transactions.forEach { entity ->
            val ref = userDoc.collection("transactions").document(entity.id)
            val exists = docExistsLocallyOrOnServer(ref)
            if (!exists) {
                ops += { batch -> batch.set(ref, FirestoreSyncMappers.transactionToCreateMap(entity, uid)) }
            }
        }
        customers.forEach { entity ->
            val ref = userDoc.collection("customers").document(entity.id)
            val exists = docExistsLocallyOrOnServer(ref)
            ops += { batch ->
                if (exists) batch.update(ref, FirestoreSyncMappers.customerToUpdateMap(entity))
                else batch.set(ref, FirestoreSyncMappers.customerToCreateMap(entity, uid))
            }
        }
        suppliers.forEach { entity ->
            val ref = userDoc.collection("suppliers").document(entity.id)
            val exists = docExistsLocallyOrOnServer(ref)
            ops += { batch ->
                if (exists) batch.update(ref, FirestoreSyncMappers.supplierToUpdateMap(entity))
                else batch.set(ref, FirestoreSyncMappers.supplierToCreateMap(entity, uid))
            }
        }
        customCategories.forEach { entity ->
            val ref = userDoc.collection("custom_categories").document(entity.id)
            if (!docExistsLocallyOrOnServer(ref)) {
                ops += { batch -> batch.set(ref, FirestoreSyncMappers.customCategoryToCreateMap(entity, uid)) }
            }
        }
        customTemplates.forEach { entity ->
            val ref = userDoc.collection("custom_quick_templates").document(entity.id)
            if (!docExistsLocallyOrOnServer(ref)) {
                ops += { batch -> batch.set(ref, FirestoreSyncMappers.customTemplateToCreateMap(entity, uid)) }
            }
        }
        auditLogs.forEach { entity ->
            val ref = userDoc.collection("audit_logs").document(entity.id)
            ops += { batch -> batch.set(ref, FirestoreSyncMappers.auditLogToCreateMap(entity, uid)) }
        }

        ops.chunked(380).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { op -> op(batch) }
            commitTaskOrQueue(batch.commit(), OperationType.WRITE, "users/$uid/batch")
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T =
        suspendCancellableCoroutine { cont ->
            addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    cont.resume(task.result)
                } else {
                    cont.resumeWithException(task.exception ?: RuntimeException("Firestore task failed"))
                }
            }
        }
}
