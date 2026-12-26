package com.example.domain

enum class SignalRating(val label: String, val shortLabel: String, val isBullish: Boolean, val isBearish: Boolean) {
    STRONG_BUY("Strong Buy", "STRONG BUY", true, false),
    BUY("Buy", "BUY", true, false),
    HOLD("Hold", "HOLD", false, false),
    SELL("Sell", "SELL", false, true),
    STRONG_SELL("Strong Sell", "STRONG SELL", false, true);

    val firestoreValue: String get() = name

    companion object {
        fun fromRaw(raw: String?): SignalRating =
            entries.firstOrNull { it.name == raw } ?: HOLD
    }
}

enum class SignalFilter(val label: String) {
    ALL("All"),
    BUY("Buy"),
    HOLD("Hold"),
    SELL("Sell")
}

enum class StockSector(val label: String) {
    ALL("All"),
    TECH("Tech"),
    SEMIS("Semis"),
    FINANCE("Finance"),
    HEALTH("Health"),
    CONSUMER("Consumer"),
    ENERGY("Energy")
}

enum class ScreenerSort(val label: String) {
    CONVICTION("Conviction"),
    CHANGE_DESC("Top Gainers"),
    CHANGE_ASC("Top Losers"),
    RSI_ASC("Most Oversold"),
    RSI_DESC("Most Overbought")
}

enum class ChartTimeframe(val label: String, val bars: Int) {
    D1("1D", 14),
    W1("1W", 22),
    M1("1M", 32),
    M3("3M", 65),
    M6("6M", 120)
}

data class OhlcBar(
    val dayIndex: Int,
    val dateLabel: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

data class StockSeed(
    val ticker: String,
    val companyName: String,
    val exchange: String,
    val sector: StockSector,
    val marketCapLabel: String,
    val peRatio: Double,
    val dividendYield: Double,
    val analystBuyPct: Int,
    val analystHoldPct: Int,
    val analystSellPct: Int,
    val catalystHeadline: String,
    val bars: List<OhlcBar>
)

data class IndicatorBreakdown(
    val rsi14: Double,
    val macdLine: Double,
    val macdSignal: Double,
    val macdHistogram: Double,
    val sma20: Double,
    val sma50: Double,
    val sma20Series: List<Double?>,
    val sma50Series: List<Double?>,
    val volumeRatio: Double,
    val supportLevel: Double,
    val resistanceLevel: Double,
    val distanceFrom52wHighPct: Double
)

data class StockSignalAnalysis(
    val stock: StockSeed,
    val currentPrice: Double,
    val previousClose: Double,
    val dayChangeDollar: Double,
    val dayChangePct: Double,
    val weekChangePct: Double,
    val monthChangePct: Double,
    val signal: SignalRating,
    val convictionScore: Int, // 0..100 (higher = stronger conviction in the signal's direction)
    val compositeBias: Double, // -100..+100 (positive = bullish, negative = bearish)
    val suggestedEntryLow: Double,
    val suggestedEntryHigh: Double,
    val targetExitPrice: Double,
    val stopLossPrice: Double,
    val riskRewardRatio: Double,
    val summaryReason: String,
    val bullishDrivers: List<String>,
    val bearishRisks: List<String>,
    val indicators: IndicatorBreakdown
)
