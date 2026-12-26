package com.example.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Deterministic quantitative technical signal engine.
 * Computes RSI-14, MACD (12,26,9), SMA-20, SMA-50, volume spike ratio,
 * support/resistance, and transparent buy/sell conviction directly from OHLCV price history.
 */
object SignalEngine {

    fun analyze(stock: StockSeed): StockSignalAnalysis {
        val bars = stock.bars
        val closes = bars.map { it.close }
        val currentPrice = closes.last()
        val prevClose = if (closes.size >= 2) closes[closes.size - 2] else currentPrice
        val dayChangeDollar = currentPrice - prevClose
        val dayChangePct = if (prevClose > 0) (dayChangeDollar / prevClose) * 100.0 else 0.0

        val weekRef = closes.getOrElse(max(0, closes.size - 6)) { prevClose }
        val weekChangePct = if (weekRef > 0) ((currentPrice - weekRef) / weekRef) * 100.0 else 0.0

        val monthRef = closes.getOrElse(max(0, closes.size - 22)) { prevClose }
        val monthChangePct = if (monthRef > 0) ((currentPrice - monthRef) / monthRef) * 100.0 else 0.0

        val sma20Series = computeSmaSeries(closes, 20)
        val sma50Series = computeSmaSeries(closes, 50)
        val sma20 = sma20Series.lastOrNull() ?: currentPrice
        val sma50 = sma50Series.lastOrNull() ?: currentPrice

        val rsi14 = computeRsi(closes, 14)
        val (macdLine, macdSignal, macdHist) = computeMacd(closes)

        val recentVol = bars.last().volume.toDouble()
        val avgVolBars = bars.dropLast(1).takeLast(20)
        val avgVol = if (avgVolBars.isNotEmpty()) avgVolBars.map { it.volume }.average() else recentVol
        val volumeRatio = if (avgVol > 0) recentVol / avgVol else 1.0

        val window20 = bars.takeLast(25)
        val support = window20.minOf { it.low }
        val resistance = window20.maxOf { it.high }
        val highAll = bars.maxOf { it.high }
        val distFromHighPct = if (highAll > 0) ((currentPrice - highAll) / highAll) * 100.0 else 0.0

        val prevSma20 = sma20Series.getOrNull(sma20Series.size - 5) ?: sma20
        val prevSma50 = sma50Series.getOrNull(sma50Series.size - 5) ?: sma50

        var bias = 0.0
        val bullishDrivers = mutableListOf<String>()
        val bearishRisks = mutableListOf<String>()

        // 1. RSI-14 Mean Reversion & Momentum
        when {
            rsi14 <= 32.0 -> {
                bias += 28.0
                bullishDrivers += "RSI (${format1(rsi14)}) is deeply oversold — high rebound probability"
            }
            rsi14 <= 44.0 -> {
                bias += 12.0
                bullishDrivers += "RSI (${format1(rsi14)}) sits in attractive accumulation zone"
            }
            rsi14 >= 72.0 -> {
                bias -= 28.0
                bearishRisks += "RSI (${format1(rsi14)}) is overbought — pullback or profit-taking risk"
            }
            rsi14 >= 64.0 -> {
                bias -= 10.0
                bearishRisks += "RSI (${format1(rsi14)}) is heating up near upper resistance"
            }
            else -> {
                bullishDrivers += "RSI (${format1(rsi14)}) remains balanced without overheating"
            }
        }

        // 2. Moving Average Trend Structure (SMA-20 vs SMA-50)
        val aboveSma20 = currentPrice >= sma20
        val aboveSma50 = currentPrice >= sma50
        val goldenCross = prevSma20 <= prevSma50 && sma20 > sma50
        val deathCross = prevSma20 >= prevSma50 && sma20 < sma50

        when {
            goldenCross -> {
                bias += 26.0
                bullishDrivers += "Fresh golden cross: SMA-20 crossed above SMA-50"
            }
            deathCross -> {
                bias -= 26.0
                bearishRisks += "Fresh death cross: SMA-20 broke below SMA-50"
            }
            sma20 > sma50 && aboveSma20 -> {
                bias += 16.0
                bullishDrivers += "Price ($${format2(currentPrice)}) holds above rising SMA-20 & SMA-50"
            }
            sma20 < sma50 && !aboveSma20 -> {
                bias -= 16.0
                bearishRisks += "Trading below declining SMA-20 & SMA-50 downtrend"
            }
            !aboveSma20 && aboveSma50 -> {
                bias += 4.0
                bearishRisks += "Short-term pullback below SMA-20 ($${format2(sma20)})"
                bullishDrivers += "Longer trend intact above SMA-50 ($${format2(sma50)})"
            }
            else -> {
                bias -= 4.0
                bullishDrivers += "Reclaiming short-term SMA-20 ($${format2(sma20)})"
                bearishRisks += "Overhead supply remains at SMA-50 ($${format2(sma50)})"
            }
        }

        // 3. MACD Momentum Histogram
        when {
            macdHist > 0 && macdLine > macdSignal -> {
                bias += 18.0
                bullishDrivers += "MACD momentum bullish (+${format2(macdHist)} histogram)"
            }
            macdHist < 0 && macdLine < macdSignal -> {
                bias -= 18.0
                bearishRisks += "MACD turned bearish (${format2(macdHist)} histogram)"
            }
            else -> {
                bearishRisks += "MACD momentum flattening near zero line"
            }
        }

        // 4. Institutional Volume Confirmation
        if (volumeRatio >= 1.25) {
            if (dayChangePct >= 0) {
                bias += 12.0
                bullishDrivers += "Strong buying volume (${format1(volumeRatio)}x 20-day average)"
            } else {
                bias -= 12.0
                bearishRisks += "Heavy distribution volume (${format1(volumeRatio)}x 20-day average)"
            }
        } else if (volumeRatio < 0.8) {
            bearishRisks += "Lighter volume (${format1(volumeRatio)}x avg) lowers breakout certainty"
        }

        // 5. Analyst Consensus Skew
        val analystNet = stock.analystBuyPct - stock.analystSellPct
        bias += (analystNet * 0.22).coerceIn(-16.0, 16.0)
        if (stock.analystBuyPct >= 65) {
            bullishDrivers += "${stock.analystBuyPct}% analyst Buy consensus supports upside"
        } else if (stock.analystSellPct >= 30) {
            bearishRisks += "${stock.analystSellPct}% analyst Sell ratings flag fundamental drag"
        }

        // 6. Support / Resistance Proximity
        val range = max(0.01, resistance - support)
        val posInRange = ((currentPrice - support) / range).coerceIn(0.0, 1.0)
        if (posInRange <= 0.24) {
            bias += 8.0
            bullishDrivers += "Trading near key support zone ($${format2(support)})"
        } else if (posInRange >= 0.88 && rsi14 > 65.0) {
            bias -= 8.0
            bearishRisks += "Testing crowded resistance ($${format2(resistance)})"
        }

        val clampedBias = bias.coerceIn(-100.0, 100.0)
        val signal = when {
            clampedBias >= 38.0 -> SignalRating.STRONG_BUY
            clampedBias >= 15.0 -> SignalRating.BUY
            clampedBias <= -38.0 -> SignalRating.STRONG_SELL
            clampedBias <= -15.0 -> SignalRating.SELL
            else -> SignalRating.HOLD
        }

        val convictionScore = when (signal) {
            SignalRating.STRONG_BUY, SignalRating.STRONG_SELL ->
                (76 + ((abs(clampedBias) - 38.0) * 0.35)).roundToInt().coerceIn(76, 96)
            SignalRating.BUY, SignalRating.SELL ->
                (60 + ((abs(clampedBias) - 15.0) * 0.65)).roundToInt().coerceIn(60, 77)
            SignalRating.HOLD ->
                (58 - (abs(clampedBias) * 0.7)).roundToInt().coerceIn(42, 62)
        }

        // Trade Levels (Entry Zone, Target Exit, Stop Loss)
        val atrPct = computeAtrPct(bars, 14).coerceIn(0.015, 0.065)
        val entryLow: Double
        val entryHigh: Double
        val targetExit: Double
        val stopLoss: Double

        if (signal.isBearish) {
            // For Sell signals: show trim zone & downside risk level
            entryLow = currentPrice * 0.992
            entryHigh = currentPrice * 1.015
            targetExit = max(support * 0.94, currentPrice * (1.0 - atrPct * 3.0))
            stopLoss = currentPrice * (1.0 + atrPct * 1.8)
        } else {
            entryLow = max(support * 0.99, currentPrice * (1.0 - atrPct * 0.55))
            entryHigh = currentPrice * (1.0 + atrPct * 0.25)
            targetExit = max(resistance * 1.04, currentPrice * (1.0 + atrPct * 3.4))
            stopLoss = min(support * 0.975, currentPrice * (1.0 - atrPct * 1.65))
        }

        val reward = abs(targetExit - currentPrice)
        val risk = max(0.01, abs(currentPrice - stopLoss))
        val rr = (reward / risk).coerceIn(0.8, 5.2)

        val summaryReason = when (signal) {
            SignalRating.STRONG_BUY -> bullishDrivers.firstOrNull() ?: "Multi-indicator bullish breakout"
            SignalRating.BUY -> bullishDrivers.firstOrNull() ?: "Favorable risk/reward entry zone"
            SignalRating.HOLD -> "Mixed momentum — wait for breakout above $${format2(resistance)}"
            SignalRating.SELL -> bearishRisks.firstOrNull() ?: "Momentum weakening; consider trimming"
            SignalRating.STRONG_SELL -> bearishRisks.firstOrNull() ?: "Overextended breakdown — protect gains"
        }

        return StockSignalAnalysis(
            stock = stock,
            currentPrice = currentPrice,
            previousClose = prevClose,
            dayChangeDollar = dayChangeDollar,
            dayChangePct = dayChangePct,
            weekChangePct = weekChangePct,
            monthChangePct = monthChangePct,
            signal = signal,
            convictionScore = convictionScore,
            compositeBias = clampedBias,
            suggestedEntryLow = entryLow,
            suggestedEntryHigh = entryHigh,
            targetExitPrice = targetExit,
            stopLossPrice = stopLoss,
            riskRewardRatio = rr,
            summaryReason = summaryReason,
            bullishDrivers = bullishDrivers.ifEmpty { listOf("Price stabilizing near recent session range") },
            bearishRisks = bearishRisks.ifEmpty { listOf("General market volatility remains a factor") },
            indicators = IndicatorBreakdown(
                rsi14 = rsi14,
                macdLine = macdLine,
                macdSignal = macdSignal,
                macdHistogram = macdHist,
                sma20 = sma20,
                sma50 = sma50,
                sma20Series = sma20Series,
                sma50Series = sma50Series,
                volumeRatio = volumeRatio,
                supportLevel = support,
                resistanceLevel = resistance,
                distanceFrom52wHighPct = distFromHighPct
            )
        )
    }

    private fun computeSmaSeries(values: List<Double>, period: Int): List<Double?> {
        val result = MutableList<Double?>(values.size) { null }
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= period) sum -= values[i - period]
            if (i >= period - 1) result[i] = sum / period
        }
        return result
    }

    private fun computeEmaSeries(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val k = 2.0 / (period + 1.0)
        val ema = MutableList(values.size) { values.first() }
        for (i in 1 until values.size) {
            ema[i] = values[i] * k + ema[i - 1] * (1.0 - k)
        }
        return ema
    }

    private fun computeRsi(closes: List<Double>, period: Int): Double {
        if (closes.size <= period) return 50.0
        var avgGain = 0.0
        var avgLoss = 0.0
        for (i in 1..period) {
            val delta = closes[i] - closes[i - 1]
            if (delta >= 0) avgGain += delta else avgLoss += abs(delta)
        }
        avgGain /= period
        avgLoss /= period
        for (i in (period + 1) until closes.size) {
            val delta = closes[i] - closes[i - 1]
            val gain = if (delta >= 0) delta else 0.0
            val loss = if (delta < 0) abs(delta) else 0.0
            avgGain = (avgGain * (period - 1) + gain) / period
            avgLoss = (avgLoss * (period - 1) + loss) / period
        }
        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return (100.0 - (100.0 / (1.0 + rs))).coerceIn(5.0, 95.0)
    }

    private fun computeMacd(closes: List<Double>): Triple<Double, Double, Double> {
        val ema12 = computeEmaSeries(closes, 12)
        val ema26 = computeEmaSeries(closes, 26)
        val macdLineSeries = closes.indices.map { ema12[it] - ema26[it] }
        val signalSeries = computeEmaSeries(macdLineSeries, 9)
        val line = macdLineSeries.lastOrNull() ?: 0.0
        val signal = signalSeries.lastOrNull() ?: 0.0
        return Triple(line, signal, line - signal)
    }

    private fun computeAtrPct(bars: List<OhlcBar>, period: Int): Double {
        if (bars.size < 2) return 0.025
        val slice = bars.takeLast(min(bars.size, period + 1))
        val trs = (1 until slice.size).map { i ->
            val h = slice[i].high
            val l = slice[i].low
            val pc = slice[i - 1].close
            max(h - l, max(abs(h - pc), abs(l - pc))) / max(0.01, pc)
        }
        return if (trs.isNotEmpty()) trs.average() else 0.025
    }

    private fun format1(v: Double): String = "%.1f".format(v)
    private fun format2(v: Double): String = "%.2f".format(v)
}
