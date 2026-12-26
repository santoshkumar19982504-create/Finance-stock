package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.StockSignalAnalysis
import com.example.ui.Formatters
import com.example.ui.theme.BearCoral
import com.example.ui.theme.BearCoralBright
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.BullEmeraldBright
import com.example.ui.theme.FinancialTextStyles
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface

@Composable
fun WatchlistTargetDialog(
    ticker: String,
    currentPrice: Double?,
    initialBuyTarget: Double?,
    initialSellTarget: Double?,
    initialNote: String?,
    onDismiss: () -> Unit,
    onSave: (buyTarget: Double?, sellTarget: Double?, note: String?) -> Unit
) {
    var buyText by remember(ticker, initialBuyTarget) {
        mutableStateOf(initialBuyTarget?.let { "%.2f".format(it) }.orEmpty())
    }
    var sellText by remember(ticker, initialSellTarget) {
        mutableStateOf(initialSellTarget?.let { "%.2f".format(it) }.orEmpty())
    }
    var noteText by remember(ticker, initialNote) { mutableStateOf(initialNote.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Column {
                Text("Price Alerts · $ticker")
                if (currentPrice != null) {
                    Text(
                        text = "Current price: ${Formatters.price(currentPrice)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = buyText,
                    onValueChange = { buyText = it; errorMsg = null },
                    label = { Text("Buy Target ($)") },
                    placeholder = { Text("Optional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("alert_buy_input")
                )
                OutlinedTextField(
                    value = sellText,
                    onValueChange = { sellText = it; errorMsg = null },
                    label = { Text("Sell Target ($)") },
                    placeholder = { Text("Optional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("alert_sell_input")
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 240) noteText = it },
                    label = { Text("Thesis Note (${noteText.length}/240)") },
                    placeholder = { Text("Why are you watching this share?") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("alert_note_input")
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = BearCoralBright, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val buyParsed = buyText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val sellParsed = sellText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    if (buyText.isNotBlank() && (buyParsed == null || buyParsed <= 0)) {
                        errorMsg = "Enter a valid positive buy target."
                        return@Button
                    }
                    if (sellText.isNotBlank() && (sellParsed == null || sellParsed <= 0)) {
                        errorMsg = "Enter a valid positive sell target."
                        return@Button
                    }
                    onSave(buyParsed, sellParsed, noteText.trim().ifBlank { null })
                },
                modifier = Modifier.testTag("alert_save_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BullEmerald,
                    contentColor = Color(0xFF022C22)
                )
            ) {
                Text("Save Alerts", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaperTradeSheet(
    analysis: StockSignalAnalysis,
    initialSide: String,
    availableCash: Double,
    heldShares: Double,
    onDismiss: () -> Unit,
    onSubmit: (side: String, shares: Double, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var side by remember(initialSide) { mutableStateOf(initialSide) }
    var sharesText by remember { mutableStateOf("5") }
    var noteText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedShares = sharesText.toDoubleOrNull() ?: 0.0
    val estimatedTotal = parsedShares * analysis.currentPrice
    val isBuy = side == "BUY"
    val accent = if (isBuy) BullEmerald else BearCoral

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Paper Trade · ${analysis.stock.ticker}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Market price ${Formatters.price(analysis.currentPrice)} · Simulated execution",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SignalBadge(signal = analysis.signal, compact = true)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = isBuy,
                    onClick = { side = "BUY"; errorMsg = null },
                    label = { Text("BUY", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f).testTag("trade_side_buy"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BullEmerald.copy(alpha = 0.22f),
                        selectedLabelColor = BullEmeraldBright
                    )
                )
                FilterChip(
                    selected = !isBuy,
                    onClick = { side = "SELL"; errorMsg = null },
                    label = { Text("SELL", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f).testTag("trade_side_sell"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BearCoral.copy(alpha = 0.22f),
                        selectedLabelColor = BearCoralBright
                    )
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isBuy) "AVAILABLE CASH" else "SHARES HELD",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isBuy) Formatters.currency(availableCash)
                            else "${Formatters.shares(heldShares)} sh",
                            style = FinancialTextStyles.CardPrice,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "EST. TOTAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.currency(estimatedTotal),
                            style = FinancialTextStyles.CardPrice,
                            color = if (isBuy) BullEmeraldBright else BearCoralBright
                        )
                    }
                }
            }

            OutlinedTextField(
                value = sharesText,
                onValueChange = { sharesText = it; errorMsg = null },
                label = { Text("Shares") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("trade_shares_input")
            )

            // Quick quantity pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickOptions = if (isBuy) listOf(1.0, 5.0, 10.0, 25.0)
                else listOf(1.0, (heldShares * 0.5).coerceAtLeast(1.0), heldShares.coerceAtLeast(1.0)).distinct()
                quickOptions.forEach { qty ->
                    OutlinedButton(
                        onClick = { sharesText = Formatters.shares(qty); errorMsg = null },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = if (!isBuy && qty == heldShares && heldShares > 0) "All"
                            else Formatters.shares(qty)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 240) noteText = it },
                label = { Text("Trade Note (optional)") },
                placeholder = { Text("e.g., Following RSI bounce signal") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("trade_note_input")
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = BearCoralBright, style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.35f).height(52.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        when {
                            parsedShares <= 0 -> errorMsg = "Enter a share quantity above 0."
                            isBuy && estimatedTotal > availableCash + 0.001 ->
                                errorMsg = "Insufficient buying power (${Formatters.currency(availableCash)})."
                            !isBuy && parsedShares > heldShares + 0.0001 ->
                                errorMsg = "You hold ${Formatters.shares(heldShares)} shares of ${analysis.stock.ticker}."
                            else -> onSubmit(side, parsedShares, noteText.trim().ifBlank { null })
                        }
                    },
                    modifier = Modifier
                        .weight(0.65f)
                        .height(52.dp)
                        .testTag("trade_submit_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (isBuy) Color(0xFF022C22) else Color.White
                    )
                ) {
                    Text(
                        text = if (isBuy) "Buy ${analysis.stock.ticker}" else "Sell ${analysis.stock.ticker}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
            Spacer(Modifier.width(1.dp))
        }
    }
}
