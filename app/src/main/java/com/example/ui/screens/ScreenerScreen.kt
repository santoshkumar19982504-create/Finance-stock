package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.ScreenerSort
import com.example.domain.SignalFilter
import com.example.domain.StockSector
import com.example.domain.StockSignalAnalysis
import com.example.ui.ScreenerFilterState
import com.example.ui.components.StockSignalRowCard
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.BullEmeraldBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface

@Composable
fun ScreenerScreen(
    filterState: ScreenerFilterState,
    results: List<StockSignalAnalysis>,
    watchedTickers: Set<String>,
    onQueryChange: (String) -> Unit,
    onSignalChange: (SignalFilter) -> Unit,
    onSectorChange: (StockSector) -> Unit,
    onSortChange: (ScreenerSort) -> Unit,
    onStockClick: (String) -> Unit,
    onWatchlistToggle: (String, Boolean) -> Unit,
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
                    text = "Signal Screener",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Filter shares by buy/sell rating, sector, RSI, and daily momentum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            OutlinedTextField(
                value = filterState.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("screener_search_input"),
                placeholder = { Text("Search ticker, company, or sector…") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search stocks",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (filterState.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    focusedBorderColor = BullEmerald,
                    unfocusedBorderColor = ObsidianBorder
                )
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SignalFilter.entries) { signal ->
                        FilterChip(
                            selected = filterState.signalFilter == signal,
                            onClick = { onSignalChange(signal) },
                            label = { Text(signal.label) },
                            modifier = Modifier.testTag("screener_signal_${signal.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BullEmerald.copy(alpha = 0.2f),
                                selectedLabelColor = BullEmeraldBright
                            )
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StockSector.entries) { sector ->
                        FilterChip(
                            selected = filterState.sectorFilter == sector,
                            onClick = { onSectorChange(sector) },
                            label = { Text(sector.label) },
                            modifier = Modifier.testTag("screener_sector_${sector.name.lowercase()}")
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ScreenerSort.entries) { sort ->
                        FilterChip(
                            selected = filterState.sort == sort,
                            onClick = { onSortChange(sort) },
                            label = { Text("Sort: ${sort.label}") },
                            modifier = Modifier.testTag("screener_sort_${sort.name.lowercase()}")
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${results.size} matching stocks",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (results.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SearchOff,
                        contentDescription = "No matches",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "No shares match your filters",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Try resetting sector or signal chips to broaden results.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(results, key = { it.stock.ticker }) { analysis ->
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
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
