package com.example

import com.example.data.MarketCatalog
import com.example.domain.SignalRating
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalEngineTest {
    @Test
    fun catalogProducesBalancedBuyHoldSellSignals() {
        val analyses = MarketCatalog.allAnalyses
        val buys = analyses.count { it.signal.isBullish }
        val holds = analyses.count { it.signal == SignalRating.HOLD }
        val sells = analyses.count { it.signal.isBearish }

        analyses.forEach { a ->
            println(
                "${a.stock.ticker.padEnd(6)} ${a.signal.name.padEnd(12)} " +
                    "conv=${a.convictionScore} bias=${"%.1f".format(a.compositeBias)} " +
                    "rsi=${"%.1f".format(a.indicators.rsi14)} px=${"%.2f".format(a.currentPrice)} " +
                    "tgt=${"%.2f".format(a.targetExitPrice)} sl=${"%.2f".format(a.stopLossPrice)}"
            )
        }
        println("Distribution => BUY=$buys HOLD=$holds SELL=$sells")

        assertTrue("Expected at least 3 buy signals, got $buys", buys >= 3)
        assertTrue("Expected at least 3 sell signals, got $sells", sells >= 3)
        assertTrue("Expected all prices positive", analyses.all { it.currentPrice > 0.0 })
        assertTrue("Expected all RSI in 0..100", analyses.all { it.indicators.rsi14 in 0.0..100.0 })
    }
}
