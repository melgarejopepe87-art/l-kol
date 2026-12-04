package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.GoogleCloudAuthHelper
import com.example.auth.SessionManager
import com.example.data.CloudSyncManager
import com.example.data.FirestoreSyncMappers
import com.example.data.MercadoDatabase
import com.example.data.MercadoVerdeRepository
import com.example.data.StoreSettingsManager
import com.example.model.StoreSettings
import com.example.ui.MainAppScaffold
import com.example.ui.components.NandeCard
import com.example.ui.components.NandeGradientBackground
import com.example.ui.theme.MercadoVerdeTheme
import com.example.viewmodel.StoreViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val settingsManager = remember(context) { StoreSettingsManager(context.applicationContext) }
            val settings by settingsManager.settingsFlow.collectAsStateWithLifecycle(
                initialValue = StoreSettings()
            )
            MercadoVerdeTheme(
                darkTheme = settings.useDarkTheme,
                settings = settings
            ) {
                AppNavigation(settingsManager = settingsManager)
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(settingsManager: StoreSettingsManager) {
    val activityContext = LocalContext.current
    val appContext = activityContext.applicationContext
    val scope = rememberCoroutineScope()
    val sessionManager = remember(appContext) { SessionManager(appContext) }
    val isLoggedIn by sessionManager.isLoggedInFlow.collectAsStateWithLifecycle(initialValue = null)
    val storedUsername by sessionManager.usernameFlow.collectAsStateWithLifecycle(
        initialValue = SessionManager.STORE_USERNAME
    )
    val appLockEnabled by sessionManager.appLockEnabledFlow.collectAsStateWithLifecycle(initialValue = null)
    var unlockedThisSession by remember(isLoggedIn) { mutableStateOf(false) }

    val firebaseAuth = remember { FirebaseAuth.getInstance() }
    val authUser by remember(firebaseAuth) { firebaseAuth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser)

    val firestoreDb = remember(appContext) {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId).apply {
            runCatching {
                firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                }
            }
        }
    }

    val dao = remember(appContext) { MercadoDatabase.getInstance(appContext).mercadoDao() }
    val cloudSync = remember(appContext, firestoreDb, dao, settingsManager) {
        CloudSyncManager(
            context = appContext,
            db = firestoreDb,
            dao = dao,
            settingsManager = settingsManager
        )
    }

    val safeDisplayName = remember(storedUsername, authUser?.displayName) {
        if (storedUsername.isNotBlank()) SessionManager.OWNER_DISPLAY_NAME
        else FirestoreSyncMappers.sanitizeDisplayName(authUser?.displayName)
    }

    LaunchedEffect(isLoggedIn, authUser?.uid) {
        val uid = authUser?.uid
        if (isLoggedIn == true && !uid.isNullOrBlank()) {
            cloudSync.startSync(uid = uid, displayName = safeDisplayName)
        } else {
            cloudSync.stopSync()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isLoggedIn, authUser?.uid) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START && isLoggedIn == true && !authUser?.uid.isNullOrBlank()) {
                cloudSync.onAppForeground()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun performDaisyLogout() {
        scope.launch {
            withContext(NonCancellable) {
                runCatching { cloudSync.stopSync() }
                runCatching { sessionManager.logout() }
            }
        }
    }

    when (isLoggedIn) {
        null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        false -> {
            AuthScreen(
                sessionManager = sessionManager,
                onGoogleSignIn = {
                    val res = GoogleCloudAuthHelper.signInWithGoogle(activityContext)
                    if (res.isSuccess) {
                        sessionManager.markGoogleSignedIn(firebaseAuth.currentUser?.displayName)
                    }
                    res
                },
                onSignedIn = { unlockedThisSession = true }
            )
        }
        true -> {
            key("daisy_active_session") {
                when {
                    appLockEnabled == null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    appLockEnabled == true && !unlockedThisSession -> {
                        AppLockScreen(
                            onVerifyPin = { pin -> sessionManager.verifyAppLockPin(pin) },
                            onUnlocked = { unlockedThisSession = true },
                            onLogout = { performDaisyLogout() }
                        )
                    }
                    else -> {
                        val viewModel: StoreViewModel = viewModel(
                            key = "store_vm_daisy",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) {
                                        "APPLICATION_KEY missing from CreationExtras"
                                    }
                                    StoreViewModel(
                                        repository = MercadoVerdeRepository(app, cloudSync = cloudSync),
                                        settingsManager = settingsManager,
                                        cloudSync = cloudSync
                                    )
                                }
                            }
                        )
                        MainAppScaffold(
                            viewModel = viewModel,
                            username = storedUsername.ifBlank { SessionManager.STORE_USERNAME },
                            appLockEnabled = appLockEnabled == true,
                            isCloudLinked = authUser != null,
                            onConnectCloudAccount = {
                                scope.launch {
                                    GoogleCloudAuthHelper.signInWithGoogle(activityContext)
                                        .onSuccess {
                                            viewModel.showMessage("Cuenta Google conectada. Sincronizando dispositivos...")
                                        }
                                        .onFailure { err ->
                                            viewModel.showMessage(
                                                err.localizedMessage ?: "No se pudo conectar la cuenta Google."
                                            )
                                        }
                                }
                            },
                            onDisconnectCloudAccount = {
                                scope.launch {
                                    withContext(NonCancellable) {
                                        runCatching { cloudSync.stopSync() }
                                        GoogleCloudAuthHelper.signOutCloud(activityContext)
                                    }
                                    viewModel.showMessage("Nube desvinculada. Trabajando en modo local.")
                                }
                            },
                            onChangePassword = { currentPass, newPass ->
                                sessionManager.changePassword(currentPass, newPass)
                            },
                            onSetAppLockPin = { newPin ->
                                unlockedThisSession = true
                                sessionManager.setAppLockPin(newPin)
                            },
                            onLogout = { performDaisyLogout() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLockScreen(
    onVerifyPin: suspend (String) -> Boolean,
    onUnlocked: () -> Unit,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    NandeGradientBackground {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("app_lock_screen")
        ) {
            NandeCard(modifier = Modifier.widthIn(max = 420.dp)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_daisy_avatar),
                        contentDescription = SessionManager.OWNER_DISPLAY_NAME,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    )
                    Text(
                        text = SessionManager.OWNER_DISPLAY_NAME,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ingresa tu PIN de seguridad para continuar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = { raw ->
                            enteredPin = raw.filter { it.isDigit() }.take(6)
                            errorMsg = null
                        },
                        label = { Text("PIN numérico") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_pin_input")
                    )
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                if (onVerifyPin(enteredPin)) {
                                    onUnlocked()
                                } else {
                                    errorMsg = "PIN incorrecto. Intenta nuevamente."
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unlock_pin_button")
                    ) {
                        Text("Desbloquear")
                    }
                    TextButton(onClick = onLogout) {
                        Text("Cerrar sesión")
                    }
                }
            }
        }
    }
}
