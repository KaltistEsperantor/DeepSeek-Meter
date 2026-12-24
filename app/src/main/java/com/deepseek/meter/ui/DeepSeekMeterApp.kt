package com.deepseek.meter.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.provider.Settings
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.deepseek.meter.BuildConfig
import com.deepseek.meter.ui.dashboard.OverviewScreen
import com.deepseek.meter.ui.localization.LocalAppStrings
import com.deepseek.meter.ui.localization.S
import com.deepseek.meter.ui.localization.stringsFor
import com.deepseek.meter.ui.login.LoginScreen
import com.deepseek.meter.ui.models.ModelsScreen
import com.deepseek.meter.ui.status.StatusScreen
import com.deepseek.meter.util.AppLinks
import com.deepseek.meter.ui.settings.SettingsScreen
import java.io.File

@Composable
fun DeepSeekMeterApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = stringsFor(state.settings.languageCode)
    val baseDensity = LocalDensity.current
    val scaledDensity = Density(baseDensity.density, baseDensity.fontScale * state.settings.fontScale)
    val baseColorScheme = MaterialTheme.colorScheme
    val baseTypography = MaterialTheme.typography
    val customFontFamily = remember(state.settings.customFontPath) {
        state.settings.customFontPath?.let { path ->
            runCatching { FontFamily(Typeface.createFromFile(File(path))) }.getOrNull()
        }
    }
    val effectiveTypography = remember(baseTypography, customFontFamily) {
        customFontFamily?.let { baseTypography.withFontFamily(it) } ?: baseTypography
    }

    MaterialTheme(colorScheme = baseColorScheme, typography = effectiveTypography) {
    CompositionLocalProvider(LocalAppStrings provides strings, LocalDensity provides scaledDensity) {
    when {
        state.checkingSession -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        state.showLogin -> {
            BackHandler { viewModel.cancelLogin() }
            LoginScreen(
                authenticating = state.authenticating,
                errorMessage = state.errorMessage,
                onSessionToken = viewModel::onWebSessionToken,
                onCancel = viewModel::cancelLogin,
            )
        }

        else -> {
            MainScaffold(
                state = state,
                onRefresh = viewModel::refresh,
                onLogin = viewModel::openLogin,
                onLanguageChange = viewModel::setLanguageCode,
                onFontScaleChange = viewModel::setFontScale,
                onLoadAnnualHeatmap = viewModel::loadAnnualHeatmap,
                onRefreshStatus = viewModel::refreshStatus,
                onDismissStatusBanner = viewModel::dismissStatusBanner,
                onCheckUpdates = { viewModel.checkForUpdates(true) },
                onStartUpdateDownload = viewModel::startUpdateDownload,
                onCancelUpdateDownload = viewModel::cancelUpdateDownload,
                onImportFont = viewModel::importCustomFont,
                onResetFont = viewModel::resetCustomFont,
                onDismissUpdate = viewModel::dismissUpdatePrompt,
                onDismissError = viewModel::clearError,
                onRefreshIntervalChange = viewModel::setRefreshInterval,
                onTodayAlertEnabledChange = viewModel::setTodayAlertEnabled,
                onTodayAlertThresholdChange = viewModel::setTodayAlertThreshold,
                onLowBalanceAlertEnabledChange = viewModel::setLowBalanceAlertEnabled,
                onLowBalanceThresholdChange = viewModel::setLowBalanceThreshold,
                onRingRechargeColorChange = viewModel::setRingRechargeColor,
                onRingBonusColorChange = viewModel::setRingBonusColor,
                onRingUsedColorChange = viewModel::setRingUsedColor,
                onRingTodayColorChange = viewModel::setRingTodayColor,
                onResetRingColors = viewModel::resetRingColors,
                onLogout = viewModel::logout,
            )
        }
    }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffold(
    state: MainUiState,
    onRefresh: () -> Unit,
    onLogin: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onLoadAnnualHeatmap: (Boolean) -> Unit,
    onRefreshStatus: () -> Unit,
    onDismissStatusBanner: () -> Unit,
    onCheckUpdates: () -> Unit,
    onStartUpdateDownload: () -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onImportFont: (android.net.Uri) -> Unit,
    onResetFont: () -> Unit,
    onDismissUpdate: () -> Unit,
    onDismissError: () -> Unit,
    onRefreshIntervalChange: (Int) -> Unit,
    onTodayAlertEnabledChange: (Boolean) -> Unit,
    onTodayAlertThresholdChange: (Double) -> Unit,
    onLowBalanceAlertEnabledChange: (Boolean) -> Unit,
    onLowBalanceThresholdChange: (Double) -> Unit,
    onRingRechargeColorChange: (Long) -> Unit,
    onRingBonusColorChange: (Long) -> Unit,
    onRingUsedColorChange: (Long) -> Unit,
    onRingTodayColorChange: (Long) -> Unit,
    onResetRingColors: () -> Unit,
    onLogout: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var sectionName by rememberSaveable { mutableStateOf(AppSection.Overview.name) }
    val section = AppSection.valueOf(sectionName)
    var showRecharge by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var notificationPermissionGranted by remember {
        mutableStateOf(hasNotificationPermission(context))
    }
    var pendingTodayAlert by remember { mutableStateOf(false) }
    var pendingLowBalanceAlert by remember { mutableStateOf(false) }
    var installPermissionHint by remember { mutableStateOf(false) }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportFont)
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationPermissionGranted = granted
        if (granted) {
            if (pendingTodayAlert) onTodayAlertEnabledChange(true)
            if (pendingLowBalanceAlert) onLowBalanceAlertEnabledChange(true)
        }
        pendingTodayAlert = false
        pendingLowBalanceAlert = false
    }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        notificationPermissionGranted = hasNotificationPermission(context)
    }

    val requestPermission: (Boolean, Boolean) -> Unit = { today, lowBalance ->
        if (Build.VERSION.SDK_INT >= 33 && !notificationPermissionGranted) {
            pendingTodayAlert = today
            pendingLowBalanceAlert = lowBalance
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            if (today) onTodayAlertEnabledChange(true)
            if (lowBalance) onLowBalanceAlertEnabledChange(true)
        }
    }

    if (showRecharge) {
        BackHandler { showRecharge = false }
        RechargeOverlay(onClose = { showRecharge = false })
    }

    state.updateInfo?.let { update ->
        UpdateDialog(
            latestVersion = update.latestVersion,
            currentVersion = BuildConfig.VERSION_NAME,
            downloading = state.updateDownloading,
            progress = state.updateDownloadProgress,
            downloadedPath = state.downloadedUpdatePath,
            error = state.updateDownloadError,
            installPermissionHint = installPermissionHint,
            onStartDownload = {
                installPermissionHint = false
                onStartUpdateDownload()
            },
            onCancelDownload = onCancelUpdateDownload,
            onInstall = { path ->
                if (!context.packageManager.canRequestPackageInstalls()) {
                    installPermissionHint = true
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                "package:${context.packageName}".toUri(),
                            ),
                        )
                    }
                } else if (!launchApkInstall(context, path)) {
                    installPermissionHint = true
                }
            },
            onLater = {
                installPermissionHint = false
                onDismissUpdate()
            },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings[S.appName], fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                actions = {
                    if (!state.isLoggedIn) {
                        TextButton(onClick = onLogin) { Text(strings[S.login]) }
                    }
                    if (state.refreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .size(22.dp),
                            strokeWidth = 2.dp,
                        )
                    } else if (state.isLoggedIn) {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Outlined.Refresh, contentDescription = strings[S.refresh])
                        }
                    }
                    IconButton(onClick = { sectionName = AppSection.Settings.name }) {
                        Icon(Icons.Outlined.Settings, contentDescription = strings[S.settings])
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationItem(
                    selected = section == AppSection.Overview,
                    label = strings[S.overview],
                    icon = { Icon(Icons.Outlined.Dashboard, contentDescription = null) },
                    onClick = { sectionName = AppSection.Overview.name },
                )
                NavigationItem(
                    selected = section == AppSection.Models,
                    label = strings[S.models],
                    icon = { Icon(Icons.Outlined.BarChart, contentDescription = null) },
                    onClick = { sectionName = AppSection.Models.name },
                )
                NavigationItem(
                    selected = section == AppSection.Status,
                    label = strings[S.statusNav],
                    icon = { Icon(Icons.Outlined.Cloud, contentDescription = null) },
                    onClick = { sectionName = AppSection.Status.name },
                )
                NavigationItem(
                    selected = section == AppSection.Settings,
                    label = strings[S.settings],
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    onClick = { sectionName = AppSection.Settings.name },
                )
            }
        },
    ) { innerPadding ->
        when (section) {
            AppSection.Overview -> OverviewScreen(
                state = state,
                onRefresh = onRefresh,
                onRecharge = { showRecharge = true },
                onLogin = onLogin,
                onOpenStatus = { sectionName = AppSection.Status.name },
                onDismissStatusBanner = onDismissStatusBanner,
                onDismissError = onDismissError,
                modifier = Modifier.padding(innerPadding),
            )

            AppSection.Models -> ModelsScreen(
                state = state,
                onLogin = onLogin,
                onLoadAnnualHeatmap = onLoadAnnualHeatmap,
                modifier = Modifier.padding(innerPadding),
            )

            AppSection.Status -> StatusScreen(
                state = state,
                onRefresh = onRefreshStatus,
                modifier = Modifier.padding(innerPadding),
            )

            AppSection.Settings -> SettingsScreen(
                state = state,
                notificationPermissionGranted = notificationPermissionGranted,
                onRefreshIntervalChange = onRefreshIntervalChange,
                onTodayAlertEnabledChange = { enabled ->
                    if (enabled) requestPermission(true, false) else onTodayAlertEnabledChange(false)
                },
                onTodayAlertThresholdChange = onTodayAlertThresholdChange,
                onLowBalanceAlertEnabledChange = { enabled ->
                    if (enabled) requestPermission(false, true) else onLowBalanceAlertEnabledChange(false)
                },
                onLowBalanceThresholdChange = onLowBalanceThresholdChange,
                onRingRechargeColorChange = onRingRechargeColorChange,
                onRingBonusColorChange = onRingBonusColorChange,
                onRingUsedColorChange = onRingUsedColorChange,
                onRingTodayColorChange = onRingTodayColorChange,
                onResetRingColors = onResetRingColors,
                onLanguageChange = onLanguageChange,
                onFontScaleChange = onFontScaleChange,
                customFontPath = state.settings.customFontPath,
                fontImporting = state.fontImporting,
                fontMessage = state.fontMessage,
                onPickFont = { fontPicker.launch(arrayOf("*/*")) },
                onResetFont = onResetFont,
                onCheckUpdates = onCheckUpdates,
                updateChecking = state.updateChecking,
                updateMessage = state.updateMessage,
                onOpenGitHub = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, AppLinks.GITHUB_REPO.toUri())) }
                },
                onRequestNotificationPermission = {
                    runCatching {
                        notificationSettingsLauncher.launch(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }
                },
                onLogin = onLogin,
                onLogout = onLogout,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun UpdateDialog(
    latestVersion: String,
    currentVersion: String,
    downloading: Boolean,
    progress: Float,
    downloadedPath: String?,
    error: String?,
    installPermissionHint: Boolean,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: (String) -> Unit,
    onLater: () -> Unit,
) {
    val strings = LocalAppStrings.current
    when {
        downloading -> AlertDialog(
            onDismissRequest = onCancelDownload,
            title = { Text(strings[S.updateAvailableTitle]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings[S.updateDownloading])
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("${(progress.coerceIn(0f, 1f) * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onCancelDownload) { Text(strings[S.cancelDownload]) } },
        )

        downloadedPath != null -> AlertDialog(
            onDismissRequest = onLater,
            title = { Text(strings[S.updateAvailableTitle]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings[S.updateDownloadComplete])
                    if (installPermissionHint) {
                        Text(strings[S.installPermissionNeeded], color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { onInstall(downloadedPath) }) { Text(strings[S.installNow]) } },
            dismissButton = { TextButton(onClick = onLater) { Text(strings[S.later]) } },
        )

        else -> AlertDialog(
            onDismissRequest = onLater,
            title = { Text(strings[S.updateAvailableTitle]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        strings.format(
                            S.updateAvailableText,
                            "0" to latestVersion,
                            "1" to currentVersion,
                        ),
                    )
                    if (error != null) {
                        Text(error, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = { TextButton(onClick = onStartDownload) { Text(if (error == null) strings[S.startDownload] else strings[S.retry]) } },
            dismissButton = { TextButton(onClick = onLater) { Text(strings[S.later]) } },
        )
    }
}

private fun launchApkInstall(context: Context, path: String): Boolean {
    val file = File(path)
    if (!file.exists()) return false
    return runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("apk", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.isSuccess
}

private fun Typography.withFontFamily(family: FontFamily): Typography = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

@Composable
private fun RowScope.NavigationItem(
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = { Text(label) },
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RechargeOverlay(onClose: () -> Unit) {
    val strings = LocalAppStrings.current
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(strings[S.officialRecharge], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(strings[S.sameSession], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = onClose) { Text(strings[S.close]) }
                }
                AndroidView(
                    modifier = Modifier.weight(1f),
                    factory = { context ->
                        WebView(context).apply {
                            WebView.setWebContentsDebuggingEnabled(false)
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = WebViewClient()
                            loadUrl("https://platform.deepseek.com/top_up")
                        }
                    },
                    onRelease = { it.destroy() },
                )
            }
        }
    }
}

private fun hasNotificationPermission(context: android.content.Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
