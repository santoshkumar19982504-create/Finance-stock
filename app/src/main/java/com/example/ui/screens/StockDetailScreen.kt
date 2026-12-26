package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PortfolioHolding
import com.example.data.WatchlistItem
import com.example.domain.ChartTimeframe
import com.example.domain.StockSignalAnalysis
import com.example.ui.Formatters
import com.example.ui.components.ConvictionBar
import com.example.ui.components.DisclaimerBanner
import com.example.ui.components.InteractiveStockChart
import com.example.ui.components.MetricTile
import com.example.ui.components.PaperTradeSheet
import com.example.ui.components.SignalBadge
import com.example.ui.components.WatchlistTargetDialog
import com.example.ui.components.signalContainerColor
import com.example.ui.components.signalForegroundColor
import com.example.ui.theme.BearCoral
import com.example.ui.theme.BearCoralBright
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.BullEmeraldBright
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.HoldAmber
import com.example.ui.theme.HoldAmberBright
import com.example.ui.theme.InfoSky
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface

@Composable
fun StockDetailScreen(
    analysis: StockSignalAnalysis,
    watchlistItem: WatchlistItem?,
    holding: PortfolioHolding?,
    availableCash: Double,
    onBack: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onSaveTargets: (buyTarget: Double?, sellTarget: Double?, note: String?) -> Unit,
    onExecuteTrade: (side: String, shares: Double, note: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var timeframe by remember { mutableStateOf(ChartTimeframe.M3) }
    var showCandles by remember { mutableStateOf(true) }
    var showMovingAverages by remember { mutableStateOf(true) }
    var scrubIndex by remember { mutableStateOf<Int?>(null) }

    var showTradeSheetSide by remember { mutableStateOf<String?>(null) }
    var showTargetDialog by remember { mutableStateOf(false) }

    val bars = analysis.stock.bars
    val sliceStart = (bars.size - timeframe.bars).coerceAtLeast(0)
    val visibleBars = bars.subList(sliceStart, bars.size)
    val visibleSma20 = analysis.indicators.sma20Series.subList(sliceStart, bars.size)
    val visibleSma50 = analysis.indicators.sma50Series.subList(sliceStart, bars.size)

    val activeBar = scrubIndex?.let { visibleBars.getOrNull(it) }
    val displayPrice = activeBar?.close ?: analysis.currentPrice
    val displaySub = if (activeBar != null) {
        "${activeBar.dateLabel} · O ${Formatters.price(activeBar.open)}  H ${Formatters.price(activeBar.high)}  L ${Formatters.price(activeBar.low)}"
    } else {
        "${Formatters.signedCurrency(analysis.dayChangeDollar)} (${Formatters.signedPercent(analysis.dayChangePct)}) today"
    }

    val signalAccent = signalForegroundColor(analysis.signal)
    val signalBg = signalContainerColor(analysis.signal)
    val isUp = analysis.dayChangePct >= 0

    if (showTargetDialog) {
        WatchlistTargetDialog(
            ticker = analysis.stock.ticker,
            currentPrice = analysis.currentPrice,
            initialBuyTarget = watchlistItem?.targetBuyPrice ?: analysis.suggestedEntryLow.let { "%.2f".format(it).toDouble() },
            initialSellTarget = watchlistItem?.targetSellPrice ?: analysis.targetExitPrice.let { "%.2f".format(it).toDouble() },
            initialNote = watchlistItem?.note,
            onDismiss = { showTargetDialog = false },
            onSave = { buy, sell, note ->
                onSaveTargets(buy, sell, note)
                showTargetDialog = false
            }
        )
    }

    val tradeSide = showTradeSheetSide
    if (tradeSide != null) {
        PaperTradeSheet(
            analysis = analysis,
            initialSide = tradeSide,
            availableCash = availableCash,
            heldShares = holding?.shares ?: 0.0,
            onDismiss = { showTradeSheetSide = null },
            onSubmit = { side, qty, note ->
                onExecuteTrade(side, qty, note)
                showTradeSheetSide = null
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = analysis.stock.ticker,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = analysis.stock.exchange,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = analysis.stock.companyName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showTargetDialog = true },
                    modifier = Modifier.testTag("detail_alerts_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Configure price alerts",
                        tint = if (watchlistItem != null) InfoSky else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleWatchlist,
                    modifier = Modifier.testTag("detail_watchlist_button")
                ) {
                    Icon(
                        imageVector = if (watchlistItem != null) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Toggle watchlist",
                        tint = if (watchlistItem != null) BullEmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Price Header
                item {
                    Column {
                        Text(
                            text = Formatters.price(displayPrice),
                            style = FinancialTextStyles.HeroPrice,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = displaySub,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (activeBar != null) MaterialTheme.colorScheme.onSurfaceVariant
                            else if (isUp) BullEmeraldBright else BearCoralBright
                        )
                    }
                }

                // Interactive Candlestick / Line Chart Card
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            InteractiveStockChart(
                                bars = visibleBars,
                                sma20 = visibleSma20,
                                sma50 = visibleSma50,
                                showCandles = showCandles,
                                showMovingAverages = showMovingAverages,
                                accentColor = signalAccent,
                                scrubIndex = scrubIndex,
                                onScrubIndexChange = { scrubIndex = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(216.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ChartTimeframe.entries.forEach { tf ->
                                        val selected = tf == timeframe
                                        FilterChip(
                                            selected = selected,
                                            onClick = { timeframe = tf; scrubIndex = null },
                                            label = {
                                                Text(
                                                    text = tf.label,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = signalAccent.copy(alpha = 0.2f),
                                                selectedLabelColor = signalAccent
                                            )
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = showCandles,
                                    onClick = { showCandles = !showCandles },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (showCandles) Icons.Rounded.CandlestickChart else Icons.Rounded.ShowChart,
                                            contentDescription = "Toggle chart style",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(if (showCandles) "Candles" else "Line") }
                                )
                                FilterChip(
                                    selected = showMovingAverages,
                                    onClick = { showMovingAverages = !showMovingAverages },
                                    label = { Text("SMA 20/50") }
                                )
                                if (showMovingAverages) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        LegendDot(color = InfoSky, label = "20")
                                        LegendDot(color = HoldAmber, label = "50")
                                    }
                                }
                            }
                        }
                    }
                }

                // Clear Verdict & Trade Levels Card
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, signalAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(signalBg.copy(alpha = 0.5f), ObsidianSurface)
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "TODAY'S SIGNAL VERDICT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    SignalBadge(signal = analysis.signal)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "CONVICTION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    ConvictionBar(
                                        score = analysis.convictionScore,
                                        signal = analysis.signal
                                    )
                                }
                            }

                            Text(
                                text = analysis.summaryReason,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricTile(
                                    label = if (analysis.signal.isBearish) "Trim Zone" else "Entry Zone",
                                    value = Formatters.price(analysis.suggestedEntryLow),
                                    subtitle = "to ${Formatters.price(analysis.suggestedEntryHigh)}",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = if (analysis.signal.isBearish) "Downside" else "Target",
                                    value = Formatters.price(analysis.targetExitPrice),
                                    accent = signalAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = if (analysis.signal.isBearish) "Invalidate" else "Stop Loss",
                                    value = Formatters.price(analysis.stopLossPrice),
                                    subtitle = "R/R ${"%.1f".format(analysis.riskRewardRatio)}x",
                                    accent = if (analysis.signal.isBearish) HoldAmberBright else BearCoralBright,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Current Holding Banner (if user owns shares)
                if (holding != null) {
                    item {
                        val pnl = (analysis.currentPrice - holding.avgCost) * holding.shares
                        val pnlColor = if (pnl >= 0) BullEmeraldBright else BearCoralBright
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "YOUR POSITION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${Formatters.shares(holding.shares)} shares · Avg ${Formatters.price(holding.avgCost)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.currency(holding.shares * analysis.currentPrice),
                                        style = FinancialTextStyles.CardPrice,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = Formatters.signedCurrency(pnl),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = pnlColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Technical Indicators Grid ("Why Buy / Why Sell?")
                item {
                    Text(
                        text = "Technical Indicator Breakdown",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                item {
                    val ind = analysis.indicators
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // RSI Gauge Card
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "RSI (14-Day)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val rsiStatus = when {
                                        ind.rsi14 <= 32 -> "Oversold (Buy)"
                                        ind.rsi14 >= 70 -> "Overbought (Sell)"
                                        else -> "Neutral"
                                    }
                                    val rsiColor = when {
                                        ind.rsi14 <= 32 -> BullEmeraldBright
                                        ind.rsi14 >= 70 -> BearCoralBright
                                        else -> HoldAmberBright
                                    }
                                    Text(
                                        text = "${"%.1f".format(ind.rsi14)} · $rsiStatus",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = rsiColor
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(BullEmerald, HoldAmber, BearCoral)
                                            )
                                        )
                                ) {
                                    val pos = (ind.rsi14 / 100.0).toFloat().coerceIn(0.03f, 0.97f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(pos)
                                            .height(8.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "MACD Hist",
                                value = "%+.2f".format(ind.macdHistogram),
                                subtitle = if (ind.macdHistogram >= 0) "Bullish momentum" else "Bearish momentum",
                                accent = if (ind.macdHistogram >= 0) BullEmeraldBright else BearCoralBright,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Volume Ratio",
                                value = "${"%.2f".format(ind.volumeRatio)}x",
                                subtitle = if (ind.volumeRatio >= 1.2) "High activity" else "Normal flow",
                                accent = if (ind.volumeRatio >= 1.2) InfoSky else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(
                                label = "SMA 20 / SMA 50",
                                value = "${"%.0f".format(ind.sma20)} / ${"%.0f".format(ind.sma50)}",
                                subtitle = if (ind.sma20 >= ind.sma50) "Bullish alignment" else "Bearish alignment",
                                accent = if (ind.sma20 >= ind.sma50) BullEmeraldBright else BearCoralBright,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Support / Resist",
                                value = "${"%.0f".format(ind.supportLevel)} / ${"%.0f".format(ind.resistanceLevel)}",
                                subtitle = "25-day range",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Bullish Drivers vs Bearish Risks
                item {
                    DriversCard(
                        title = "Bullish Case (Reasons to Buy)",
                        items = analysis.bullishDrivers,
                        accent = BullEmeraldBright,
                        isPositive = true
                    )
                }
                item {
                    DriversCard(
                        title = "Risk Factors (Reasons to Sell / Trim)",
                        items = analysis.bearishRisks,
                        accent = BearCoralBright,
                        isPositive = false
                    )
                }

                // Analyst Consensus + Fundamentals
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Analyst Consensus & Fundamentals",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                            ) {
                                if (analysis.stock.analystBuyPct > 0) {
                                    Box(
                                        Modifier
                                            .weight(analysis.stock.analystBuyPct.toFloat())
                                            .height(10.dp)
                                            .background(BullEmerald)
                                    )
                                }
                                if (analysis.stock.analystHoldPct > 0) {
                                    Box(
                                        Modifier
                                            .weight(analysis.stock.analystHoldPct.toFloat())
                                            .height(10.dp)
                                            .background(HoldAmber)
                                    )
                                }
                                if (analysis.stock.analystSellPct > 0) {
                                    Box(
                                        Modifier
                                            .weight(analysis.stock.analystSellPct.toFloat())
                                            .height(10.dp)
                                            .background(BearCoral)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Buy ${analysis.stock.analystBuyPct}%", style = MaterialTheme.typography.labelSmall, color = BullEmeraldBright)
                                Text("Hold ${analysis.stock.analystHoldPct}%", style = MaterialTheme.typography.labelSmall, color = HoldAmberBright)
                                Text("Sell ${analysis.stock.analystSellPct}%", style = MaterialTheme.typography.labelSmall, color = BearCoralBright)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Mkt Cap ${analysis.stock.marketCapLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (analysis.stock.peRatio > 0) "P/E ${"%.1f".format(analysis.stock.peRatio)}" else "P/E N/A",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Div ${"%.2f".format(analysis.stock.dividendYield)}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = analysis.stock.catalystHeadline,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                item {
                    DisclaimerBanner()
                    Spacer(Modifier.height(10.dp))
                }
            }

            // Sticky Bottom Buy / Sell Paper Trade Bar
            Surface(
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showTradeSheetSide = "SELL" },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_sell_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, BearCoralBright.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BearCoralBright)
                    ) {
                        Text(
                            text = if (holding != null) "Paper Sell" else "Sell",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Button(
                        onClick = { showTradeSheetSide = "BUY" },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_buy_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BullEmerald,
                            contentColor = Color(0xFF022C22)
                        )
                    ) {
                        Text(
                            text = "Paper Buy",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DriversCard(
    title: String,
    items: List<String>,
    accent: Color,
    isPositive: Boolean
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = accent
            )
            items.forEach { reason ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isPositive) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}
