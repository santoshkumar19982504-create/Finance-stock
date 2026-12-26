package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AccountProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cashBalance: Double = 100_000.0,
    val startingCash: Double = 100_000.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ticker: String = "",
    val targetBuyPrice: Double? = null,
    val targetSellPrice: Double? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PortfolioHolding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ticker: String = "",
    val shares: Double = 0.0,
    val avgCost: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TradeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val ticker: String = "",
    val side: String = "BUY",
    val shares: Double = 0.0,
    val price: Double = 0.0,
    val totalValue: Double = 0.0,
    val signalAtTrade: String = "HOLD",
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)
