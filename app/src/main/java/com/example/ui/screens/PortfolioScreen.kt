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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.MarketCatalog
import com.example.data.PortfolioHolding
import com.example.data.TradeRecord
import com.example.domain.SignalRating
import com.example.ui.CloudUiState
import com.example.ui.Formatters
import com.example.ui.PortfolioSummary
import com.example.ui.components.MetricTile
import com.example.ui.components.SignalBadge
import com.example.ui.components.TickerAvatar
import com.example.ui.theme.BearCoralBright
import com.example.ui.theme.BearCoralContainer
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.BullEmeraldBright
import com.example.ui.theme.BullEmeraldContainer
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface

@Composable
fun PortfolioScreen(
    userEmail: String,
    summary: PortfolioSummary,
    holdingsState: CloudUiState<List<PortfolioHolding>>,
    tradesState: CloudUiState<List<TradeRecord>>,
    onStockClick: (String) -> Unit,
    onExploreSignals: () -> Unit,
    onResetAccount: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = ObsidianSurface,
            title = { Text("Reset Paper Portfolio?") },
            text = {
                Text(
                    "This clears all current paper holdings and trade history and restores your virtual buying power to $100,000.00. Your watchlist will stay intact."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BearCoralBright)
                ) {
                    Text("Reset", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with account actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Paper Portfolio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = userEmail.ifBlank { "Cloud-synced account" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier.testTag("reset_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset paper portfolio",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Total Equity Hero Card
        item {
            val retColor = if (summary.totalReturnDollar >= 0) BullEmeraldBright else BearCoralBright
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    (if (summary.totalReturnDollar >= 0) BullEmeraldContainer else BearCoralContainer).copy(alpha = 0.45f),
                                    ObsidianSurface
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Text(
                        text = "TOTAL PAPER EQUITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = Formatters.currency(summary.totalEquity),
                        style = FinancialTextStyles.HeroPrice,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${Formatters.signedCurrency(summary.totalReturnDollar)} (${Formatters.signedPercent(summary.totalReturnPct)}) all-time",
                        style = MaterialTheme.typography.labelMedium,
                        color = retColor
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = "Buying Power",
                            value = Formatters.currency(summary.cashBalance),
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Invested Value",
                            value = Formatters.currency(summary.holdingsMarketValue),
                            subtitle = "P&L ${Formatters.signedPercent(summary.totalUnrealizedPnlPct)}",
                            accent = if (summary.totalUnrealizedPnl >= 0) BullEmeraldBright else BearCoralBright,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Actionable Sell Alert Banner if any owned holding has a bearish signal today
        if (summary.sellAlertCount > 0) {
            item {
                Surface(
                    color = BearCoralContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BearCoralBright.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Sell alert",
                            tint = BearCoralBright,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "${summary.sellAlertCount} of your holdings triggered a Sell or Strong Sell signal today. Tap a position to review trim levels.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BearCoralBright
                        )
                    }
                }
            }
        }

        // Holdings Section
        item {
            Text(
                text = "Active Positions",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        when (holdingsState) {
            CloudUiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BullEmerald)
                    }
                }
            }
            is CloudUiState.Error -> {
                item {
                    Text(holdingsState.message, color = BearCoralBright, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is CloudUiState.Success -> {
                val holdings = holdingsState.data
                if (holdings.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = "No positions",
                                    tint = BullEmeraldBright,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "No open paper trades yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Practice buying top-conviction signals risk-free with $100,000 in virtual cash.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                OutlinedButton(
                                    onClick = onExploreSignals,
                                    modifier = Modifier.testTag("browse_buys_button")
                                ) {
                                    Text("Browse Buy Picks")
                                }
                            }
                        }
                    }
                } else {
                    items(holdings, key = { it.ticker }) { h ->
                        HoldingRowCard(holding = h, onClick = { onStockClick(h.ticker) })
                    }
                }
            }
        }

        // Trade History Section
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Recent Trade Journal",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        when (tradesState) {
            CloudUiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BullEmerald, modifier = Modifier.size(24.dp))
                    }
                }
            }
            is CloudUiState.Error -> {
                item {
                    Text(tradesState.message, color = BearCoralBright, style = MaterialTheme.typography.bodySmall)
                }
            }
            is CloudUiState.Success -> {
                val trades = tradesState.data
                if (trades.isEmpty()) {
                    item {
                        Text(
                            text = "Executed buy and sell paper orders will appear here with timestamps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(trades.take(20), key = { it.id.ifBlank { "${it.ticker}_${it.createdAt}" } }) { trade ->
                        TradeHistoryRow(trade = trade, onClick = { onStockClick(trade.ticker) })
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HoldingRowCard(
    holding: PortfolioHolding,
    onClick: () -> Unit
) {
    val analysis = MarketCatalog.getAnalysis(holding.ticker)
    val currentPrice = analysis?.currentPrice ?: holding.avgCost
    val marketVal = currentPrice * holding.shares
    val pnl = (currentPrice - holding.avgCost) * holding.shares
    val pnlPct = if (holding.avgCost > 0) ((currentPrice - holding.avgCost) / holding.avgCost) * 100.0 else 0.0
    val pnlColor = if (pnl >= 0) BullEmeraldBright else BearCoralBright

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("holding_card_${holding.ticker.lowercase()}"),
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (analysis?.signal?.isBearish == true) BearCoralBright.copy(alpha = 0.55f) else ObsidianBorder
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TickerAvatar(
                    ticker = holding.ticker,
                    signal = analysis?.signal ?: SignalRating.HOLD
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = holding.ticker,
                            style = FinancialTextStyles.Ticker,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (analysis != null) {
                            SignalBadge(signal = analysis.signal, compact = true)
                        }
                    }
                    Text(
                        text = "${Formatters.shares(holding.shares)} sh · Avg ${Formatters.price(holding.avgCost)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.currency(marketVal),
                        style = FinancialTextStyles.CardPrice,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${Formatters.signedCurrency(pnl)} (${Formatters.signedPercent(pnlPct)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = pnlColor
                    )
                }
            }

            if (analysis?.signal?.isBearish == true) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Action tip: Today's signal is ${analysis.signal.label} — consider trimming or setting a stop near ${Formatters.price(analysis.stopLossPrice)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BearCoralBright
                )
            }
        }
    }
}

@Composable
private fun TradeHistoryRow(
    trade: TradeRecord,
    onClick: () -> Unit
) {
    val isBuy = trade.side == "BUY"
    val sideColor = if (isBuy) BullEmeraldBright else BearCoralBright
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = ObsidianSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = sideColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = trade.side,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = sideColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Column {
                    Text(
                        text = "${trade.ticker} · ${Formatters.shares(trade.shares)} sh @ ${Formatters.price(trade.price)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${Formatters.timestamp(trade.createdAt)} · Signal: ${SignalRating.fromRaw(trade.signalAtTrade).label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = Formatters.currency(trade.totalValue),
                style = FinancialTextStyles.CardPrice,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
