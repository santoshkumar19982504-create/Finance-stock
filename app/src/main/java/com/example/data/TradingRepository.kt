package com.example.data

import com.example.domain.SignalRating
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val DEFAULT_STARTING_CASH = 100_000.0
private val TICKER_REGEX = Regex("^[A-Z0-9\\-]{1,10}$")

class TradingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access your cloud portfolio.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Active account changed; refusing cross-user operation.")
        }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    fun observeAccount(userId: String): Flow<AccountProfile?> = flow {
        val uid = requireUserId(userId)
        val docRef = userRoot(uid).collection("profile").document("account")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AccountProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeWatchlist(userId: String): Flow<List<WatchlistItem>> = flow {
        val uid = requireUserId(userId)
        val colRef = userRoot(uid).collection("watchlist")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.ticker }
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeHoldings(userId: String): Flow<List<PortfolioHolding>> = flow {
        val uid = requireUserId(userId)
        val colRef = userRoot(uid).collection("holdings")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PortfolioHolding::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.ticker }
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeTrades(userId: String): Flow<List<TradeRecord>> = flow {
        val uid = requireUserId(userId)
        val query = userRoot(uid).collection("trades")
            .orderBy("createdAt", Query.Direction.DESCENDING)
        val path = "users/$uid/trades"
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TradeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureAccountInitialized(userId: String): Result<Unit> {
        val docPath = "users/$userId/profile/account"
        return try {
            val uid = requireUserId(userId)
            val docRef = userRoot(uid).collection("profile").document("account")
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "cashBalance" to DEFAULT_STARTING_CASH,
                    "startingCash" to DEFAULT_STARTING_CASH,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertWatchlistItem(
        userId: String,
        tickerRaw: String,
        targetBuyPrice: Double?,
        targetSellPrice: Double?,
        noteRaw: String?
    ): Result<Unit> {
        val ticker = tickerRaw.uppercase().trim()
        val docPath = "users/$userId/watchlist/$ticker"
        return try {
            val uid = requireUserId(userId)
            require(TICKER_REGEX.matches(ticker)) { "Invalid ticker symbol." }
            val cleanNote = noteRaw?.trim()?.takeIf { it.isNotEmpty() }?.take(240)
            require(targetBuyPrice == null || (targetBuyPrice > 0.0 && targetBuyPrice <= 1_000_000.0)) {
                "Target buy price must be between \$0.01 and \$1,000,000."
            }
            require(targetSellPrice == null || (targetSellPrice > 0.0 && targetSellPrice <= 1_000_000.0)) {
                "Target sell price must be between \$0.01 and \$1,000,000."
            }

            val docRef = userRoot(uid).collection("watchlist").document(ticker)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("ticker", ticker)
                    targetBuyPrice?.let { put("targetBuyPrice", it) }
                    targetSellPrice?.let { put("targetSellPrice", it) }
                    cleanNote?.let { put("note", it) }
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["targetBuyPrice"] = targetBuyPrice ?: FieldValue.delete()
                updates["targetSellPrice"] = targetSellPrice ?: FieldValue.delete()
                updates["note"] = cleanNote ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeWatchlistItem(userId: String, tickerRaw: String): Result<Unit> {
        val ticker = tickerRaw.uppercase().trim()
        val docPath = "users/$userId/watchlist/$ticker"
        return try {
            val uid = requireUserId(userId)
            require(TICKER_REGEX.matches(ticker)) { "Invalid ticker symbol." }
            userRoot(uid).collection("watchlist").document(ticker).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun executePaperTrade(
        userId: String,
        tickerRaw: String,
        side: String,
        shares: Double,
        price: Double,
        signal: SignalRating,
        noteRaw: String? = null
    ): Result<Unit> {
        val ticker = tickerRaw.uppercase().trim()
        val path = "users/$userId/holdings/$ticker"
        return try {
            val uid = requireUserId(userId)
            require(TICKER_REGEX.matches(ticker)) { "Invalid ticker symbol." }
            require(side == "BUY" || side == "SELL") { "Order side must be BUY or SELL." }
            require(shares > 0.0 && shares <= 1_000_000.0) { "Enter a valid share quantity." }
            require(price > 0.0 && price <= 1_000_000.0) { "Invalid execution price." }

            val totalValue = shares * price
            require(totalValue > 0.0 && totalValue <= 100_000_000.0) { "Order exceeds limit." }
            val cleanNote = noteRaw?.trim()?.takeIf { it.isNotEmpty() }?.take(240)

            val accountRef = userRoot(uid).collection("profile").document("account")
            val holdingRef = userRoot(uid).collection("holdings").document(ticker)
            val tradeRef = userRoot(uid).collection("trades").document()

            db.runTransaction { tx ->
                val accountSnap = tx.get(accountRef)
                val holdingSnap = tx.get(holdingRef)

                val currentCash = if (accountSnap.exists()) {
                    accountSnap.getDouble("cashBalance") ?: DEFAULT_STARTING_CASH
                } else {
                    DEFAULT_STARTING_CASH
                }

                val currentShares = if (holdingSnap.exists()) {
                    holdingSnap.getDouble("shares") ?: 0.0
                } else 0.0

                val currentAvgCost = if (holdingSnap.exists()) {
                    holdingSnap.getDouble("avgCost") ?: 0.0
                } else 0.0

                val newCash: Double
                if (side == "BUY") {
                    if (totalValue > currentCash + 0.001) {
                        throw IllegalArgumentException(
                            "Insufficient paper cash. Available: $${"%.2f".format(currentCash)}"
                        )
                    }
                    newCash = (currentCash - totalValue).coerceAtLeast(0.0)
                    val newShares = currentShares + shares
                    val newAvgCost = ((currentShares * currentAvgCost) + totalValue) / newShares
                    if (holdingSnap.exists()) {
                        tx.update(
                            holdingRef,
                            mapOf(
                                "shares" to newShares,
                                "avgCost" to newAvgCost,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.set(
                            holdingRef,
                            mapOf(
                                "userId" to uid,
                                "ticker" to ticker,
                                "shares" to newShares,
                                "avgCost" to newAvgCost,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                } else {
                    if (shares > currentShares + 0.0001) {
                        throw IllegalArgumentException(
                            "You only hold ${"%.2f".format(currentShares)} shares of $ticker."
                        )
                    }
                    newCash = (currentCash + totalValue).coerceAtMost(100_000_000.0)
                    val remaining = currentShares - shares
                    if (remaining <= 0.0001) {
                        tx.delete(holdingRef)
                    } else {
                        tx.update(
                            holdingRef,
                            mapOf(
                                "shares" to remaining,
                                "avgCost" to currentAvgCost,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                if (accountSnap.exists()) {
                    tx.update(
                        accountRef,
                        mapOf(
                            "cashBalance" to newCash,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        accountRef,
                        mapOf(
                            "userId" to uid,
                            "cashBalance" to newCash,
                            "startingCash" to DEFAULT_STARTING_CASH,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val tradePayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("ticker", ticker)
                    put("side", side)
                    put("shares", shares)
                    put("price", price)
                    put("totalValue", totalValue)
                    put("signalAtTrade", signal.firestoreValue)
                    cleanNote?.let { put("note", it) }
                    put("createdAt", FieldValue.serverTimestamp())
                }
                tx.set(tradeRef, tradePayload)
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resetPaperAccount(userId: String): Result<Unit> {
        val path = "users/$userId/profile/account"
        return try {
            val uid = requireUserId(userId)
            val holdingsSnap = userRoot(uid).collection("holdings").get().await()
            val tradesSnap = userRoot(uid).collection("trades").get().await()
            val accountRef = userRoot(uid).collection("profile").document("account")
            val accountSnap = accountRef.get().await()

            val batch = db.batch()
            holdingsSnap.documents.forEach { batch.delete(it.reference) }
            tradesSnap.documents.forEach { batch.delete(it.reference) }
            if (accountSnap.exists()) {
                batch.update(
                    accountRef,
                    mapOf(
                        "cashBalance" to DEFAULT_STARTING_CASH,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    accountRef,
                    mapOf(
                        "userId" to uid,
                        "cashBalance" to DEFAULT_STARTING_CASH,
                        "startingCash" to DEFAULT_STARTING_CASH,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

internal fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? =
    generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
