package com.deepseek.meter.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.deepseek.meter.BuildConfig
import com.deepseek.meter.data.model.AppSettings
import com.deepseek.meter.ui.MainUiState
import com.deepseek.meter.ui.localization.AppStrings
import com.deepseek.meter.ui.localization.LocalAppStrings
import com.deepseek.meter.ui.localization.S
import com.deepseek.meter.ui.localization.languageName
import com.deepseek.meter.ui.localization.supportedLanguages
import com.deepseek.meter.util.AppLinks
import com.deepseek.meter.util.formatAmount
import java.io.File
import java.util.Locale

private enum class SettingsPage {
    Language,
    AutoRefresh,
    FontScale,
    CustomFont,
    RingColors,
    TodayAlert,
    LowBalanceAlert,
    NotificationPermission,
    Security,
    Updates,
    GitHub,
    AboutApp,
}

@Composable
fun SettingsScreen(
    state: MainUiState,
    notificationPermissionGranted: Boolean,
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
    onLanguageChange: (String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    customFontPath: String?,
    fontImporting: Boolean,
    fontMessage: String?,
    onPickFont: () -> Unit,
    onResetFont: () -> Unit,
    onCheckUpdates: () -> Unit,
    updateChecking: Boolean,
    updateMessage: String?,
    onOpenGitHub: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var pageName by rememberSaveable { mutableStateOf<String?>(null) }
    val page = pageName?.let(SettingsPage::valueOf)
    BackHandler(enabled = page != null) { pageName = null }

    if (page == null) {
        SettingsListPage(
            strings = strings,
            onOpen = { pageName = it.name },
            modifier = modifier,
        )
    } else {
        SettingsDetailPage(
            page = page,
            state = state,
            strings = strings,
            notificationPermissionGranted = notificationPermissionGranted,
            onBack = { pageName = null },
            onRefreshIntervalChange = onRefreshIntervalChange,
            onTodayAlertEnabledChange = onTodayAlertEnabledChange,
            onTodayAlertThresholdChange = onTodayAlertThresholdChange,
            onLowBalanceAlertEnabledChange = onLowBalanceAlertEnabledChange,
            onLowBalanceThresholdChange = onLowBalanceThresholdChange,
            onRingRechargeColorChange = onRingRechargeColorChange,
            onRingBonusColorChange = onRingBonusColorChange,
            onRingUsedColorChange = onRingUsedColorChange,
            onRingTodayColorChange = onRingTodayColorChange,
            onResetRingColors = onResetRingColors,
            onLanguageChange = onLanguageChange,
            onFontScaleChange = onFontScaleChange,
            customFontPath = customFontPath,
            fontImporting = fontImporting,
            fontMessage = fontMessage,
            onPickFont = onPickFont,
            onResetFont = onResetFont,
            onCheckUpdates = onCheckUpdates,
            updateChecking = updateChecking,
            updateMessage = updateMessage,
            onOpenGitHub = onOpenGitHub,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onLogin = onLogin,
            onLogout = onLogout,
            modifier = modifier,
        )
    }
}

@Composable
private fun SettingsListPage(
    strings: AppStrings,
    onOpen: (SettingsPage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
    ) {
        Text(
            strings[S.settings],
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )

        SettingsGroup(
            title = strings[S.settingsGroupBasics],
            items = listOf(
                strings[S.language] to { onOpen(SettingsPage.Language) },
                strings[S.autoRefresh] to { onOpen(SettingsPage.AutoRefresh) },
                strings[S.fontScale] to { onOpen(SettingsPage.FontScale) },
            ),
        )

        SettingsGroup(
            title = strings[S.settingsGroupDisplayAlerts],
            items = listOf(
                strings[S.customFont] to { onOpen(SettingsPage.CustomFont) },
                strings[S.ringColors] to { onOpen(SettingsPage.RingColors) },
                strings[S.todayAlert] to { onOpen(SettingsPage.TodayAlert) },
                strings[S.lowBalanceAlert] to { onOpen(SettingsPage.LowBalanceAlert) },
                strings[S.notificationPermissionItem] to { onOpen(SettingsPage.NotificationPermission) },
            ),
        )

        SettingsGroup(
            title = strings[S.settingsGroupAccountAbout],
            items = listOf(
                strings[S.security] to { onOpen(SettingsPage.Security) },
                strings[S.checkUpdates] to { onOpen(SettingsPage.Updates) },
                strings[S.githubRepository] to { onOpen(SettingsPage.GitHub) },
                strings[S.aboutApp] to { onOpen(SettingsPage.AboutApp) },
            ),
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    items: List<Pair<String, () -> Unit>>,
) {
    Text(
        title,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column {
            items.forEachIndexed { index, (label, onClick) ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onClick)
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        ">",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsDetailPage(
    page: SettingsPage,
    state: MainUiState,
    strings: AppStrings,
    notificationPermissionGranted: Boolean,
    onBack: () -> Unit,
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
    onLanguageChange: (String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    customFontPath: String?,
    fontImporting: Boolean,
    fontMessage: String?,
    onPickFont: () -> Unit,
    onResetFont: () -> Unit,
    onCheckUpdates: () -> Unit,
    updateChecking: Boolean,
    updateMessage: String?,
    onOpenGitHub: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    val currency = state.dashboard?.primaryCurrency ?: "CNY"
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(onClick = onBack) { Text("← ${strings[S.back]}") }
            Text(
                pageTitle(page, strings),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (page) {
                SettingsPage.Language -> SettingsCard {
                    Text(strings[S.languageDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LanguageSelector(settings.languageCode, onLanguageChange)
                }
                SettingsPage.AutoRefresh -> SettingsCard {
                    Text(strings[S.autoRefreshDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    RefreshIntervalSelector(settings.refreshIntervalSeconds, strings, onRefreshIntervalChange)
                }
                SettingsPage.FontScale -> SettingsCard {
                    Text(strings[S.fontScaleDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppSettings.fontScaleOptions.forEach { scale ->
                            FilterChip(
                                selected = kotlin.math.abs(settings.fontScale - scale) < 0.01f,
                                onClick = { onFontScaleChange(scale) },
                                label = { Text("${(scale * 100).toInt()}%") },
                            )
                        }
                    }
                }
                SettingsPage.CustomFont -> SettingsCard {
                    Text(strings[S.customFontDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        strings.format(S.customFontActive, "0" to (customFontPath?.let { File(it).name } ?: strings[S.defaultFont])),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onPickFont, enabled = !fontImporting, modifier = Modifier.fillMaxWidth()) {
                        Text(if (fontImporting) strings[S.fontImporting] else strings[S.pickFontFile])
                    }
                    OutlinedButton(onClick = onResetFont, enabled = customFontPath != null && !fontImporting, modifier = Modifier.fillMaxWidth()) {
                        Text(strings[S.resetCustomFont])
                    }
                    if (fontMessage != null) {
                        Text(fontMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                SettingsPage.RingColors -> SettingsCard {
                    Text(strings[S.ringColorsDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    RingColorSetting(strings[S.rechargeBalance], settings.ringRechargeColor, onRingRechargeColorChange)
                    RingColorSetting(strings[S.bonusBalance], settings.ringBonusColor, onRingBonusColorChange)
                    RingColorSetting(strings[S.used], settings.ringUsedColor, onRingUsedColorChange)
                    RingColorSetting(strings[S.todayUsage], settings.ringTodayColor, onRingTodayColorChange)
                    TextButton(onClick = onResetRingColors) { Text(strings[S.resetColors]) }
                }
                SettingsPage.TodayAlert -> SettingsCard {
                    SwitchRow(strings[S.enableTodayAlert], settings.todayAlertEnabled, onTodayAlertEnabledChange)
                    ThresholdInput(
                        strings.format(S.todayThreshold, "0" to currency),
                        settings.todayAlertThreshold,
                        onTodayAlertThresholdChange,
                    )
                    if (!notificationPermissionGranted) {
                        Text(strings[S.notificationPermission], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Text(strings[S.oncePerDay], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SettingsPage.LowBalanceAlert -> SettingsCard {
                    SwitchRow(strings[S.enableLowBalance], settings.lowBalanceAlertEnabled, onLowBalanceAlertEnabledChange)
                    ThresholdInput(
                        strings.format(S.lowThreshold, "0" to currency),
                        settings.lowBalanceThreshold,
                        onLowBalanceThresholdChange,
                    )
                    Text(strings[S.lowBalanceDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                SettingsPage.NotificationPermission -> SettingsCard {
                    Text(
                        "${strings[S.notificationPermissionItem]}: ${if (notificationPermissionGranted) strings[S.permissionGranted] else strings[S.permissionNotGranted]}",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(strings[S.notificationPermission], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onRequestNotificationPermission, modifier = Modifier.fillMaxWidth()) {
                        Text(strings[S.openNotificationSettings])
                    }
                }
                SettingsPage.Security -> SettingsCard {
                    Text(
                        if (state.isLoggedIn) strings[S.sessionLoggedIn] else strings[S.sessionLoggedOut],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider()
                    if (state.isLoggedIn) {
                        Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text(strings[S.logout]) }
                    } else {
                        Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) { Text(strings[S.loginDeepSeek]) }
                    }
                }
                SettingsPage.Updates -> SettingsCard {
                    Text(
                        strings.format(S.versionLabel, "0" to BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onCheckUpdates, enabled = !updateChecking) {
                        Text(if (updateChecking) strings[S.checkingUpdate] else strings[S.checkUpdates])
                    }
                    if (updateMessage != null) {
                        Text(updateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                SettingsPage.GitHub -> SettingsCard {
                    Text(strings[S.githubRepositoryDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(AppLinks.GITHUB_REPO, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onOpenGitHub, modifier = Modifier.fillMaxWidth()) { Text(strings[S.openGitHub]) }
                }
                SettingsPage.AboutApp -> SettingsCard {
                    Text(strings[S.appName], style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        strings.format(S.versionLabel, "0" to BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(strings[S.aboutAppDescription], style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private fun pageTitle(page: SettingsPage, strings: AppStrings): String = when (page) {
    SettingsPage.Language -> strings[S.language]
    SettingsPage.AutoRefresh -> strings[S.autoRefresh]
    SettingsPage.FontScale -> strings[S.fontScale]
    SettingsPage.CustomFont -> strings[S.customFont]
    SettingsPage.RingColors -> strings[S.ringColors]
    SettingsPage.TodayAlert -> strings[S.todayAlert]
    SettingsPage.LowBalanceAlert -> strings[S.lowBalanceAlert]
    SettingsPage.NotificationPermission -> strings[S.notificationPermissionItem]
    SettingsPage.Security -> strings[S.security]
    SettingsPage.Updates -> strings[S.checkUpdates]
    SettingsPage.GitHub -> strings[S.githubRepository]
    SettingsPage.AboutApp -> strings[S.aboutApp]
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = { content() },
        )
    }
}

@Composable
private fun RefreshIntervalSelector(selectedSeconds: Int, strings: AppStrings, onSelected: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(refreshLabel(selectedSeconds, strings)) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            AppSettings.refreshOptions.forEach { seconds ->
                DropdownMenuItem(
                    text = { Text(refreshLabel(seconds, strings)) },
                    onClick = { expanded = false; onSelected(seconds) },
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ThresholdInput(label: String, value: Double, onValueChange: (Double) -> Unit) {
    var text by remember(value) { mutableStateOf(formatAmount(value)) }
    OutlinedTextField(
        value = text,
        onValueChange = { updated ->
            text = updated
            updated.toDoubleOrNull()?.let(onValueChange)
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

@Composable
private fun RingColorSetting(label: String, color: Long, onColorChange: (Long) -> Unit) {
    var hexText by remember(color) { mutableStateOf(colorToHex(color)) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(Color(color), CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = hexText,
                onValueChange = { updated ->
                    hexText = updated
                    parseHexColor(updated)?.let(onColorChange)
                },
                modifier = Modifier.width(128.dp),
                singleLine = true,
                label = { Text("HEX") },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RING_COLOR_PRESETS.forEach { preset ->
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(Color(preset), CircleShape)
                        .border(
                            width = if (preset == color) 2.dp else 1.dp,
                            color = if (preset == color) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                            shape = CircleShape,
                        )
                        .clickable { onColorChange(preset) },
                )
            }
        }
    }
}

private val RING_COLOR_PRESETS = listOf(
    0xFF0F766EL, 0xFF2563EBL, 0xFF7C3AEDL, 0xFFB45309L,
    0xFFC2410CL, 0xFFB91C1CL, 0xFF4D7C0FL, 0xFF334155L,
)

private fun colorToHex(value: Long): String =
    "#" + String.format(Locale.ROOT, "%06X", value and 0xFFFFFFL)

private fun parseHexColor(value: String): Long? {
    val hex = value.trim().removePrefix("#")
    if (hex.length != 6) return null
    val rgb = hex.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}

private fun refreshLabel(seconds: Int, strings: AppStrings): String = when (seconds) {
    0 -> strings[S.intervalOff]
    15, 30 -> strings.format(S.secondsShort, "0" to seconds)
    60, 300, 600 -> strings.format(S.minutesShort, "0" to seconds / 60)
    else -> strings.format(S.secondsShort, "0" to seconds)
}

@Composable
private fun LanguageSelector(selectedCode: String, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(languageName(selectedCode)) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            supportedLanguages.forEach { language ->
                DropdownMenuItem(
                    text = { Text(language.nativeName) },
                    onClick = { expanded = false; onSelected(language.code) },
                )
            }
        }
    }
}
