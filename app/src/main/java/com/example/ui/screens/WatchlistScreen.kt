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
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MarketCatalog
import com.example.data.WatchlistItem
import com.example.ui.CloudUiState
import com.example.ui.Formatters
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
fun WatchlistScreen(
    watchlistState: CloudUiState<List<WatchlistItem>>,
    onStockClick: (String) -> Unit,
    onEditTargets: (WatchlistItem) -> Unit,
    onRemove: (String) -> Unit,
    onExploreSignals: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Watchlist & Alerts",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Cloud-synced price targets compared live against today's signal price.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when (watchlistState) {
            CloudUiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BullEmerald)
                    }
                }
            }
            is CloudUiState.Error -> {
                item {
                    Surface(
                        color = BearCoralContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BearCoralBright.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = watchlistState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BearCoralBright,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is CloudUiState.Success -> {
                val items = watchlistState.data
                if (items.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkAdd,
                                    contentDescription = "Empty watchlist",
                                    tint = BullEmeraldBright,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "Your watchlist is empty",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap the bookmark icon on any Buy or Sell pick to track entry zones, exit targets, and thesis notes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = onExploreSignals,
                                    modifier = Modifier.testTag("explore_signals_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BullEmerald,
                                        contentColor = Color(0xFF022C22)
                                    )
                                ) {
                                    Text("Explore Today's Signals", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(items, key = { it.ticker }) { item ->
                        val analysis = MarketCatalog.getAnalysis(item.ticker)
                        WatchlistAlertCard(
                            item = item,
                            analysis = analysis,
                            onClick = { onStockClick(item.ticker) },
                            onEdit = { onEditTargets(item) },
                            onRemove = { onRemove(item.ticker) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun WatchlistAlertCard(
    item: WatchlistItem,
    analysis: com.example.domain.StockSignalAnalysis?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    val currentPrice = analysis?.currentPrice
    val hitBuyTarget = currentPrice != null && item.targetBuyPrice != null && currentPrice <= item.targetBuyPrice
    val hitSellTarget = currentPrice != null && item.targetSellPrice != null && currentPrice >= item.targetSellPrice

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("watchlist_card_${item.ticker.lowercase()}"),
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                hitBuyTarget -> BullEmerald.copy(alpha = 0.65f)
                hitSellTarget -> BearCoralBright.copy(alpha = 0.65f)
                else -> ObsidianBorder
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (analysis != null) {
                    TickerAvatar(ticker = item.ticker, signal = analysis.signal)
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.ticker,
                            style = FinancialTextStyles.Ticker,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (analysis != null) {
                            SignalBadge(signal = analysis.signal, compact = true)
                        }
                    }
                    Text(
                        text = analysis?.stock?.companyName ?: "Tracked equity",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (analysis != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = Formatters.price(analysis.currentPrice),
                            style = FinancialTextStyles.CardPrice,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = Formatters.signedPercent(analysis.dayChangePct),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (analysis.dayChangePct >= 0) BullEmeraldBright else BearCoralBright
                        )
                    }
                }
            }

            if (hitBuyTarget || hitSellTarget) {
                Spacer(Modifier.height(10.dp))
                val alertColor = if (hitBuyTarget) BullEmeraldBright else BearCoralBright
                val alertBg = if (hitBuyTarget) BullEmeraldContainer else BearCoralContainer
                val alertText = if (hitBuyTarget) {
                    "Buy zone triggered: price is at or below ${Formatters.price(item.targetBuyPrice!!)}"
                } else {
                    "Sell target reached: price is at or above ${Formatters.price(item.targetSellPrice!!)}"
                }
                Surface(
                    color = alertBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Target reached",
                            tint = alertColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = alertText,
                            style = MaterialTheme.typography.labelSmall,
                            color = alertColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "BUY ≤ ${item.targetBuyPrice?.let { Formatters.price(it) } ?: "—"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BullEmeraldBright
                        )
                        Text(
                            text = "SELL ≥ ${item.targetSellPrice?.let { Formatters.price(it) } ?: "—"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BearCoralBright
                        )
                    }
                    if (!item.note.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_target_${item.ticker.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit alert targets",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("remove_watch_${item.ticker.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove from watchlist",
                            tint = BearCoralBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
