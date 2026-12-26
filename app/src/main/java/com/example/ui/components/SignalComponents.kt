package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Info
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
import androidx.compose.ui.unit.sp
import com.example.domain.SignalRating
import com.example.domain.StockSignalAnalysis
import com.example.ui.Formatters
import com.example.ui.theme.BearCoral
import com.example.ui.theme.BearCoralBright
import com.example.ui.theme.BearCoralContainer
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.BullEmeraldBright
import com.example.ui.theme.BullEmeraldContainer
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.HoldAmber
import com.example.ui.theme.HoldAmberBright
import com.example.ui.theme.HoldAmberContainer
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface

fun signalForegroundColor(signal: SignalRating): Color = when (signal) {
    SignalRating.STRONG_BUY -> BullEmeraldBright
    SignalRating.BUY -> BullEmerald
    SignalRating.HOLD -> HoldAmberBright
    SignalRating.SELL -> BearCoralBright
    SignalRating.STRONG_SELL -> BearCoral
}

fun signalContainerColor(signal: SignalRating): Color = when (signal) {
    SignalRating.STRONG_BUY -> BullEmeraldContainer
    SignalRating.BUY -> BullEmeraldContainer.copy(alpha = 0.72f)
    SignalRating.HOLD -> HoldAmberContainer
    SignalRating.SELL -> BearCoralContainer.copy(alpha = 0.78f)
    SignalRating.STRONG_SELL -> BearCoralContainer
}

@Composable
fun SignalBadge(
    signal: SignalRating,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val fg = signalForegroundColor(signal)
    val bg = signalContainerColor(signal)
    val icon = when {
        signal.isBullish -> Icons.AutoMirrored.Rounded.TrendingUp
        signal.isBearish -> Icons.AutoMirrored.Rounded.TrendingDown
        else -> Icons.AutoMirrored.Rounded.TrendingFlat
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 3.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = signal.label,
                tint = fg,
                modifier = Modifier.size(if (compact) 12.dp else 14.dp)
            )
            Text(
                text = signal.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.5.sp else 10.sp,
                    letterSpacing = 0.5.sp
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ConvictionBar(
    score: Int,
    signal: SignalRating,
    modifier: Modifier = Modifier
) {
    val color = signalForegroundColor(signal)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((score / 100f).coerceIn(0.08f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = "$score",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color
        )
    }
}

@Composable
fun TickerAvatar(
    ticker: String,
    signal: SignalRating,
    modifier: Modifier = Modifier
) {
    val accent = signalForegroundColor(signal)
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(signalContainerColor(signal)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ticker.take(2),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}

@Composable
fun StockSignalRowCard(
    analysis: StockSignalAnalysis,
    isWatched: Boolean,
    onCardClick: () -> Unit,
    onWatchlistToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUp = analysis.dayChangePct >= 0
    val changeColor = if (isUp) BullEmeraldBright else BearCoralBright
    val closes = analysis.stock.bars.takeLast(24).map { it.close }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stock_card_${analysis.stock.ticker.lowercase()}")
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onCardClick),
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TickerAvatar(ticker = analysis.stock.ticker, signal = analysis.signal)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = analysis.stock.ticker,
                            style = FinancialTextStyles.Ticker,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SignalBadge(signal = analysis.signal, compact = true)
                    }
                    Text(
                        text = "${analysis.stock.companyName} · ${analysis.stock.sector.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                SparklineCanvas(
                    values = closes,
                    lineColor = if (analysis.signal.isBearish) BearCoral else if (analysis.signal.isBullish) BullEmerald else HoldAmber,
                    modifier = Modifier
                        .width(56.dp)
                        .height(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.price(analysis.currentPrice),
                        style = FinancialTextStyles.CardPrice,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Formatters.signedPercent(analysis.dayChangePct),
                        style = MaterialTheme.typography.labelMedium,
                        color = changeColor
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = analysis.summaryReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "RSI ${"%.0f".format(analysis.indicators.rsi14)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "CONV",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ConvictionBar(
                            score = analysis.convictionScore,
                            signal = analysis.signal
                        )
                    }
                }
                IconButton(
                    onClick = onWatchlistToggle,
                    modifier = Modifier.testTag("watchlist_btn_${analysis.stock.ticker.lowercase()}")
                ) {
                    Icon(
                        imageVector = if (isWatched) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isWatched) "Remove from watchlist" else "Add to watchlist",
                        tint = if (isWatched) BullEmeraldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DisclaimerBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Data disclaimer",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Educational simulated market feed · Signals are rule-based indicators, not licensed financial advice.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.onSurface,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = FinancialTextStyles.MetricValue,
                color = accent,
                maxLines = 1
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
