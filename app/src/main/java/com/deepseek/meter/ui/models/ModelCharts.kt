package com.deepseek.meter.ui.models

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deepseek.meter.data.model.AnnualCostHeatmap
import com.deepseek.meter.data.model.CostBreakdownItem
import com.deepseek.meter.data.model.MonthlyConsumptionBreakdown
import com.deepseek.meter.ui.MainUiState
import com.deepseek.meter.ui.localization.LocalAppStrings
import com.deepseek.meter.ui.localization.S
import com.deepseek.meter.util.formatMoney
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class CostLineMode { Used, ApiKey, Model }

private val SERIES_COLORS = listOf(
    Color(0xFF2563EB), Color(0xFF0F766E), Color(0xFF7C3AED), Color(0xFFB45309),
    Color(0xFFC2410C), Color(0xFF0891B2), Color(0xFF4D7C0F), Color(0xFF334155),
    Color(0xFFBE185D), Color(0xFF15803D), Color(0xFF4338CA), Color(0xFF9A3412),
)

private val HEATMAP_BLUES = listOf(
    Color(0xFFEFF6FF), Color(0xFFBFDBFE), Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFF1E40AF),
)

@Composable
fun ConsumptionLineCard(
    breakdown: MonthlyConsumptionBreakdown,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var mode by remember { mutableStateOf(CostLineMode.Used) }
    val items = when (mode) {
        CostLineMode.Used -> listOf(CostBreakdownItem(strings[S.modeUsed], breakdown.total))
        CostLineMode.ApiKey -> breakdown.byApiKey
        CostLineMode.Model -> breakdown.byModel
    }
    val total = items.sumOf { it.amount }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(strings[S.consumptionLineTitle], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(strings[S.consumptionLineDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(mode == CostLineMode.Used, { mode = CostLineMode.Used }, label = { Text(strings[S.modeUsed]) })
                FilterChip(mode == CostLineMode.ApiKey, { mode = CostLineMode.ApiKey }, label = { Text(strings[S.byApiKey]) })
                FilterChip(mode == CostLineMode.Model, { mode = CostLineMode.Model }, label = { Text(strings[S.byModel]) })
            }
            SegmentedCostLine(items = items, total = total, currency = breakdown.currency)
            if (total > 0.0 && items.isNotEmpty()) {
                items.chunked(2).forEach { rowItems ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowItems.forEach { item ->
                            val index = items.indexOf(item)
                            LegendItem(item, index, total, breakdown.currency, Modifier.weight(1f))
                        }
                        if (rowItems.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedCostLine(items: List<CostBreakdownItem>, total: Double, currency: String) {
    val strings = LocalAppStrings.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val description = if (total > 0.0) {
        items.joinToString(", ") { "${it.label}: ${formatMoney(it.amount, currency)}" }
    } else strings[S.noCostData]
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .semantics { contentDescription = description },
    ) {
        if (total <= 0.0 || items.isEmpty()) {
            drawRect(trackColor)
            return@Canvas
        }
        var startX = 0f
        items.forEachIndexed { index, item ->
            val width = if (index == items.lastIndex) {
                size.width - startX
            } else {
                size.width * (item.amount / total).toFloat().coerceIn(0f, 1f)
            }
            if (width > 0f) {
                drawRect(SERIES_COLORS[index % SERIES_COLORS.size], Offset(startX, 0f), Size(width, size.height))
                startX += width
            }
        }
    }
}

@Composable
private fun LegendItem(
    item: CostBreakdownItem,
    index: Int,
    total: Double,
    currency: String,
    modifier: Modifier = Modifier,
) {
    val percent = if (total > 0.0) item.amount / total * 100.0 else 0.0
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).background(SERIES_COLORS[index % SERIES_COLORS.size], CircleShape))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${formatMoney(item.amount, currency)} · ${String.format(Locale.ROOT, "%.1f", percent)}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AnnualHeatmapCard(
    state: MainUiState,
    onLoad: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(strings[S.heatmapTitle], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(strings[S.heatmapDesc], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val heatmap = state.annualHeatmap
            when {
                state.annualHeatmapLoading && heatmap == null -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.annualHeatmapError != null && heatmap == null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.annualHeatmapError, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { onLoad(true) }) { Text(strings[S.retry]) }
                }
                heatmap != null -> {
                    AnnualCalendarHeatmap(heatmap, state.settings.languageCode)
                    if (state.annualHeatmapLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                }
                else -> Button(onClick = { onLoad(true) }) { Text(strings[S.retry]) }
            }
        }
    }
}

@Composable
private fun AnnualCalendarHeatmap(heatmap: AnnualCostHeatmap, languageCode: String) {
    val strings = LocalAppStrings.current
    val maxAmount = heatmap.days.maxOfOrNull { it.amount }?.coerceAtLeast(0.0) ?: 0.0
    val startDate = LocalDate.of(heatmap.year, 1, 1)
    val startOffset = startDate.dayOfWeek.value - 1
    val weeks = ((startOffset + heatmap.days.size + 6) / 7).coerceAtLeast(1)
    val gap = 2.dp
    val labelHeight = 16.dp
    val textMeasurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val monthFormatter = remember(languageCode) {
        DateTimeFormatter.ofPattern("MMM", Locale.forLanguageTag(languageCode))
    }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cell = ((maxWidth - gap * (weeks - 1)) / weeks).coerceIn(3.dp, 14.dp)
        val mapWidth = cell * weeks + gap * (weeks - 1)
        val mapHeight = labelHeight + (cell + gap) * 7 - gap
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Canvas(
                modifier = Modifier
                    .width(mapWidth)
                    .height(mapHeight)
                    .semantics {
                        contentDescription = "${strings[S.heatmapTitle]}: ${heatmap.year}, ${formatMoney(heatmap.days.sumOf { it.amount }, heatmap.currency)}"
                    },
            ) {
                val cellPx = cell.toPx()
                val gapPx = gap.toPx()
                val step = cellPx + gapPx
                val radius = CornerRadius(cellPx * 0.22f)
                val labelStyle = TextStyle(fontSize = 9.sp, color = labelColor)

                for (month in 1..12) {
                    val monthDate = runCatching { LocalDate.of(heatmap.year, month, 1) }.getOrNull() ?: continue
                    val lastDate = heatmap.days.lastOrNull()?.date ?: continue
                    if (monthDate.isAfter(lastDate)) continue
                    val index = startOffset + monthDate.dayOfYear - 1
                    val column = index / 7
                    val x = column * step
                    val layout = textMeasurer.measure(monthFormatter.format(monthDate), labelStyle)
                    if (x + layout.size.width <= size.width + 1f) {
                        drawText(layout, topLeft = Offset(x, 0f))
                    }
                }

                heatmap.days.forEach { day ->
                    val index = startOffset + day.date.dayOfYear - 1
                    val column = index / 7
                    val row = index % 7
                    val level = when {
                        day.amount <= 0.0 -> 0
                        maxAmount <= 0.0 -> 0
                        else -> (1 + (day.amount / maxAmount * 3.999).toInt()).coerceIn(1, 4)
                    }
                    drawRoundRect(
                        color = HEATMAP_BLUES[level],
                        topLeft = Offset(column * step, labelHeight.toPx() + row * step),
                        size = Size(cellPx, cellPx),
                        cornerRadius = radius,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings[S.heatmapLess], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HEATMAP_BLUES.forEach { color -> Box(Modifier.size(12.dp).background(color, RoundedCornerShape(3.dp))) }
                }
                Text(strings[S.heatmapMore], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${heatmap.year}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    formatMoney(heatmap.days.sumOf { it.amount }, heatmap.currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
