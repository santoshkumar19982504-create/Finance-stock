package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.SignalFilter
import com.example.domain.StockSignalAnalysis
import com.example.ui.Formatters
import com.example.ui.components.ConvictionBar
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.MarketBiasGauge
import com.example.ui.components.SignalBadge
import com.example.ui.components.SparklineCanvas
import com.example.ui.components.StockSignalRowCard
import com.example.ui.components.signalContainerColor
import com.example.ui.components.signalForegroundColor
import com.example.ui.theme.BearCoral
import com.example.ui.theme.BearCoralBright
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.BullEmeraldBright
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.HoldAmberBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface

@Composable
fun TodaySignalsScreen(
    displayName: String,
    buyCount: Int,
    holdCount: Int,
    sellCount: Int,
    marketBiasScore: Double,
    topBuys: List<StockSignalAnalysis>,
    topSells: List<StockSignalAnalysis>,
    selectedFilter: SignalFilter,
    filteredSignals: List<StockSignalAnalysis>,
    watchedTickers: Set<String>,
    onFilterSelected: (SignalFilter) -> Unit,
    onStockClick: (String) -> Unit,
    onWatchlistToggle: (String, Boolean) -> Unit,
    onOpenScreener: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstName = displayName.trim().substringBefore(" ").ifBlank { "Trader" }
    val biasLabel = when {
        marketBiasScore >= 12 -> "Bullish Tape"
        marketBiasScore <= -12 -> "Cautious / Bearish"
        else -> "Mixed / Selective"
    }
    val biasColor = when {
        marketBiasScore >= 12 -> BullEmeraldBright
        marketBiasScore <= -12 -> BearCoralBright
        else -> HoldAmberBright
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_market_hero_1798260402925)
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Executive Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianSurface)
            ) {
                AsyncImage(
                    model = R.drawable.img_market_hero_1798260402925,
                    contentDescription = "Market overview banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianCanvas.copy(alpha = 0.94f),
                                    ObsidianCanvas.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DAILY BRIEF · $firstName",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Today's Buy & Sell Pulse",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(
                            color = biasColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, biasColor.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = biasLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = biasColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    MarketBiasGauge(
                        buyCount = buyCount,
                        holdCount = holdCount,
                        sellCount = sellCount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BreadthStat(label = "BUY TODAY", count = buyCount, color = BullEmeraldBright)
                        BreadthStat(label = "HOLD", count = holdCount, color = HoldAmberBright)
                        BreadthStat(label = "SELL / TRIM", count = sellCount, color = BearCoralBright)
                    }
                }
            }
        }

        // Top Buy Picks Carousel
        if (topBuys.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Top Buy Picks Today",
                    subtitle = "Strongest upside conviction",
                    accent = BullEmeraldBright,
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    actionLabel = "All",
                    onAction = onOpenScreener
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(topBuys.take(5), key = { "buy_${it.stock.ticker}" }) { analysis ->
                        SpotlightPickCard(
                            analysis = analysis,
                            onClick = { onStockClick(analysis.stock.ticker) }
                        )
                    }
                }
            }
        }

        // Top Sell Alerts Carousel
        if (topSells.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Sell & Trim Alerts",
                    subtitle = "Overbought or breaking down",
                    accent = BearCoralBright,
                    icon = Icons.AutoMirrored.Rounded.TrendingDown
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 4.dp)
                ) {
                    items(topSells.take(5), key = { "sell_${it.stock.ticker}" }) { analysis ->
                        SpotlightPickCard(
                            analysis = analysis,
                            onClick = { onStockClick(analysis.stock.ticker) }
                        )
                    }
                }
            }
        }

        // Ranked Signal List with Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "All Ranked Signals",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SignalFilter.entries) { filter ->
                        val selected = filter == selectedFilter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterSelected(filter) },
                            label = {
                                val countSuffix = when (filter) {
                                    SignalFilter.ALL -> " (${buyCount + holdCount + sellCount})"
                                    SignalFilter.BUY -> " ($buyCount)"
                                    SignalFilter.HOLD -> " ($holdCount)"
                                    SignalFilter.SELL -> " ($sellCount)"
                                }
                                Text(
                                    text = "${filter.label}$countSuffix",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier.testTag("today_filter_${filter.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (filter) {
                                    SignalFilter.BUY -> BullEmerald.copy(alpha = 0.2f)
                                    SignalFilter.SELL -> BearCoral.copy(alpha = 0.2f)
                                    SignalFilter.HOLD -> HoldAmberBright.copy(alpha = 0.2f)
                                    SignalFilter.ALL -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                selectedLabelColor = when (filter) {
                                    SignalFilter.BUY -> BullEmeraldBright
                                    SignalFilter.SELL -> BearCoralBright
                                    SignalFilter.HOLD -> HoldAmberBright
                                    SignalFilter.ALL -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        )
                    }
                }
            }
        }

        items(filteredSignals, key = { it.stock.ticker }) { analysis ->
            StockSignalRowCard(
                analysis = analysis,
                isWatched = analysis.stock.ticker in watchedTickers,
                onCardClick = { onStockClick(analysis.stock.ticker) },
                onWatchlistToggle = {
                    onWatchlistToggle(
                        analysis.stock.ticker,
                        analysis.stock.ticker in watchedTickers
                    )
                }
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            DisclaimerBanner()
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BreadthStat(label: String, count: Int, color: Color) {
    Column {
        Text(
            text = "$count shares",
            style = FinancialTextStyles.MetricValue,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onAction)
                    .testTag("section_action_${title.lowercase().replace(" ", "_")}"),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = actionLabel,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotlightPickCard(
    analysis: StockSignalAnalysis,
    onClick: () -> Unit
) {
    val accent = signalForegroundColor(analysis.signal)
    val bgTint = signalContainerColor(analysis.signal)
    val isUp = analysis.dayChangePct >= 0
    val targetLabel = if (analysis.signal.isBearish) {
        "Downside ${Formatters.price(analysis.targetExitPrice)}"
    } else {
        "Target ${Formatters.price(analysis.targetExitPrice)}"
    }

    Surface(
        modifier = Modifier
            .width(206.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("spotlight_${analysis.stock.ticker.lowercase()}"),
        color = ObsidianSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(bgTint.copy(alpha = 0.45f), ObsidianSurface)
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = analysis.stock.ticker,
                        style = FinancialTextStyles.Ticker.copy(fontSize = 17.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = analysis.stock.companyName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(88.dp)
                    )
                }
                SignalBadge(signal = analysis.signal, compact = true)
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = Formatters.price(analysis.currentPrice),
                        style = FinancialTextStyles.MetricValue,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Formatters.signedPercent(analysis.dayChangePct),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUp) BullEmeraldBright else BearCoralBright
                    )
                }
                SparklineCanvas(
                    values = analysis.stock.bars.takeLast(22).map { it.close },
                    lineColor = accent,
                    modifier = Modifier
                        .width(72.dp)
                        .height(34.dp)
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = analysis.summaryReason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = targetLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                ConvictionBar(score = analysis.convictionScore, signal = analysis.signal)
            }
        }
    }
}
