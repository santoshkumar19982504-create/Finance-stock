package com.example.data

import com.example.domain.OhlcBar
import com.example.domain.SignalEngine
import com.example.domain.StockSeed
import com.example.domain.StockSector
import com.example.domain.StockSignalAnalysis
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlin.math.sin
import kotlin.random.Random

/**
 * Curated simulated equity universe (120 trading sessions each) for educational
 * quantitative signal analysis. Clearly surfaced in the UI as simulated market data.
 */
object MarketCatalog {

    private enum class Pattern {
        STRONG_UPTREND_BREAKOUT, // Strong Buy / Buy
        OVERSOLD_BOUNCE,         // Strong Buy / Buy
        STEADY_ACCUMULATION,     // Buy
        SIDEWAYS_BASE,           // Hold
        OVERBOUGHT_EXHAUSTION,   // Sell / Strong Sell
        BREAKDOWN_DOWNTREND      // Strong Sell / Sell
    }

    private data class StockSpec(
        val ticker: String,
        val name: String,
        val exchange: String,
        val sector: StockSector,
        val marketCap: String,
        val pe: Double,
        val divYield: Double,
        val buyPct: Int,
        val holdPct: Int,
        val sellPct: Int,
        val startPrice: Double,
        val pattern: Pattern,
        val volatility: Double,
        val avgVolume: Long,
        val seed: Int,
        val catalyst: String
    )

    private val specs = listOf(
        StockSpec(
            "NVDA", "NVIDIA Corp.", "NASDAQ", StockSector.SEMIS, "$3.42T", 48.2, 0.03,
            82, 14, 4, 108.0, Pattern.STRONG_UPTREND_BREAKOUT, 0.024, 48_500_000L, 101,
            "Next-gen AI accelerator backlog expanding into Q2 shipments"
        ),
        StockSpec(
            "MSFT", "Microsoft Corp.", "NASDAQ", StockSector.TECH, "$3.18T", 33.8, 0.72,
            78, 17, 5, 392.0, Pattern.STEADY_ACCUMULATION, 0.014, 21_400_000L, 102,
            "Azure enterprise AI seat adoption lifting recurring cloud margins"
        ),
        StockSpec(
            "AVGO", "Broadcom Inc.", "NASDAQ", StockSector.SEMIS, "$892B", 38.5, 1.15,
            79, 16, 5, 154.0, Pattern.STRONG_UPTREND_BREAKOUT, 0.022, 19_200_000L, 103,
            "Custom hyperscaler ASIC demand accelerating YoY revenue guidance"
        ),
        StockSpec(
            "LLY", "Eli Lilly & Co.", "NYSE", StockSector.HEALTH, "$760B", 52.1, 0.68,
            74, 20, 6, 775.0, Pattern.OVERSOLD_BOUNCE, 0.018, 3_600_000L, 104,
            "GLP-1 manufacturing expansion unlocks fresh supply capacity"
        ),
        StockSpec(
            "JPM", "JPMorgan Chase", "NYSE", StockSector.FINANCE, "$652B", 13.4, 2.18,
            66, 26, 8, 205.0, Pattern.STEADY_ACCUMULATION, 0.015, 9_800_000L, 105,
            "Net interest income resilience and rebounding deal advisory pipeline"
        ),
        StockSpec(
            "AAPL", "Apple Inc.", "NASDAQ", StockSector.TECH, "$3.56T", 31.6, 0.44,
            62, 27, 11, 224.0, Pattern.SIDEWAYS_BASE, 0.013, 41_200_000L, 106,
            "Services segment hits record share while hardware cycle consolidates"
        ),
        StockSpec(
            "AMZN", "Amazon.com Inc.", "NASDAQ", StockSector.CONSUMER, "$2.14T", 39.2, 0.0,
            84, 13, 3, 178.0, Pattern.STRONG_UPTREND_BREAKOUT, 0.019, 34_600_000L, 107,
            "AWS operating margin expansion paired with retail fulfillment gains"
        ),
        StockSpec(
            "GOOGL", "Alphabet Inc.", "NASDAQ", StockSector.TECH, "$2.08T", 22.9, 0.46,
            76, 19, 5, 166.0, Pattern.OVERSOLD_BOUNCE, 0.017, 24_800_000L, 108,
            "Search ad pricing steady with Cloud backlog reaching new highs"
        ),
        StockSpec(
            "META", "Meta Platforms", "NASDAQ", StockSector.TECH, "$1.49T", 26.4, 0.34,
            71, 21, 8, 535.0, Pattern.OVERBOUGHT_EXHAUSTION, 0.023, 14_300_000L, 109,
            "Strong ad impressions offset by elevated 2027 capex guidance"
        ),
        StockSpec(
            "TSLA", "Tesla Inc.", "NASDAQ", StockSector.CONSUMER, "$1.02T", 68.4, 0.0,
            34, 28, 38, 255.0, Pattern.OVERBOUGHT_EXHAUSTION, 0.036, 78_000_000L, 110,
            "Rally stretched far above moving averages amid margin pressure"
        ),
        StockSpec(
            "AMD", "Advanced Micro Devices", "NASDAQ", StockSector.SEMIS, "$234B", 34.7, 0.0,
            69, 24, 7, 152.0, Pattern.OVERSOLD_BOUNCE, 0.028, 39_100_000L, 111,
            "Data center GPU share gains setting up rebound from support band"
        ),
        StockSpec(
            "UNH", "UnitedHealth Group", "NYSE", StockSector.HEALTH, "$496B", 18.9, 1.56,
            64, 28, 8, 540.0, Pattern.SIDEWAYS_BASE, 0.015, 4_100_000L, 112,
            "Defensive cash flow balanced by medical loss ratio scrutiny"
        ),
        StockSpec(
            "V", "Visa Inc.", "NYSE", StockSector.FINANCE, "$588B", 29.8, 0.78,
            73, 22, 5, 278.0, Pattern.STEADY_ACCUMULATION, 0.012, 6_400_000L, 113,
            "Cross-border payment volume accelerating into holiday travel peak"
        ),
        StockSpec(
            "XOM", "Exxon Mobil Corp.", "NYSE", StockSector.ENERGY, "$492B", 13.8, 3.42,
            45, 36, 19, 121.0, Pattern.BREAKDOWN_DOWNTREND, 0.016, 15_700_000L, 114,
            "Softer crude strip pricing weighing on upstream near-term margins"
        ),
        StockSpec(
            "COST", "Costco Wholesale", "NASDAQ", StockSector.CONSUMER, "$410B", 51.4, 0.52,
            52, 34, 14, 868.0, Pattern.OVERBOUGHT_EXHAUSTION, 0.014, 2_200_000L, 115,
            "Premium valuation leaves narrow room for comp-sales normalization"
        ),
        StockSpec(
            "INTC", "Intel Corp.", "NASDAQ", StockSector.SEMIS, "$98B", 0.0, 0.0,
            18, 44, 38, 31.5, Pattern.BREAKDOWN_DOWNTREND, 0.032, 62_400_000L, 116,
            "Foundry turnaround delays and client PC share erosion persist"
        ),
        StockSpec(
            "BA", "Boeing Co.", "NYSE", StockSector.ENERGY, "$118B", 0.0, 0.0,
            26, 39, 35, 198.0, Pattern.BREAKDOWN_DOWNTREND, 0.027, 11_900_000L, 117,
            "Delivery cadence headwinds keeping free cash flow under pressure"
        ),
        StockSpec(
            "GS", "Goldman Sachs", "NYSE", StockSector.FINANCE, "$184B", 14.9, 2.08,
            61, 31, 8, 512.0, Pattern.SIDEWAYS_BASE, 0.017, 2_900_000L, 118,
            "Trading desk revenue steady while IPO calendar gradually reopens"
        )
    )

    val allAnalyses: List<StockSignalAnalysis> by lazy {
        specs.map { spec ->
            val seed = StockSeed(
                ticker = spec.ticker,
                companyName = spec.name,
                exchange = spec.exchange,
                sector = spec.sector,
                marketCapLabel = spec.marketCap,
                peRatio = spec.pe,
                dividendYield = spec.divYield,
                analystBuyPct = spec.buyPct,
                analystHoldPct = spec.holdPct,
                analystSellPct = spec.sellPct,
                catalystHeadline = spec.catalyst,
                bars = generateBars(spec)
            )
            SignalEngine.analyze(seed)
        }.sortedByDescending { it.convictionScore }
    }

    private val analysisByTicker: Map<String, StockSignalAnalysis> by lazy {
        allAnalyses.associateBy { it.stock.ticker }
    }

    fun getAnalysis(ticker: String): StockSignalAnalysis? = analysisByTicker[ticker]

    private fun generateBars(spec: StockSpec): List<OhlcBar> {
        val totalBars = 120
        val rng = Random(spec.seed)
        val bars = mutableListOf<OhlcBar>()
        var price = spec.startPrice

        for (i in 0 until totalBars) {
            val t = i.toDouble() / (totalBars - 1).toDouble()
            val drift = when (spec.pattern) {
                Pattern.STRONG_UPTREND_BREAKOUT -> when {
                    t < 0.55 -> -0.0004
                    t < 0.80 -> 0.0038
                    else -> 0.0072
                }
                Pattern.OVERSOLD_BOUNCE -> when {
                    t < 0.58 -> 0.0014
                    t < 0.90 -> -0.0085
                    else -> 0.0042
                }
                Pattern.STEADY_ACCUMULATION -> when {
                    t < 0.45 -> -0.0005
                    else -> 0.0032
                }
                Pattern.SIDEWAYS_BASE -> sin(i * 0.23) * 0.0042
                Pattern.OVERBOUGHT_EXHAUSTION -> when {
                    t < 0.65 -> 0.0012
                    else -> 0.0082
                }
                Pattern.BREAKDOWN_DOWNTREND -> when {
                    t < 0.40 -> 0.0008
                    t < 0.72 -> -0.0036
                    else -> -0.0074
                }
            }

            val noise = (rng.nextDouble() - 0.5) * spec.volatility * 1.15
            val open = price
            val close = max(5.0, open * (1.0 + drift + noise))
            val wickUp = abs(rng.nextDouble() * spec.volatility * 0.65)
            val wickDown = abs(rng.nextDouble() * spec.volatility * 0.65)
            val high = max(open, close) * (1.0 + wickUp)
            val low = min(open, close) * (1.0 - wickDown)

            val isFinalBars = i >= totalBars - 3
            val volMultiplier = when {
                isFinalBars && (spec.pattern == Pattern.STRONG_UPTREND_BREAKOUT || spec.pattern == Pattern.BREAKDOWN_DOWNTREND) ->
                    1.48 + rng.nextDouble() * 0.45
                isFinalBars && spec.pattern == Pattern.OVERSOLD_BOUNCE -> 1.32 + rng.nextDouble() * 0.25
                else -> 0.78 + rng.nextDouble() * 0.48
            }
            val volume = (spec.avgVolume * volMultiplier).toLong()

            val monthNames = listOf("Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            val mIdx = ((i * monthNames.size) / totalBars).coerceIn(0, monthNames.lastIndex)
            val dayInMonth = ((i % 20) + 1)
            val dateLabel = "${monthNames[mIdx]} $dayInMonth"

            bars += OhlcBar(
                dayIndex = i,
                dateLabel = dateLabel,
                open = round2(open),
                high = round2(high),
                low = round2(low),
                close = round2(close),
                volume = volume
            )
            price = close
        }
        return bars
    }

    private fun min(a: Double, b: Double): Double = if (a < b) a else b
    private fun round2(v: Double): Double = round(v * 100.0) / 100.0
}
