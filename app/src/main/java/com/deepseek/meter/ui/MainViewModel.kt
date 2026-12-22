package com.deepseek.meter.ui

import android.app.Application
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.deepseek.meter.data.api.ApiException
import com.deepseek.meter.data.model.AppSettings
import com.deepseek.meter.data.model.AnnualCostHeatmap
import com.deepseek.meter.data.model.AppUpdateInfo
import com.deepseek.meter.data.model.DeepSeekServiceStatus
import com.deepseek.meter.data.model.DashboardSnapshot
import com.deepseek.meter.data.repository.ApkDownloader
import com.deepseek.meter.data.repository.DashboardRepository
import com.deepseek.meter.data.repository.StatusRepository
import com.deepseek.meter.data.repository.UpdateChecker
import com.deepseek.meter.data.store.SecureTokenStore
import com.deepseek.meter.data.store.SettingsStore
import com.deepseek.meter.notification.NotificationCoordinator
import com.deepseek.meter.ui.localization.S
import com.deepseek.meter.ui.localization.stringsFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.time.Instant

enum class AppSection {
    Overview,
    Models,
    Status,
    Settings,
}

data class MainUiState(
    val checkingSession: Boolean = true,
    val isLoggedIn: Boolean = false,
    val showLogin: Boolean = false,
    val authenticating: Boolean = false,
    val refreshing: Boolean = false,
    val dashboard: DashboardSnapshot? = null,
    val settings: AppSettings = AppSettings(),
    val errorMessage: String? = null,
    val lastUpdated: Instant? = null,
    val serviceStatus: DeepSeekServiceStatus? = null,
    val statusLoading: Boolean = true,
    val statusError: String? = null,
    val statusBannerDismissed: Boolean = false,
    val updateInfo: AppUpdateInfo? = null,
    val updateChecking: Boolean = false,
    val updateMessage: String? = null,
    val annualHeatmap: AnnualCostHeatmap? = null,
    val annualHeatmapLoading: Boolean = false,
    val annualHeatmapError: String? = null,
    val fontImporting: Boolean = false,
    val fontMessage: String? = null,
    val updateDownloading: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val downloadedUpdatePath: String? = null,
    val updateDownloadError: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val tokenStore = SecureTokenStore(application)
    private val settingsStore = SettingsStore(application)
    private val repository = DashboardRepository()
    private val statusRepository = StatusRepository()
    private val updateChecker = UpdateChecker()
    private val apkDownloader = ApkDownloader(application)
    private val notificationCoordinator = NotificationCoordinator(application, settingsStore)

    private val mutableUiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = mutableUiState.asStateFlow()

    private var activeSessionToken: String? = null
    private var rejectedTokenHash: String? = null
    private var refreshLoop: Job? = null
    private var downloadJob: Job? = null

    init {
        observeSession()
        observeSettings()
        startStatusPolling()
        checkForUpdates(manual = false)
    }

    fun refreshStatus() {
        viewModelScope.launch { refreshStatusInternal(showLoading = true) }
    }

    fun dismissStatusBanner() {
        mutableUiState.value = mutableUiState.value.copy(statusBannerDismissed = true)
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (mutableUiState.value.updateChecking) return
        viewModelScope.launch {
            mutableUiState.value = mutableUiState.value.copy(updateChecking = true, updateMessage = null)
            try {
                val update = updateChecker.latestUpdate(com.deepseek.meter.BuildConfig.VERSION_NAME)
                mutableUiState.value = mutableUiState.value.copy(
                    updateChecking = false,
                    updateInfo = update,
                    updateMessage = if (manual && update == null) {
                        stringsFor(mutableUiState.value.settings.languageCode)[S.upToDate]
                    } else {
                        null
                    },
                    updateDownloading = false,
                    updateDownloadProgress = 0f,
                    downloadedUpdatePath = if (update == null) null else mutableUiState.value.downloadedUpdatePath,
                    updateDownloadError = null,
                )
            } catch (_: Exception) {
                val strings = stringsFor(mutableUiState.value.settings.languageCode)
                mutableUiState.value = mutableUiState.value.copy(
                    updateChecking = false,
                    updateMessage = if (manual) strings[S.updateCheckFailed] else null,
                )
            }
        }
    }

    fun dismissUpdatePrompt() {
        if (mutableUiState.value.updateDownloading) {
            downloadJob?.cancel()
            downloadJob = null
        }
        mutableUiState.value = mutableUiState.value.copy(
            updateInfo = null,
            updateDownloading = false,
            updateDownloadError = null,
        )
    }

    fun startUpdateDownload() {
        val update = mutableUiState.value.updateInfo ?: return
        val url = update.apkUrl ?: run {
            mutableUiState.value = mutableUiState.value.copy(
                updateDownloadError = stringsFor(mutableUiState.value.settings.languageCode)[S.downloadFailed],
            )
            return
        }
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            mutableUiState.update {
                it.copy(
                    updateDownloading = true,
                    updateDownloadProgress = 0f,
                    downloadedUpdatePath = null,
                    updateDownloadError = null,
                )
            }
            try {
                val file = apkDownloader.download(url, update.latestVersion) { progress ->
                    mutableUiState.update { it.copy(updateDownloadProgress = progress) }
                }
                mutableUiState.update {
                    it.copy(
                        updateDownloading = false,
                        updateDownloadProgress = 1f,
                        downloadedUpdatePath = file.absolutePath,
                        updateDownloadError = null,
                    )
                }
            } catch (_: CancellationException) {
                mutableUiState.update { it.copy(updateDownloading = false, updateDownloadProgress = 0f) }
            } catch (_: Exception) {
                mutableUiState.update {
                    it.copy(
                        updateDownloading = false,
                        updateDownloadError = stringsFor(it.settings.languageCode)[S.downloadFailed],
                    )
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        downloadJob = null
        mutableUiState.update { it.copy(updateDownloading = false, updateDownloadProgress = 0f) }
    }

    fun importCustomFont(uri: Uri) {
        viewModelScope.launch {
            val strings = stringsFor(mutableUiState.value.settings.languageCode)
            mutableUiState.update { it.copy(fontImporting = true, fontMessage = null) }
            try {
                val path = withContext(Dispatchers.IO) {
                    val displayName = contentDisplayName(uri) ?: "custom_font.ttf"
                    val extension = displayName.substringAfterLast('.', "ttf").lowercase()
                    if (extension !in listOf("ttf", "otf", "ttc")) {
                        error("Unsupported font extension")
                    }
                    val directory = File(getApplication<Application>().filesDir, "fonts").apply { mkdirs() }
                    directory.listFiles()?.filter { it.name.startsWith("custom_font.") }?.forEach { it.delete() }
                    val target = File(directory, "custom_font.$extension")
                    val input = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: error("Cannot open font")
                    input.use { source -> target.outputStream().use { destination -> source.copyTo(destination) } }
                    if (target.length() <= 0L) error("Empty font")
                    try {
                        Typeface.createFromFile(target)
                    } catch (error: Exception) {
                        target.delete()
                        throw error
                    }
                    target.absolutePath
                }
                settingsStore.setCustomFontPath(path)
                mutableUiState.update { it.copy(fontImporting = false, fontMessage = strings[S.fontImported]) }
            } catch (_: Exception) {
                mutableUiState.update { it.copy(fontImporting = false, fontMessage = strings[S.fontImportFailed]) }
            }
        }
    }

    fun resetCustomFont() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                File(getApplication<Application>().filesDir, "fonts").listFiles()?.forEach { it.delete() }
            }
            settingsStore.setCustomFontPath(null)
            mutableUiState.update { it.copy(fontMessage = null) }
        }
    }

    private fun contentDisplayName(uri: Uri): String? {
        val resolver = getApplication<Application>().contentResolver
        return resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    fun loadAnnualHeatmap(force: Boolean = false) {
        val token = activeSessionToken ?: return
        val currency = mutableUiState.value.dashboard?.primaryCurrency ?: return
        val current = mutableUiState.value.annualHeatmap
        val year = java.time.LocalDate.now().year
        if (!force && current != null && current.year == year && current.currency == currency) return
        if (mutableUiState.value.annualHeatmapLoading) return
        viewModelScope.launch {
            mutableUiState.value = mutableUiState.value.copy(annualHeatmapLoading = true, annualHeatmapError = null)
            try {
                val heatmap = repository.loadAnnualCostHeatmap(token, currency, year)
                mutableUiState.value = mutableUiState.value.copy(
                    annualHeatmap = heatmap,
                    annualHeatmapLoading = false,
                    annualHeatmapError = null,
                )
            } catch (_: Exception) {
                val strings = stringsFor(mutableUiState.value.settings.languageCode)
                mutableUiState.value = mutableUiState.value.copy(
                    annualHeatmapLoading = false,
                    annualHeatmapError = strings[S.heatmapLoadFailed],
                )
            }
        }
    }

    private fun startStatusPolling() {
        viewModelScope.launch {
            while (isActive) {
                refreshStatusInternal(showLoading = mutableUiState.value.serviceStatus == null)
                delay(60_000L)
            }
        }
    }

    private suspend fun refreshStatusInternal(showLoading: Boolean) {
        if (showLoading) mutableUiState.value = mutableUiState.value.copy(statusLoading = true)
        try {
            val status = statusRepository.fetchStatus()
            val previousSignature = mutableUiState.value.serviceStatus?.let { current ->
                current.overall.name + current.activeIncidents.joinToString { it.id }
            }
            val newSignature = status.overall.name + status.activeIncidents.joinToString { it.id }
            mutableUiState.value = mutableUiState.value.copy(
                serviceStatus = status,
                statusLoading = false,
                statusError = null,
                statusBannerDismissed = if (previousSignature != newSignature) false else mutableUiState.value.statusBannerDismissed,
            )
        } catch (error: Exception) {
            android.util.Log.w("DeepSeekMeterStatus", "Status refresh failed: ${error.javaClass.simpleName}: ${error.message}")
            mutableUiState.value = mutableUiState.value.copy(
                statusLoading = false,
                statusError = stringsFor(mutableUiState.value.settings.languageCode)[S.statusUnavailable],
            )
        }
    }

    fun onWebSessionToken(rawToken: String) {
        if (mutableUiState.value.authenticating) return
        val token = normalizeToken(rawToken) ?: run {
            mutableUiState.value = mutableUiState.value.copy(errorMessage = stringsFor(mutableUiState.value.settings.languageCode)[S.errorSessionRead])
            return
        }

        val tokenHash = token.sha256()
        if (tokenHash == rejectedTokenHash) return

        viewModelScope.launch {
            mutableUiState.value = mutableUiState.value.copy(authenticating = true, errorMessage = null)
            try {
                val snapshot = repository.loadDashboard(token)
                activeSessionToken = token
                rejectedTokenHash = null
                tokenStore.saveToken(token)
                applySuccessfulSnapshot(snapshot)
                notificationCoordinator.evaluate(snapshot, settingsStore.current())
            } catch (error: ApiException) {
                if (error.code == 40002 || error.code == 40003) {
                    rejectedTokenHash = tokenHash
                }
                mutableUiState.value = mutableUiState.value.copy(
                    authenticating = false,
                    errorMessage = if (error.code == 40002 || error.code == 40003) {
                        null
                    } else {
                        stringsFor(mutableUiState.value.settings.languageCode).format(S.errorLoginValidation, "0" to error.message)
                    },
                )
            } catch (_: Exception) {
                mutableUiState.value = mutableUiState.value.copy(
                    authenticating = false,
                    errorMessage = stringsFor(mutableUiState.value.settings.languageCode)[S.errorLoginNetwork],
                )
            }
        }
    }

    fun openLogin() {
        mutableUiState.value = mutableUiState.value.copy(
            showLogin = true,
            errorMessage = null,
        )
    }

    fun cancelLogin() {
        mutableUiState.value = mutableUiState.value.copy(showLogin = false)
    }

    fun refresh() {
        val token = activeSessionToken ?: return
        refreshInternal(token)
    }

    fun logout() {
        activeSessionToken = null
        rejectedTokenHash = null
        viewModelScope.launch {
            tokenStore.clearToken()
            mutableUiState.value = mutableUiState.value.copy(
                isLoggedIn = false,
                showLogin = false,
                dashboard = null,
                refreshing = false,
                authenticating = false,
                errorMessage = null,
                lastUpdated = null,
                annualHeatmap = null,
                annualHeatmapLoading = false,
                annualHeatmapError = null,
            )
        }
    }

    fun clearError() {
        mutableUiState.value = mutableUiState.value.copy(errorMessage = null)
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch { settingsStore.setLanguageCode(code) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { settingsStore.setFontScale(scale) }
    }

    fun setRefreshInterval(seconds: Int) {
        viewModelScope.launch { settingsStore.setRefreshInterval(seconds) }
    }

    fun setTodayAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setTodayAlertEnabled(enabled) }
    }

    fun setTodayAlertThreshold(value: Double) {
        viewModelScope.launch { settingsStore.setTodayAlertThreshold(value) }
    }

    fun setLowBalanceAlertEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setLowBalanceAlertEnabled(enabled) }
    }

    fun setLowBalanceThreshold(value: Double) {
        viewModelScope.launch { settingsStore.setLowBalanceThreshold(value) }
    }

    fun setRingRechargeColor(color: Long) {
        viewModelScope.launch { settingsStore.setRingRechargeColor(color) }
    }

    fun setRingBonusColor(color: Long) {
        viewModelScope.launch { settingsStore.setRingBonusColor(color) }
    }

    fun setRingUsedColor(color: Long) {
        viewModelScope.launch { settingsStore.setRingUsedColor(color) }
    }

    fun setRingTodayColor(color: Long) {
        viewModelScope.launch { settingsStore.setRingTodayColor(color) }
    }

    fun resetRingColors() {
        viewModelScope.launch { settingsStore.resetRingColors() }
    }

    private fun observeSession() {
        viewModelScope.launch {
            tokenStore.token.distinctUntilChanged().collectLatest { token ->
                if (token == activeSessionToken) {
                    mutableUiState.value = mutableUiState.value.copy(checkingSession = false)
                    return@collectLatest
                }
                activeSessionToken = token
                mutableUiState.value = mutableUiState.value.copy(checkingSession = false)
                if (token.isNullOrBlank()) {
                    mutableUiState.value = mutableUiState.value.copy(
                        isLoggedIn = false,
                        dashboard = null,
                        refreshing = false,
                    )
                } else {
                    mutableUiState.value = mutableUiState.value.copy(isLoggedIn = true)
                    refreshInternal(token)
                }
            }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsStore.settings.collectLatest { settings ->
                mutableUiState.value = mutableUiState.value.copy(settings = settings)
                refreshLoop?.cancel()
                if (settings.refreshIntervalSeconds > 0) {
                    refreshLoop = viewModelScope.launch {
                        while (isActive) {
                            delay(settings.refreshIntervalSeconds * 1_000L)
                            if (mutableUiState.value.isLoggedIn) refresh()
                        }
                    }
                }
            }
        }
    }

    private fun refreshInternal(token: String) {
        if (mutableUiState.value.refreshing) return
        viewModelScope.launch {
            mutableUiState.value = mutableUiState.value.copy(refreshing = true)
            try {
                val snapshot = repository.loadDashboard(token)
                applySuccessfulSnapshot(snapshot)
                notificationCoordinator.evaluate(snapshot, settingsStore.current())
            } catch (error: ApiException) {
                if (error.code == 40002 || error.code == 40003) {
                    activeSessionToken = null
                    tokenStore.clearToken()
                    mutableUiState.value = mutableUiState.value.copy(
                        isLoggedIn = false,
                        showLogin = false,
                        refreshing = false,
                        authenticating = false,
                        dashboard = null,
                        errorMessage = stringsFor(mutableUiState.value.settings.languageCode)[S.errorSessionExpired],
                    )
                } else {
                    mutableUiState.value = mutableUiState.value.copy(
                        refreshing = false,
                        errorMessage = stringsFor(mutableUiState.value.settings.languageCode).format(S.errorRefresh, "0" to error.message),
                    )
                }
            } catch (_: Exception) {
                mutableUiState.value = mutableUiState.value.copy(
                    refreshing = false,
                    errorMessage = stringsFor(mutableUiState.value.settings.languageCode)[S.errorRefreshNetwork],
                )
            }
        }
    }

    private fun applySuccessfulSnapshot(snapshot: DashboardSnapshot) {
        mutableUiState.value = mutableUiState.value.copy(
            isLoggedIn = true,
            showLogin = false,
            authenticating = false,
            refreshing = false,
            dashboard = snapshot,
            errorMessage = null,
            lastUpdated = snapshot.lastUpdated,
        )
    }

    private fun normalizeToken(value: String): String? {
        val trimmed = value.trim().trim('"')
        return trimmed.takeIf { it.length >= 20 && it != "null" }
    }

    private fun String.sha256(): String =
        MessageDigest.getInstance("SHA-256")
            .digest(toByteArray(Charsets.UTF_8))
            .joinToString(separator = "") { byte -> "%02x".format(byte) }
}
