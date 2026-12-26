package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.MarketCatalog
import com.example.data.TradingRepository
import com.example.data.WatchlistItem
import com.example.ui.components.WatchlistTargetDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PortfolioScreen
import com.example.ui.screens.ScreenerScreen
import com.example.ui.screens.StockDetailScreen
import com.example.ui.screens.TodaySignalsScreen
import com.example.ui.screens.WatchlistScreen
import com.example.ui.theme.BearCoral
import com.example.ui.theme.BullEmeraldBright
import com.example.ui.theme.BullEmeraldContainer
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun PulseTradeApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedPulseTradeShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Trader",
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedPulseTradeShell(
    currentUserId: String,
    displayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: PulseTradeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PulseTradeViewModel(TradingRepository(db), currentUserId)
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val todayFilter by viewModel.todayFilter.collectAsStateWithLifecycle()
    val filteredToday by viewModel.filteredTodaySignals.collectAsStateWithLifecycle()
    val screenerFilter by viewModel.screenerFilter.collectAsStateWithLifecycle()
    val filteredScreener by viewModel.filteredScreener.collectAsStateWithLifecycle()
    val selectedTicker by viewModel.selectedTicker.collectAsStateWithLifecycle()

    val watchlistState by viewModel.watchlistState.collectAsStateWithLifecycle()
    val holdingsState by viewModel.holdingsState.collectAsStateWithLifecycle()
    val tradesState by viewModel.tradesState.collectAsStateWithLifecycle()
    val portfolioSummary by viewModel.portfolioSummary.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var editingWatchlistItem by remember { mutableStateOf<WatchlistItem?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val watchedList = (watchlistState as? CloudUiState.Success)?.data.orEmpty()
    val watchedTickers = remember(watchedList) { watchedList.map { it.ticker }.toSet() }
    val holdingsList = (holdingsState as? CloudUiState.Success)?.data.orEmpty()

    val activeWatchItem = editingWatchlistItem
    if (activeWatchItem != null) {
        WatchlistTargetDialog(
            ticker = activeWatchItem.ticker,
            currentPrice = MarketCatalog.getAnalysis(activeWatchItem.ticker)?.currentPrice,
            initialBuyTarget = activeWatchItem.targetBuyPrice,
            initialSellTarget = activeWatchItem.targetSellPrice,
            initialNote = activeWatchItem.note,
            onDismiss = { editingWatchlistItem = null },
            onSave = { buy, sell, note ->
                viewModel.saveWatchlistTargets(activeWatchItem.ticker, buy, sell, note) {
                    editingWatchlistItem = null
                }
            }
        )
    }

    val detailAnalysis = selectedTicker?.let { viewModel.getAnalysis(it) }
    if (detailAnalysis != null) {
        Scaffold(
            containerColor = ObsidianCanvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            StockDetailScreen(
                analysis = detailAnalysis,
                watchlistItem = watchedList.firstOrNull { it.ticker == detailAnalysis.stock.ticker },
                holding = holdingsList.firstOrNull { it.ticker == detailAnalysis.stock.ticker },
                availableCash = portfolioSummary.cashBalance,
                onBack = { viewModel.closeStockDetail() },
                onToggleWatchlist = {
                    viewModel.quickToggleWatchlist(
                        detailAnalysis.stock.ticker,
                        detailAnalysis.stock.ticker in watchedTickers
                    )
                },
                onSaveTargets = { buy, sell, note ->
                    viewModel.saveWatchlistTargets(detailAnalysis.stock.ticker, buy, sell, note)
                },
                onExecuteTrade = { side, shares, note ->
                    viewModel.placePaperTrade(
                        ticker = detailAnalysis.stock.ticker,
                        side = side,
                        shares = shares,
                        price = detailAnalysis.currentPrice,
                        signal = detailAnalysis.signal,
                        note = note
                    )
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianCanvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        sellAlertCount = portfolioSummary.sellAlertCount
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BullEmeraldBright,
                                    selectedTextColor = BullEmeraldBright,
                                    indicatorColor = BullEmeraldContainer
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        sellAlertCount = portfolioSummary.sellAlertCount
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BullEmeraldBright,
                                    selectedTextColor = BullEmeraldBright,
                                    indicatorColor = BullEmeraldContainer
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (selectedTab) {
                        AppTab.TODAY -> TodaySignalsScreen(
                            displayName = displayName,
                            buyCount = viewModel.strongBuyCount + viewModel.buyCount,
                            holdCount = viewModel.holdCount,
                            sellCount = viewModel.sellCount + viewModel.strongSellCount,
                            marketBiasScore = viewModel.marketBiasScore,
                            topBuys = viewModel.topBuyPicks,
                            topSells = viewModel.topSellAlerts,
                            selectedFilter = todayFilter,
                            filteredSignals = filteredToday,
                            watchedTickers = watchedTickers,
                            onFilterSelected = viewModel::selectTodayFilter,
                            onStockClick = viewModel::openStockDetail,
                            onWatchlistToggle = viewModel::quickToggleWatchlist,
                            onOpenScreener = { viewModel.selectTab(AppTab.SCREENER) }
                        )
                        AppTab.SCREENER -> ScreenerScreen(
                            filterState = screenerFilter,
                            results = filteredScreener,
                            watchedTickers = watchedTickers,
                            onQueryChange = viewModel::updateScreenerQuery,
                            onSignalChange = viewModel::updateScreenerSignal,
                            onSectorChange = viewModel::updateScreenerSector,
                            onSortChange = viewModel::updateScreenerSort,
                            onStockClick = viewModel::openStockDetail,
                            onWatchlistToggle = viewModel::quickToggleWatchlist
                        )
                        AppTab.WATCHLIST -> WatchlistScreen(
                            watchlistState = watchlistState,
                            onStockClick = viewModel::openStockDetail,
                            onEditTargets = { editingWatchlistItem = it },
                            onRemove = viewModel::removeFromWatchlist,
                            onExploreSignals = { viewModel.selectTab(AppTab.TODAY) }
                        )
                        AppTab.PORTFOLIO -> PortfolioScreen(
                            userEmail = userEmail,
                            summary = portfolioSummary,
                            holdingsState = holdingsState,
                            tradesState = tradesState,
                            onStockClick = viewModel::openStockDetail,
                            onExploreSignals = { viewModel.selectTab(AppTab.TODAY) },
                            onResetAccount = viewModel::resetAccount,
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    sellAlertCount: Int
) {
    val icon = when (tab) {
        AppTab.TODAY -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
        AppTab.SCREENER -> if (selected) Icons.Rounded.FilterList else Icons.Outlined.FilterList
        AppTab.WATCHLIST -> if (selected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
        AppTab.PORTFOLIO -> if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    }
    if (tab == AppTab.PORTFOLIO && sellAlertCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = BearCoral) {
                    Text("$sellAlertCount")
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}
