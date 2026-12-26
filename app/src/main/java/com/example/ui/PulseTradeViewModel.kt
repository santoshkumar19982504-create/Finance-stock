package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountProfile
import com.example.data.MarketCatalog
import com.example.data.PortfolioHolding
import com.example.data.TradeRecord
import com.example.data.TradingRepository
import com.example.data.WatchlistItem
import com.example.data.unwrapFirestoreException
import com.example.domain.ScreenerSort
import com.example.domain.SignalFilter
import com.example.domain.SignalRating
import com.example.domain.StockSector
import com.example.domain.StockSignalAnalysis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    TODAY("Today"),
    SCREENER("Screener"),
    WATCHLIST("Watchlist"),
    PORTFOLIO("Portfolio")
}

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

data class ScreenerFilterState(
    val query: String = "",
    val signalFilter: SignalFilter = SignalFilter.ALL,
    val sectorFilter: StockSector = StockSector.ALL,
    val sort: ScreenerSort = ScreenerSort.CONVICTION
)

data class PortfolioSummary(
    val cashBalance: Double = 100_000.0,
    val startingCash: Double = 100_000.0,
    val holdingsMarketValue: Double = 0.0,
    val holdingsCostBasis: Double = 0.0,
    val totalEquity: Double = 100_000.0,
    val totalUnrealizedPnl: Double = 0.0,
    val totalUnrealizedPnlPct: Double = 0.0,
    val totalReturnDollar: Double = 0.0,
    val totalReturnPct: Double = 0.0,
    val sellAlertCount: Int = 0
)

class PulseTradeViewModel(
    private val repository: TradingRepository,
    val currentUserId: String
) : ViewModel() {

    val allAnalyses: List<StockSignalAnalysis> = MarketCatalog.allAnalyses

    val strongBuyCount: Int = allAnalyses.count { it.signal == SignalRating.STRONG_BUY }
    val buyCount: Int = allAnalyses.count { it.signal == SignalRating.BUY }
    val holdCount: Int = allAnalyses.count { it.signal == SignalRating.HOLD }
    val sellCount: Int = allAnalyses.count { it.signal == SignalRating.SELL }
    val strongSellCount: Int = allAnalyses.count { it.signal == SignalRating.STRONG_SELL }

    val topBuyPicks: List<StockSignalAnalysis> = allAnalyses
        .filter { it.signal.isBullish }
        .sortedByDescending { it.compositeBias }

    val topSellAlerts: List<StockSignalAnalysis> = allAnalyses
        .filter { it.signal.isBearish }
        .sortedBy { it.compositeBias }

    val marketBiasScore: Double = if (allAnalyses.isNotEmpty()) {
        allAnalyses.map { it.compositeBias }.average()
    } else 0.0

    private val _selectedTab = MutableStateFlow(AppTab.TODAY)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _todayFilter = MutableStateFlow(SignalFilter.ALL)
    val todayFilter: StateFlow<SignalFilter> = _todayFilter.asStateFlow()

    private val _selectedTicker = MutableStateFlow<String?>(null)
    val selectedTicker: StateFlow<String?> = _selectedTicker.asStateFlow()

    private val _screenerFilter = MutableStateFlow(ScreenerFilterState())
    val screenerFilter: StateFlow<ScreenerFilterState> = _screenerFilter.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val accountState: StateFlow<CloudUiState<AccountProfile>> =
        repository.observeAccount(currentUserId)
            .map<AccountProfile?, CloudUiState<AccountProfile>> { profile ->
                CloudUiState.Success(
                    profile ?: AccountProfile(userId = currentUserId, cashBalance = 100_000.0, startingCash = 100_000.0)
                )
            }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing account", root)
                emit(CloudUiState.Error(root.message ?: "Unable to load account balance."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    val watchlistState: StateFlow<CloudUiState<List<WatchlistItem>>> =
        repository.observeWatchlist(currentUserId)
            .map<List<WatchlistItem>, CloudUiState<List<WatchlistItem>>> { CloudUiState.Success(it) }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing watchlist", root)
                emit(CloudUiState.Error(root.message ?: "Unable to load watchlist."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    val holdingsState: StateFlow<CloudUiState<List<PortfolioHolding>>> =
        repository.observeHoldings(currentUserId)
            .map<List<PortfolioHolding>, CloudUiState<List<PortfolioHolding>>> { CloudUiState.Success(it) }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing holdings", root)
                emit(CloudUiState.Error(root.message ?: "Unable to load portfolio holdings."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    val tradesState: StateFlow<CloudUiState<List<TradeRecord>>> =
        repository.observeTrades(currentUserId)
            .map<List<TradeRecord>, CloudUiState<List<TradeRecord>>> { CloudUiState.Success(it) }
            .catch { error ->
                val fsErr = error.unwrapFirestoreException()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing trades", root)
                emit(CloudUiState.Error(root.message ?: "Unable to load trade history."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    val portfolioSummary: StateFlow<PortfolioSummary> =
        combine(accountState, holdingsState) { accState, holdState ->
            val acc = (accState as? CloudUiState.Success)?.data
            val cash = acc?.cashBalance ?: 100_000.0
            val start = acc?.startingCash ?: 100_000.0
            val holdings = (holdState as? CloudUiState.Success)?.data.orEmpty()

            var marketVal = 0.0
            var costBasis = 0.0
            var sellAlerts = 0
            for (h in holdings) {
                val analysis = MarketCatalog.getAnalysis(h.ticker)
                val px = analysis?.currentPrice ?: h.avgCost
                marketVal += px * h.shares
                costBasis += h.avgCost * h.shares
                if (analysis?.signal?.isBearish == true) sellAlerts++
            }
            val totalEq = cash + marketVal
            val unrealPnl = marketVal - costBasis
            val unrealPct = if (costBasis > 0) (unrealPnl / costBasis) * 100.0 else 0.0
            val retDollar = totalEq - start
            val retPct = if (start > 0) (retDollar / start) * 100.0 else 0.0

            PortfolioSummary(
                cashBalance = cash,
                startingCash = start,
                holdingsMarketValue = marketVal,
                holdingsCostBasis = costBasis,
                totalEquity = totalEq,
                totalUnrealizedPnl = unrealPnl,
                totalUnrealizedPnlPct = unrealPct,
                totalReturnDollar = retDollar,
                totalReturnPct = retPct,
                sellAlertCount = sellAlerts
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = PortfolioSummary()
        )

    val filteredTodaySignals: StateFlow<List<StockSignalAnalysis>> =
        todayFilter.map { filter ->
            when (filter) {
                SignalFilter.ALL -> allAnalyses
                SignalFilter.BUY -> allAnalyses.filter { it.signal.isBullish }
                    .sortedByDescending { it.compositeBias }
                SignalFilter.HOLD -> allAnalyses.filter { it.signal == SignalRating.HOLD }
                SignalFilter.SELL -> allAnalyses.filter { it.signal.isBearish }
                    .sortedBy { it.compositeBias }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = allAnalyses
        )

    val filteredScreener: StateFlow<List<StockSignalAnalysis>> =
        screenerFilter.map { f ->
            val q = f.query.trim().lowercase()
            allAnalyses
                .filter { analysis ->
                    val matchesQuery = q.isEmpty() ||
                        analysis.stock.ticker.lowercase().contains(q) ||
                        analysis.stock.companyName.lowercase().contains(q) ||
                        analysis.stock.sector.label.lowercase().contains(q)
                    val matchesSignal = when (f.signalFilter) {
                        SignalFilter.ALL -> true
                        SignalFilter.BUY -> analysis.signal.isBullish
                        SignalFilter.HOLD -> analysis.signal == SignalRating.HOLD
                        SignalFilter.SELL -> analysis.signal.isBearish
                    }
                    val matchesSector = f.sectorFilter == StockSector.ALL ||
                        analysis.stock.sector == f.sectorFilter
                    matchesQuery && matchesSignal && matchesSector
                }
                .let { list ->
                    when (f.sort) {
                        ScreenerSort.CONVICTION -> list.sortedByDescending { it.convictionScore }
                        ScreenerSort.CHANGE_DESC -> list.sortedByDescending { it.dayChangePct }
                        ScreenerSort.CHANGE_ASC -> list.sortedBy { it.dayChangePct }
                        ScreenerSort.RSI_ASC -> list.sortedBy { it.indicators.rsi14 }
                        ScreenerSort.RSI_DESC -> list.sortedByDescending { it.indicators.rsi14 }
                    }
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = allAnalyses
        )

    init {
        viewModelScope.launch {
            repository.ensureAccountInitialized(currentUserId)
                .onFailure { err ->
                    Log.w(TAG, "Account init deferred: ${err.message}")
                }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectTodayFilter(filter: SignalFilter) {
        _todayFilter.value = filter
    }

    fun openStockDetail(ticker: String) {
        _selectedTicker.value = ticker
    }

    fun closeStockDetail() {
        _selectedTicker.value = null
    }

    fun updateScreenerQuery(query: String) {
        _screenerFilter.value = _screenerFilter.value.copy(query = query)
    }

    fun updateScreenerSignal(filter: SignalFilter) {
        _screenerFilter.value = _screenerFilter.value.copy(signalFilter = filter)
    }

    fun updateScreenerSector(sector: StockSector) {
        _screenerFilter.value = _screenerFilter.value.copy(sectorFilter = sector)
    }

    fun updateScreenerSort(sort: ScreenerSort) {
        _screenerFilter.value = _screenerFilter.value.copy(sort = sort)
    }

    fun getAnalysis(ticker: String): StockSignalAnalysis? = MarketCatalog.getAnalysis(ticker)

    fun quickToggleWatchlist(ticker: String, currentlyWatched: Boolean) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = if (currentlyWatched) {
                repository.removeWatchlistItem(currentUserId, ticker)
            } else {
                val analysis = MarketCatalog.getAnalysis(ticker)
                repository.upsertWatchlistItem(
                    userId = currentUserId,
                    tickerRaw = ticker,
                    targetBuyPrice = analysis?.suggestedEntryLow?.let { "%.2f".format(it).toDouble() },
                    targetSellPrice = analysis?.targetExitPrice?.let { "%.2f".format(it).toDouble() },
                    noteRaw = null
                )
            }
            _isMutating.value = false
            result
                .onSuccess {
                    _toastMessage.emit(
                        if (currentlyWatched) "$ticker removed from watchlist"
                        else "$ticker added to watchlist with signal targets"
                    )
                }
                .onFailure {
                    _toastMessage.emit(it.message ?: "Unable to update watchlist")
                }
        }
    }

    fun saveWatchlistTargets(
        ticker: String,
        targetBuyPrice: Double?,
        targetSellPrice: Double?,
        note: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.upsertWatchlistItem(
                userId = currentUserId,
                tickerRaw = ticker,
                targetBuyPrice = targetBuyPrice,
                targetSellPrice = targetSellPrice,
                noteRaw = note
            )
            _isMutating.value = false
            result
                .onSuccess {
                    _toastMessage.emit("Saved alerts for $ticker")
                    onSuccess()
                }
                .onFailure {
                    _toastMessage.emit(it.message ?: "Could not save alert targets")
                }
        }
    }

    fun removeFromWatchlist(ticker: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.removeWatchlistItem(currentUserId, ticker)
            _isMutating.value = false
            result
                .onSuccess { _toastMessage.emit("Removed $ticker from watchlist") }
                .onFailure { _toastMessage.emit(it.message ?: "Could not remove $ticker") }
        }
    }

    fun placePaperTrade(
        ticker: String,
        side: String,
        shares: Double,
        price: Double,
        signal: SignalRating,
        note: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.executePaperTrade(
                userId = currentUserId,
                tickerRaw = ticker,
                side = side,
                shares = shares,
                price = price,
                signal = signal,
                noteRaw = note
            )
            _isMutating.value = false
            result
                .onSuccess {
                    val action = if (side == "BUY") "Bought" else "Sold"
                    _toastMessage.emit("$action ${Formatters.shares(shares)} $ticker @ ${Formatters.price(price)}")
                    onSuccess()
                }
                .onFailure {
                    _toastMessage.emit(it.message ?: "Paper trade failed")
                }
        }
    }

    fun resetAccount() {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.resetPaperAccount(currentUserId)
            _isMutating.value = false
            result
                .onSuccess { _toastMessage.emit("Paper account reset to $100,000.00") }
                .onFailure { _toastMessage.emit(it.message ?: "Could not reset account") }
        }
    }

    private companion object {
        const val TAG = "PulseTradeVM"
    }
}
