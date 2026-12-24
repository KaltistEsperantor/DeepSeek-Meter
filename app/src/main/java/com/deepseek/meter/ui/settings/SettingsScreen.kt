package com.deepseek.meter.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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

private enum class SettingsCategory { General, Display, Notifications, About }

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
    onLogin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var categoryName by rememberSaveable { mutableStateOf(SettingsCategory.General.name) }
    val category = SettingsCategory.valueOf(categoryName)

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            strings[S.settings],
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsCategory.entries.forEach { item ->
                FilterChip(
                    selected = category == item,
                    onClick = { categoryName = item.name },
                    label = { Text(categoryLabel(item, strings)) },
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (category) {
                SettingsCategory.General -> GeneralSettings(
                    state = state,
                    onLanguageChange = onLanguageChange,
                    onRefreshIntervalChange = onRefreshIntervalChange,
                    onLogin = onLogin,
                    onLogout = onLogout,
                )
                SettingsCategory.Display -> DisplaySettings(
                    state = state,
                    onFontScaleChange = onFontScaleChange,
                    customFontPath = customFontPath,
                    fontImporting = fontImporting,
                    fontMessage = fontMessage,
                    onPickFont = onPickFont,
                    onResetFont = onResetFont,
                    onRingRechargeColorChange = onRingRechargeColorChange,
                    onRingBonusColorChange = onRingBonusColorChange,
                    onRingUsedColorChange = onRingUsedColorChange,
                    onRingTodayColorChange = onRingTodayColorChange,
                    onResetRingColors = onResetRingColors,
                )
                SettingsCategory.Notifications -> NotificationSettings(
                    state = state,
                    notificationPermissionGranted = notificationPermissionGranted,
                    onTodayAlertEnabledChange = onTodayAlertEnabledChange,
                    onTodayAlertThresholdChange = onTodayAlertThresholdChange,
                    onLowBalanceAlertEnabledChange = onLowBalanceAlertEnabledChange,
                    onLowBalanceThresholdChange = onLowBalanceThresholdChange,
                )
                SettingsCategory.About -> AboutSettings(
                    state = state,
                    onCheckUpdates = onCheckUpdates,
                    updateChecking = updateChecking,
                    updateMessage = updateMessage,
                    onOpenGitHub = onOpenGitHub,
                )
            }
        }
    }
}

private fun categoryLabel(category: SettingsCategory, strings: AppStrings): String = when (category) {
    SettingsCategory.General -> strings[S.settingsGeneral]
    SettingsCategory.Display -> strings[S.settingsDisplay]
    SettingsCategory.Notifications -> strings[S.settingsNotifications]
    SettingsCategory.About -> strings[S.settingsAbout]
}

@Composable
private fun GeneralSettings(
    state: MainUiState,
    onLanguageChange: (String) -> Unit,
    onRefreshIntervalChange: (Int) -> Unit,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val settings = state.settings
    SettingsCard {
        Text(strings[S.language], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(strings[S.languageDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LanguageSelector(selectedCode = settings.languageCode, onSelected = onLanguageChange)
    }
    SettingsCard {
        Text(strings[S.autoRefresh], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(strings[S.autoRefreshDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        RefreshIntervalSelector(
            selectedSeconds = settings.refreshIntervalSeconds,
            strings = strings,
            onSelected = onRefreshIntervalChange,
        )
    }
    SettingsCard {
        Text(strings[S.security], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
}

@Composable
private fun DisplaySettings(
    state: MainUiState,
    onFontScaleChange: (Float) -> Unit,
    customFontPath: String?,
    fontImporting: Boolean,
    fontMessage: String?,
    onPickFont: () -> Unit,
    onResetFont: () -> Unit,
    onRingRechargeColorChange: (Long) -> Unit,
    onRingBonusColorChange: (Long) -> Unit,
    onRingUsedColorChange: (Long) -> Unit,
    onRingTodayColorChange: (Long) -> Unit,
    onResetRingColors: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val settings = state.settings
    SettingsCard {
        Text(strings[S.fontScale], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
    SettingsCard {
        Text(strings[S.customFont], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
    SettingsCard {
        Text(strings[S.ringColors], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(strings[S.ringColorsDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        RingColorSetting(strings[S.rechargeBalance], settings.ringRechargeColor, onRingRechargeColorChange)
        RingColorSetting(strings[S.bonusBalance], settings.ringBonusColor, onRingBonusColorChange)
        RingColorSetting(strings[S.used], settings.ringUsedColor, onRingUsedColorChange)
        RingColorSetting(strings[S.todayUsage], settings.ringTodayColor, onRingTodayColorChange)
        TextButton(onClick = onResetRingColors) { Text(strings[S.resetColors]) }
    }
}

@Composable
private fun NotificationSettings(
    state: MainUiState,
    notificationPermissionGranted: Boolean,
    onTodayAlertEnabledChange: (Boolean) -> Unit,
    onTodayAlertThresholdChange: (Double) -> Unit,
    onLowBalanceAlertEnabledChange: (Boolean) -> Unit,
    onLowBalanceThresholdChange: (Double) -> Unit,
) {
    val strings = LocalAppStrings.current
    val settings = state.settings
    val currency = state.dashboard?.primaryCurrency ?: "CNY"
    if (!notificationPermissionGranted) {
        SettingsCard {
            Text(strings[S.notificationPermission], style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
    }
    SettingsCard {
        Text(strings[S.todayAlert], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        SwitchRow(strings[S.enableTodayAlert], settings.todayAlertEnabled, onTodayAlertEnabledChange)
        ThresholdInput(
            label = strings.format(S.todayThreshold, "0" to currency),
            value = settings.todayAlertThreshold,
            onValueChange = onTodayAlertThresholdChange,
        )
        Text(strings[S.oncePerDay], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    SettingsCard {
        Text(strings[S.lowBalanceAlert], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        SwitchRow(strings[S.enableLowBalance], settings.lowBalanceAlertEnabled, onLowBalanceAlertEnabledChange)
        ThresholdInput(
            label = strings.format(S.lowThreshold, "0" to currency),
            value = settings.lowBalanceThreshold,
            onValueChange = onLowBalanceThresholdChange,
        )
        Text(strings[S.lowBalanceDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Text(
        strings.format(S.thresholdNote, "0" to currency),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun AboutSettings(
    state: MainUiState,
    onCheckUpdates: () -> Unit,
    updateChecking: Boolean,
    updateMessage: String?,
    onOpenGitHub: () -> Unit,
) {
    val strings = LocalAppStrings.current
    SettingsCard {
        Text(strings[S.appName], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
    SettingsCard {
        Text(strings[S.githubRepository], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(strings[S.githubRepositoryDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(AppLinks.GITHUB_REPO, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onOpenGitHub, modifier = Modifier.fillMaxWidth()) { Text(strings[S.openGitHub]) }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
