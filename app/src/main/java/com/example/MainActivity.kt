package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import android.widget.Toast
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.CloudSyncRepository.Companion.toEntity
import com.example.data.cloud.CloudSyncUiState
import com.example.data.local.AppDatabase
import com.example.data.local.CalculationEntity
import com.example.data.repository.CalculatorRepository
import com.example.data.repository.CurrencyRepository
import com.example.data.settings.AppLanguage
import com.example.data.settings.SettingsRepository
import com.example.data.settings.UserPreferences
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.GoogleSignInResult
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.signOutFromGoogle
import com.example.ui.calculator.CalculatorScreen
import com.example.ui.calculator.CalculatorViewModel
import com.example.ui.converter.UnitConverterScreen
import com.example.ui.converter.UnitConverterViewModel
import com.example.ui.currency.CurrencyScreen
import com.example.ui.currency.CurrencyViewModel
import com.example.ui.history.HistoryScreen
import com.example.ui.settings.DeviceRegisterGateScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.AppearanceMode
import com.example.ui.theme.CustomGlassTheme
import com.example.ui.theme.GlassAppLogo
import com.example.ui.theme.GlassCalculatorTheme
import com.example.ui.theme.LiquidGlassAuroraBackground
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.ThemeGeneratorScreen
import com.example.ui.theme.ThemeGeneratorViewModel
import com.example.ui.theme.bouncyPress
import com.example.ui.theme.deserializeCustomThemes
import com.example.ui.tools.PercentageBmiScreen
import com.example.util.DeviceHuntManager
import com.example.util.GlassSoundPlayer
import com.example.util.LocalAppStrings
import com.example.util.LocalGlassSoundPlayer
import com.example.util.NetworkMonitor
import com.example.util.stringsFor
import com.google.firebase.Firebase
import com.example.ui.ai.AiApiKeyStore
import com.example.ui.ai.PersonalAiScreen
import com.example.ui.ai.PersonalAiViewModel
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object AppRoutes {
    const val CALCULATOR = "calculator"
    const val AI_ASSISTANT = "ai_assistant"
    const val THEME_GENERATOR = "theme_generator"
    const val HISTORY = "history"
    const val CURRENCY = "currency"
    const val UNIT_CONVERTER = "unit_converter"
    const val PERCENTAGE_BMI = "percentage_bmi"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val settingsRepository = SettingsRepository(applicationContext)
        val calculatorRepository = CalculatorRepository(database.calculationDao())
        val currencyRepository = CurrencyRepository(database.currencyCacheDao())
        val deviceHuntManager = DeviceHuntManager(database.registeredDeviceDao())

        setContent {
            val loadedPrefs by settingsRepository.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = null
            )
            val scope = rememberCoroutineScope()
            val soundPlayer = remember { GlassSoundPlayer(applicationContext) }
            DisposableEffect(soundPlayer) {
                onDispose { soundPlayer.release() }
            }
            val currentDevice = remember(deviceHuntManager) {
                deviceHuntManager.getCurrentDeviceInfo()
            }
            var skipNextAutoRegister by remember { mutableStateOf(false) }

            val authStateFlow = remember { Firebase.auth.authStateFlow() }
            val currentUser by authStateFlow.collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )
            val context = LocalContext.current
            var isSigningIn by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }
            var triedAutoSignIn by remember { mutableStateOf(false) }

            // Wait until DataStore finishes loading so a locked device never flashes the calculator
            val preferences = loadedPrefs
            if (preferences == null) {
                GlassCalculatorTheme {
                    LiquidGlassAuroraBackground {}
                }
                return@setContent
            }

            // Silent Google One-Tap auto sign-in once on startup if currently signed out
            LaunchedEffect(Unit) {
                if (!triedAutoSignIn && Firebase.auth.currentUser == null) {
                    triedAutoSignIn = true
                    attemptAutoSignIn(context)
                }
            }

            val localizedStrings = remember(preferences.language) { stringsFor(preferences.language) }
            val savedCustomThemes = remember(preferences.customThemesJson) {
                deserializeCustomThemes(preferences.customThemesJson)
            }
            val activeCustomTheme = remember(savedCustomThemes, preferences.activeCustomThemeId) {
                savedCustomThemes.firstOrNull { it.id == preferences.activeCustomThemeId }
            }

            CompositionLocalProvider(
                LocalAppStrings provides localizedStrings,
                LocalGlassSoundPlayer provides soundPlayer
            ) {
                GlassCalculatorTheme(
                    appearanceMode = preferences.appearanceMode,
                    performanceMode = preferences.performanceModeEnabled,
                    customTheme = activeCustomTheme
                ) {
                    val user = currentUser
                    if (user == null) {
                        AuthScreen(
                            isSigningIn = isSigningIn,
                            errorMessage = authError,
                            soundEnabled = preferences.soundEffectsEnabled,
                            hapticsEnabled = preferences.hapticsEnabled,
                            onSignInClick = {
                                scope.launch {
                                    isSigningIn = true
                                    authError = null
                                    when (val result = onGoogleSignInClicked(context)) {
                                        is GoogleSignInResult.Success -> {
                                            authError = null
                                        }
                                        GoogleSignInResult.Cancelled -> {
                                            // User cancelled intentionally; keep screen calm
                                        }
                                        is GoogleSignInResult.Error -> {
                                            authError = result.message
                                        }
                                    }
                                    isSigningIn = false
                                }
                            }
                        )
                    } else {
                        val uid = user.uid
                        key(uid) {
                            val cloudSyncRepository = remember(uid) {
                                CloudSyncRepository(
                                    FirebaseFirestore.getInstance(
                                        applicationContext.getString(R.string.firestore_database_id)
                                    )
                                )
                            }
                            val isOnlineFlow = remember {
                                NetworkMonitor.observeIsOnline(applicationContext)
                            }
                            val isOnline by isOnlineFlow.collectAsStateWithLifecycle(
                                initialValue = NetworkMonitor.isCurrentlyOnline(applicationContext)
                            )
                            var syncState by remember(uid) {
                                mutableStateOf<CloudSyncUiState>(
                                    if (NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                        CloudSyncUiState.Idle
                                    } else {
                                        CloudSyncUiState.Offline
                                    }
                                )
                            }
                            var syncedDevicesCount by remember(uid) { mutableStateOf(0) }
                            var syncedCalcsCount by remember(uid) { mutableStateOf(0) }

                            LaunchedEffect(uid, isOnline, preferences.deviceUnregistered) {
                                if (!isOnline) {
                                    syncState = CloudSyncUiState.Offline
                                    return@LaunchedEffect
                                }
                                if (preferences.deviceUnregistered) return@LaunchedEffect

                                syncState = CloudSyncUiState.Syncing

                                cloudSyncRepository.refreshFromServer(uid)
                                    .onSuccess { (remoteDevices, remoteCalcs) ->
                                        syncedDevicesCount = remoteDevices.size
                                        syncedCalcsCount = remoteCalcs.size
                                        runCatching {
                                            deviceHuntManager.mergeCloudDevices(
                                                remoteDevices.map { it.toEntity() }
                                            )
                                        }
                                        val entities = remoteCalcs.map { remote ->
                                            val ms = remote.createdAt?.toDate()?.time
                                                ?: remote.updatedAt?.toDate()?.time
                                                ?: System.currentTimeMillis()
                                            CalculationEntity(
                                                expression = remote.expression,
                                                result = remote.result,
                                                isScientific = remote.scientificMode,
                                                timestampMillis = ms
                                            )
                                        }
                                        runCatching {
                                            calculatorRepository.mergeCloudCalculations(entities)
                                        }
                                        syncState = if (NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                            CloudSyncUiState.Synced(
                                                syncedDevices = syncedDevicesCount,
                                                syncedCalculations = syncedCalcsCount,
                                                lastSyncedMillis = System.currentTimeMillis()
                                            )
                                        } else {
                                            CloudSyncUiState.Offline
                                        }
                                        // Push any local device session updates after live reconnect succeeds
                                        val localCurrent = runCatching {
                                            deviceHuntManager.getLocalDevice(currentDevice.modelKey)
                                        }.getOrNull()
                                        if (localCurrent != null && NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                            cloudSyncRepository.upsertDevice(
                                                info = currentDevice,
                                                sessionCount = localCurrent.sessionCount
                                            )
                                        }
                                    }
                                    .onFailure { err ->
                                        syncState = if (!NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                            CloudSyncUiState.Offline
                                        } else {
                                            CloudSyncUiState.Error(
                                                err.localizedMessage ?: "Cloud sync unavailable."
                                            )
                                        }
                                    }
                            }

                            val calculatorViewModel: CalculatorViewModel = viewModel(
                                key = "calc_$uid",
                                factory = remember(uid, calculatorRepository, cloudSyncRepository) {
                                    CalculatorViewModel.Factory(
                                        repository = calculatorRepository,
                                        onCalculationSaved = { saved ->
                                            scope.launch {
                                                cloudSyncRepository.addCalculation(
                                                    expression = saved.expression,
                                                    result = saved.result,
                                                    scientificMode = saved.isScientific,
                                                    timestampMillis = saved.timestampMillis
                                                )
                                            }
                                        },
                                        onCalculationDeleted = { target ->
                                            scope.launch {
                                                val calcId = CloudSyncRepository.buildCalculationId(
                                                    timestampMillis = target.timestampMillis,
                                                    expression = target.expression,
                                                    result = target.result
                                                )
                                                cloudSyncRepository.deleteCalculation(calcId)
                                            }
                                        },
                                        onHistoryCleared = {
                                            scope.launch {
                                                cloudSyncRepository.clearCalculations(uid)
                                            }
                                        }
                                    )
                                }
                            )

                            LaunchedEffect(preferences.decimalPrecision) {
                                calculatorViewModel.updatePrecision(preferences.decimalPrecision)
                            }

                            LaunchedEffect(uid, preferences.deviceUnregistered) {
                                if (!preferences.deviceUnregistered) {
                                    if (skipNextAutoRegister) {
                                        skipNextAutoRegister = false
                                    } else {
                                        val registered = runCatching {
                                            deviceHuntManager.registerCurrentDevice()
                                        }.getOrNull()
                                        if (registered != null && NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                            cloudSyncRepository.upsertDevice(
                                                info = currentDevice,
                                                sessionCount = registered.sessionCount
                                            )
                                        } else if (registered != null) {
                                            syncState = CloudSyncUiState.Offline
                                        }
                                    }
                                }
                            }

                            // Real-time cloud listeners only run when authenticated and device is registered
                            LaunchedEffect(uid, preferences.deviceUnregistered) {
                                if (preferences.deviceUnregistered) return@LaunchedEffect
                                launch {
                                    cloudSyncRepository.observeDevices(uid).collect { res ->
                                        res.onSuccess { snapshot ->
                                            val remoteDevices = snapshot.items
                                            syncedDevicesCount = remoteDevices.size
                                            runCatching {
                                                deviceHuntManager.mergeCloudDevices(
                                                    remoteDevices.map { it.toEntity() }
                                                )
                                            }
                                            syncState = when {
                                                !NetworkMonitor.isCurrentlyOnline(applicationContext) -> CloudSyncUiState.Offline
                                                snapshot.isFromCache && syncState is CloudSyncUiState.Synced -> syncState
                                                snapshot.isFromCache -> CloudSyncUiState.Syncing
                                                else -> CloudSyncUiState.Synced(
                                                    syncedDevices = syncedDevicesCount,
                                                    syncedCalculations = syncedCalcsCount,
                                                    lastSyncedMillis = System.currentTimeMillis()
                                                )
                                            }
                                        }.onFailure { err ->
                                            syncState = if (!NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                                CloudSyncUiState.Offline
                                            } else {
                                                CloudSyncUiState.Error(
                                                    err.localizedMessage ?: "Cloud device sync unavailable."
                                                )
                                            }
                                        }
                                    }
                                }
                                launch {
                                    cloudSyncRepository.observeCalculations(uid).collect { res ->
                                        res.onSuccess { snapshot ->
                                            val remoteCalcs = snapshot.items
                                            syncedCalcsCount = remoteCalcs.size
                                            val entities = remoteCalcs.map { remote ->
                                                val ms = remote.createdAt?.toDate()?.time
                                                    ?: remote.updatedAt?.toDate()?.time
                                                    ?: System.currentTimeMillis()
                                                CalculationEntity(
                                                    expression = remote.expression,
                                                    result = remote.result,
                                                    isScientific = remote.scientificMode,
                                                    timestampMillis = ms
                                                )
                                            }
                                            runCatching {
                                                calculatorRepository.mergeCloudCalculations(entities)
                                            }
                                            syncState = when {
                                                !NetworkMonitor.isCurrentlyOnline(applicationContext) -> CloudSyncUiState.Offline
                                                snapshot.isFromCache && syncState is CloudSyncUiState.Synced -> syncState
                                                snapshot.isFromCache -> CloudSyncUiState.Syncing
                                                else -> CloudSyncUiState.Synced(
                                                    syncedDevices = syncedDevicesCount,
                                                    syncedCalculations = syncedCalcsCount,
                                                    lastSyncedMillis = System.currentTimeMillis()
                                                )
                                            }
                                        }.onFailure { err ->
                                            syncState = if (!NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                                CloudSyncUiState.Offline
                                            } else {
                                                CloudSyncUiState.Error(
                                                    err.localizedMessage ?: "Cloud history sync unavailable."
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (preferences.deviceUnregistered) {
                                DeviceRegisterGateScreen(
                                    currentDevice = currentDevice,
                                    soundEnabled = preferences.soundEffectsEnabled,
                                    hapticsEnabled = preferences.hapticsEnabled,
                                    onRegister = {
                                        scope.launch {
                                            skipNextAutoRegister = true
                                            val registered = runCatching {
                                                deviceHuntManager.registerCurrentDevice()
                                            }.getOrNull()
                                            if (registered != null) {
                                                cloudSyncRepository.upsertDevice(
                                                    info = currentDevice,
                                                    sessionCount = registered.sessionCount
                                                )
                                            }
                                            settingsRepository.setDeviceUnregistered(false)
                                        }
                                    }
                                )
                            } else {
                                GlassCalculatorApp(
                                    preferences = preferences,
                                    savedCustomThemes = savedCustomThemes,
                                    settingsRepository = settingsRepository,
                                    calculatorViewModel = calculatorViewModel,
                                    currencyRepository = currencyRepository,
                                    deviceHuntManager = deviceHuntManager,
                                    accountName = user.displayName,
                                    accountEmail = user.email,
                                    syncState = syncState,
                                    isOnline = isOnline,
                                    onUpdateAppearance = { mode ->
                                        scope.launch { settingsRepository.setAppearanceMode(mode) }
                                    },
                                    onUpdateLanguage = { lang ->
                                        scope.launch { settingsRepository.setLanguage(lang) }
                                    },
                                    onUpdatePrecision = { digits ->
                                        scope.launch { settingsRepository.setDecimalPrecision(digits) }
                                    },
                                    onUpdateNotifications = { enabled ->
                                        scope.launch { settingsRepository.setNotificationsEnabled(enabled) }
                                    },
                                    onUpdateSoundEffects = { enabled ->
                                        scope.launch { settingsRepository.setSoundEffectsEnabled(enabled) }
                                    },
                                    onUpdateHaptics = { enabled ->
                                        scope.launch { settingsRepository.setHapticsEnabled(enabled) }
                                    },
                                    onUpdatePerformanceMode = { enabled ->
                                        scope.launch { settingsRepository.setPerformanceModeEnabled(enabled) }
                                    },
                                    onUnregisterDevice = {
                                        scope.launch {
                                            runCatching { deviceHuntManager.unregisterCurrentDevice() }
                                            cloudSyncRepository.deleteDevice(currentDevice.modelKey)
                                            settingsRepository.setDeviceUnregistered(true)
                                        }
                                    },
                                    onRemoveCloudDevice = { modelKey ->
                                        scope.launch {
                                            runCatching { deviceHuntManager.deleteDevice(modelKey) }
                                            cloudSyncRepository.deleteDevice(modelKey)
                                        }
                                    },
                                    onSyncNow = {
                                        if (!NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                            syncState = CloudSyncUiState.Offline
                                            Toast.makeText(
                                                context,
                                                "Offline — connect to internet to sync",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            scope.launch {
                                                syncState = CloudSyncUiState.Syncing
                                                val localDevices = runCatching {
                                                    deviceHuntManager.getLocalDevices()
                                                }.getOrDefault(emptyList())
                                                val localCalcs = runCatching {
                                                    calculatorRepository.getAllOnce()
                                                }.getOrDefault(emptyList())
                                                cloudSyncRepository.syncLocalToCloud(localDevices, localCalcs)
                                                    .onSuccess { (devCount, calcCount) ->
                                                        syncedDevicesCount = maxOf(syncedDevicesCount, devCount)
                                                        syncedCalcsCount = maxOf(syncedCalcsCount, calcCount)
                                                        syncState = if (NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                                            CloudSyncUiState.Synced(
                                                                syncedDevices = syncedDevicesCount,
                                                                syncedCalculations = syncedCalcsCount,
                                                                lastSyncedMillis = System.currentTimeMillis()
                                                            )
                                                        } else {
                                                            CloudSyncUiState.Offline
                                                        }
                                                        Toast.makeText(context, localizedStrings.synced, Toast.LENGTH_SHORT).show()
                                                    }
                                                    .onFailure { err ->
                                                        syncState = if (!NetworkMonitor.isCurrentlyOnline(applicationContext)) {
                                                            CloudSyncUiState.Offline
                                                        } else {
                                                            CloudSyncUiState.Error(
                                                                err.localizedMessage ?: "Sync failed. Please try again."
                                                            )
                                                        }
                                                    }
                                            }
                                        }
                                    },
                                    onSignOut = {
                                        scope.launch {
                                            signOutFromGoogle(context)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCalculatorApp(
    preferences: UserPreferences,
    savedCustomThemes: List<CustomGlassTheme>,
    settingsRepository: SettingsRepository,
    calculatorViewModel: CalculatorViewModel,
    currencyRepository: CurrencyRepository,
    deviceHuntManager: DeviceHuntManager,
    accountName: String?,
    accountEmail: String?,
    syncState: CloudSyncUiState,
    isOnline: Boolean,
    onUpdateAppearance: (AppearanceMode) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdatePrecision: (Int) -> Unit,
    onUpdateNotifications: (Boolean) -> Unit,
    onUpdateSoundEffects: (Boolean) -> Unit,
    onUpdateHaptics: (Boolean) -> Unit,
    onUpdatePerformanceMode: (Boolean) -> Unit,
    onUnregisterDevice: () -> Unit,
    onRemoveCloudDevice: (String) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.CALCULATOR
    val activityStoreOwner = LocalContext.current as ComponentActivity

    // Only observe isScientific for the drawer so digit taps never recompose the root shell
    val isScientificFlow = remember(calculatorViewModel) {
        calculatorViewModel.uiState.map { it.isScientific }.distinctUntilChanged()
    }
    val isScientificForDrawer by isScientificFlow.collectAsStateWithLifecycle(
        initialValue = calculatorViewModel.uiState.value.isScientific
    )

    fun navigateSingleTop(route: String) {
        scope.launch { drawerState.close() }
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(AppRoutes.CALCULATOR) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentRoute == AppRoutes.CALCULATOR,
        drawerContent = {
            GlassDrawerContent(
                currentRoute = currentRoute,
                isScientific = isScientificForDrawer,
                onNavigateCalculator = { scientific ->
                    calculatorViewModel.setScientificMode(scientific)
                    navigateSingleTop(AppRoutes.CALCULATOR)
                },
                onNavigateRoute = { route -> navigateSingleTop(route) }
            )
        }
    ) {
        LiquidGlassAuroraBackground {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.CALCULATOR,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(AppRoutes.CALCULATOR) {
                        val calcState by calculatorViewModel.uiState.collectAsStateWithLifecycle()
                        CalculatorScreen(
                            uiState = calcState,
                            soundEnabled = preferences.soundEffectsEnabled,
                            hapticsEnabled = preferences.hapticsEnabled,
                            onOpenMenu = { scope.launch { drawerState.open() } },
                            onOpenHistory = { navController.navigate(AppRoutes.HISTORY) },
                            onModeChanged = calculatorViewModel::setScientificMode,
                            onToggleAngleMode = calculatorViewModel::toggleAngleMode,
                            onToggleInverseMode = calculatorViewModel::toggleInverseMode,
                            onInsertAns = calculatorViewModel::insertAns,
                            onDigit = calculatorViewModel::onDigit,
                            onDecimal = calculatorViewModel::onDecimal,
                            onOperator = calculatorViewModel::onOperator,
                            onFunction = calculatorViewModel::onFunction,
                            onConstant = calculatorViewModel::onConstant,
                            onParenthesis = calculatorViewModel::onParenthesis,
                            onPostfix = calculatorViewModel::onPostfix,
                            onToggleSign = calculatorViewModel::onToggleSign,
                            onClear = calculatorViewModel::onClear,
                            onBackspace = calculatorViewModel::onBackspace,
                            onEquals = calculatorViewModel::onEquals
                        )
                    }

                    composable(AppRoutes.HISTORY) {
                        val historyState by calculatorViewModel.history.collectAsStateWithLifecycle()
                        HistoryScreen(
                            history = historyState,
                            soundEnabled = preferences.soundEffectsEnabled,
                            hapticsEnabled = preferences.hapticsEnabled,
                            onBack = { navController.popBackStack() },
                            onSelectItem = { item ->
                                calculatorViewModel.loadFromHistory(item)
                                navController.popBackStack()
                            },
                            onDeleteItem = calculatorViewModel::deleteHistoryItem,
                            onClearAll = calculatorViewModel::clearHistory
                        )
                    }

                    composable(AppRoutes.CURRENCY) {
                        // Lazily create CurrencyViewModel only when Currency Checker is opened
                        val currencyViewModel: CurrencyViewModel = viewModel(
                            viewModelStoreOwner = activityStoreOwner,
                            factory = remember(currencyRepository) { CurrencyViewModel.Factory(currencyRepository) }
                        )
                        val currencyState by currencyViewModel.uiState.collectAsStateWithLifecycle()
                        CurrencyScreen(
                            uiState = currencyState,
                            soundEnabled = preferences.soundEffectsEnabled,
                            hapticsEnabled = preferences.hapticsEnabled,
                            onBack = { navController.popBackStack() },
                            onSelectTab = currencyViewModel::selectTab,
                            onAmountChanged = currencyViewModel::onAmountChanged,
                            onSearchQueryChanged = currencyViewModel::onSearchQueryChanged,
                            onPickerSearchChanged = currencyViewModel::onPickerSearchChanged,
                            onSelectTrendDays = currencyViewModel::selectTrendDays,
                            onSelectBaseCurrency = currencyViewModel::selectBaseCurrency,
                            onSelectTargetCurrency = currencyViewModel::selectTargetCurrency,
                            onSwapCurrencies = currencyViewModel::swapCurrencies,
                            onRefresh = currencyViewModel::refreshRates
                        )
                    }

                    composable(AppRoutes.UNIT_CONVERTER) {
                        val unitConverterViewModel: UnitConverterViewModel = viewModel(
                            viewModelStoreOwner = activityStoreOwner
                        )
                        val unitState by unitConverterViewModel.uiState.collectAsStateWithLifecycle()
                        UnitConverterScreen(
                            uiState = unitState,
                            soundEnabled = preferences.soundEffectsEnabled,
                            hapticsEnabled = preferences.hapticsEnabled,
                            onBack = { navController.popBackStack() },
                            onSelectCategory = unitConverterViewModel::selectCategory,
                            onInputChanged = unitConverterViewModel::onInputChanged,
                            onSelectFromUnit = unitConverterViewModel::selectFromUnit,
                            onSelectToUnit = unitConverterViewModel::selectToUnit,
                            onSwapUnits = unitConverterViewModel::swapUnits
                        )
                    }

                    composable(AppRoutes.PERCENTAGE_BMI) {
                        PercentageBmiScreen(
                            soundEnabled = preferences.soundEffectsEnabled,
                            hapticsEnabled = preferences.hapticsEnabled,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.AI_ASSISTANT) {
                        val aiApiKeyStore = remember { AiApiKeyStore(activityStoreOwner.applicationContext) }
                        val aiViewModel: PersonalAiViewModel = viewModel(
                            viewModelStoreOwner = activityStoreOwner,
                            factory = remember(aiApiKeyStore) { PersonalAiViewModel.Factory(aiApiKeyStore) }
                        )
                        LaunchedEffect(Unit) {
                            aiViewModel.refreshKeyConfig()
                        }
                        val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()
                        PersonalAiScreen(
                            uiState = aiState,
                            isOnline = isOnline,
                            soundEnabled = preferences.soundEffectsEnabled,
                            hapticsEnabled = preferences.hapticsEnabled,
                            onBack = { navController.popBackStack() },
                            onSelectMode = aiViewModel::selectMode,
                            onSendMessage = aiViewModel::sendMessage,
                            onClearChat = aiViewModel::clearChat,
                            onDismissError = aiViewModel::dismissError,
                            onSaveApiKey = aiViewModel::saveApiKey,
                            onRemoveApiKey = aiViewModel::removeApiKey,
                            onClearApiKeyError = aiViewModel::clearApiKeyError
                        )
                    }

                    composable(AppRoutes.THEME_GENERATOR) {
                        val aiApiKeyStore = remember { AiApiKeyStore(activityStoreOwner.applicationContext) }
                        val themeViewModel: ThemeGeneratorViewModel = viewModel(
                            viewModelStoreOwner = activityStoreOwner,
                            factory = remember(aiApiKeyStore, settingsRepository) {
                                ThemeGeneratorViewModel.Factory(aiApiKeyStore, settingsRepository)
                            }
                        )
                        val themeState by themeViewModel.uiState.collectAsStateWithLifecycle()
                        ThemeGeneratorScreen(
                            uiState = themeState,
                            savedThemes = savedCustomThemes,
                            activeCustomThemeId = preferences.activeCustomThemeId,
                            isOnline = isOnline,
                            soundEnabled = preferences.soundEffectsEnabled,
                            hapticsEnabled = preferences.hapticsEnabled,
                            onBack = { navController.popBackStack() },
                            onPromptChanged = themeViewModel::onPromptChanged,
                            onGenerateTheme = themeViewModel::generateTheme,
                            onApplyTheme = themeViewModel::applyTheme,
                            onDiscardPreview = themeViewModel::discardPreview,
                            onSelectSavedTheme = themeViewModel::selectSavedTheme,
                            onDeleteSavedTheme = themeViewModel::deleteSavedTheme,
                            onResetToDefault = themeViewModel::resetToDefaultTheme,
                            onRefreshApiKey = themeViewModel::refreshKeyConfig,
                            onDismissError = themeViewModel::dismissError,
                            onSaveApiKey = themeViewModel::saveApiKey,
                            onRemoveApiKey = themeViewModel::removeApiKey,
                            onClearApiKeyError = themeViewModel::clearApiKeyError
                        )
                    }

                    composable(AppRoutes.SETTINGS) {
                        val currentDevice = remember(deviceHuntManager) {
                            deviceHuntManager.getCurrentDeviceInfo()
                        }
                        val registeredDevicesFlow = remember(deviceHuntManager) {
                            deviceHuntManager.observeRegisteredDevices()
                        }
                        val registeredDevices by registeredDevicesFlow.collectAsStateWithLifecycle(
                            initialValue = emptyList()
                        )
                        SettingsScreen(
                            preferences = preferences,
                            currentDevice = currentDevice,
                            registeredDevices = registeredDevices,
                            accountName = accountName,
                            accountEmail = accountEmail,
                            syncState = syncState,
                            onBack = { navController.popBackStack() },
                            onAppearanceChanged = onUpdateAppearance,
                            onLanguageChanged = onUpdateLanguage,
                            onPrecisionChanged = onUpdatePrecision,
                            onNotificationsChanged = onUpdateNotifications,
                            onSoundEffectsChanged = onUpdateSoundEffects,
                            onHapticsChanged = onUpdateHaptics,
                            onPerformanceModeChanged = onUpdatePerformanceMode,
                            onUnregisterDevice = onUnregisterDevice,
                            onRemoveCloudDevice = onRemoveCloudDevice,
                            onSyncNow = onSyncNow,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassDrawerContent(
    currentRoute: String,
    isScientific: Boolean,
    onNavigateCalculator: (Boolean) -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val strings = LocalAppStrings.current

    ModalDrawerSheet(
        drawerContainerColor = palette.bgMid.copy(alpha = 0.96f),
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevated = true,
                contentPadding = 16.dp
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassAppLogo(size = 44.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            DrawerNavItem(
                icon = Icons.Rounded.Calculate,
                label = strings.standard,
                selected = currentRoute == AppRoutes.CALCULATOR && !isScientific,
                onClick = { onNavigateCalculator(false) },
                testTag = "drawer_calculator"
            )
            DrawerNavItem(
                icon = Icons.Rounded.Functions,
                label = strings.scientific,
                selected = currentRoute == AppRoutes.CALCULATOR && isScientific,
                onClick = { onNavigateCalculator(true) },
                testTag = "drawer_scientific"
            )
            DrawerNavItem(
                icon = Icons.Rounded.AutoAwesome,
                label = strings.personalAi,
                selected = currentRoute == AppRoutes.AI_ASSISTANT,
                onClick = { onNavigateRoute(AppRoutes.AI_ASSISTANT) },
                testTag = "drawer_personal_ai"
            )
            DrawerNavItem(
                icon = Icons.Rounded.Palette,
                label = strings.aiThemeGenerator,
                selected = currentRoute == AppRoutes.THEME_GENERATOR,
                onClick = { onNavigateRoute(AppRoutes.THEME_GENERATOR) },
                testTag = "drawer_theme_generator"
            )
            DrawerNavItem(
                icon = Icons.Rounded.History,
                label = strings.history,
                selected = currentRoute == AppRoutes.HISTORY,
                onClick = { onNavigateRoute(AppRoutes.HISTORY) },
                testTag = "drawer_history"
            )
            DrawerNavItem(
                icon = Icons.Rounded.CurrencyExchange,
                label = strings.currencyChecker,
                selected = currentRoute == AppRoutes.CURRENCY,
                onClick = { onNavigateRoute(AppRoutes.CURRENCY) },
                testTag = "drawer_currency"
            )
            DrawerNavItem(
                icon = Icons.Rounded.Straighten,
                label = strings.unitConverter,
                selected = currentRoute == AppRoutes.UNIT_CONVERTER,
                onClick = { onNavigateRoute(AppRoutes.UNIT_CONVERTER) },
                testTag = "drawer_unit_converter"
            )
            DrawerNavItem(
                icon = Icons.Rounded.Percent,
                label = strings.percentageBmi,
                selected = currentRoute == AppRoutes.PERCENTAGE_BMI,
                onClick = { onNavigateRoute(AppRoutes.PERCENTAGE_BMI) },
                testTag = "drawer_percentage_bmi"
            )
            DrawerNavItem(
                icon = Icons.Rounded.Settings,
                label = strings.settings,
                selected = currentRoute == AppRoutes.SETTINGS,
                onClick = { onNavigateRoute(AppRoutes.SETTINGS) },
                testTag = "drawer_settings"
            )
        }
    }
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalLiquidGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPress(interactionSource, pressDepthDp = 5.5f, pressScaleX = 0.94f, pressScaleY = 0.86f)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(palette.pillActiveTop, palette.pillActiveBottom))
                } else {
                    Brush.horizontalGradient(listOf(palette.glassFillBottom, palette.glassFillBottom))
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.White.copy(alpha = 0.6f) else palette.glassBorderTop.copy(alpha = 0.25f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else palette.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else palette.textPrimary
        )
    }
}
