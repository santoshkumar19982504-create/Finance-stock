package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.domain.OhlcBar
import com.example.ui.theme.BearCoral
import com.example.ui.theme.BullEmerald
import com.example.ui.theme.HoldAmber
import com.example.ui.theme.InfoSky
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun SparklineCanvas(
    values: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minVal = values.minOrNull() ?: 0.0
        val maxVal = values.maxOrNull() ?: 1.0
        val range = max(0.001, maxVal - minVal)
        val stepX = size.width / (values.size - 1)
        val padY = size.height * 0.1f
        val usableH = size.height - padY * 2f

        val path = Path()
        val fillPath = Path()
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val norm = ((v - minVal) / range).toFloat()
            val y = size.height - padY - norm * usableH
            if (idx == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun MarketBiasGauge(
    buyCount: Int,
    holdCount: Int,
    sellCount: Int,
    modifier: Modifier = Modifier
) {
    val total = max(1, buyCount + holdCount + sellCount).toFloat()
    val buyFrac = buyCount / total
    val holdFrac = holdCount / total
    val sellFrac = sellCount / total

    Canvas(modifier = modifier) {
        val gap = 4.dp.toPx()
        val usable = size.width - gap * 2f
        val h = size.height
        val radius = CornerRadius(h / 2f, h / 2f)

        val buyW = usable * buyFrac
        val holdW = usable * holdFrac
        val sellW = usable * sellFrac

        var x = 0f
        if (buyW > 0f) {
            drawRoundRect(color = BullEmerald, topLeft = Offset(x, 0f), size = Size(buyW, h), cornerRadius = radius)
            x += buyW + gap
        }
        if (holdW > 0f) {
            drawRoundRect(color = HoldAmber, topLeft = Offset(x, 0f), size = Size(holdW, h), cornerRadius = radius)
            x += holdW + gap
        }
        if (sellW > 0f) {
            drawRoundRect(color = BearCoral, topLeft = Offset(x, 0f), size = Size(sellW, h), cornerRadius = radius)
        }
    }
}

@Composable
fun InteractiveStockChart(
    bars: List<OhlcBar>,
    sma20: List<Double?>,
    sma50: List<Double?>,
    showCandles: Boolean,
    showMovingAverages: Boolean,
    accentColor: Color,
    scrubIndex: Int?,
    onScrubIndexChange: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(bars.size) {
                    detectTapGestures(
                        onPress = { offset ->
                            if (bars.isNotEmpty() && size.width > 0) {
                                val idx = ((offset.x / size.width) * (bars.size - 1))
                                    .roundToInt()
                                    .coerceIn(0, bars.lastIndex)
                                onScrubIndexChange(idx)
                                tryAwaitRelease()
                                onScrubIndexChange(null)
                            }
                        }
                    )
                }
                .pointerInput(bars.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (bars.isNotEmpty() && size.width > 0) {
                                val idx = ((offset.x / size.width) * (bars.size - 1))
                                    .roundToInt()
                                    .coerceIn(0, bars.lastIndex)
                                onScrubIndexChange(idx)
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            if (bars.isNotEmpty() && size.width > 0) {
                                val idx = ((change.position.x / size.width) * (bars.size - 1))
                                    .roundToInt()
                                    .coerceIn(0, bars.lastIndex)
                                onScrubIndexChange(idx)
                            }
                        },
                        onDragEnd = { onScrubIndexChange(null) },
                        onDragCancel = { onScrubIndexChange(null) }
                    )
                }
        ) {
            if (bars.size < 2) return@Canvas
            val minLow = bars.minOf { it.low }
            val maxHigh = bars.maxOf { it.high }
            val minSma = if (showMovingAverages) {
                (sma20.filterNotNull() + sma50.filterNotNull()).minOrNull() ?: minLow
            } else minLow
            val maxSma = if (showMovingAverages) {
                (sma20.filterNotNull() + sma50.filterNotNull()).maxOrNull() ?: maxHigh
            } else maxHigh

            val floor = minOf(minLow, minSma)
            val ceil = maxOf(maxHigh, maxSma)
            val range = max(0.01, ceil - floor)
            val padTop = 14.dp.toPx()
            val padBottom = 18.dp.toPx()
            val plotH = size.height - padTop - padBottom

            fun yFor(price: Double): Float {
                val norm = ((price - floor) / range).toFloat()
                return padTop + plotH * (1f - norm)
            }

            fun xFor(index: Int): Float =
                (index.toFloat() / (bars.size - 1).toFloat()) * size.width

            // Horizontal dashed reference grid
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
            repeat(4) { step ->
                val gy = padTop + (plotH * step / 3f)
                drawLine(
                    color = Color(0xFF28344B).copy(alpha = 0.6f),
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
            }

            if (showCandles) {
                val candleWidth = (size.width / bars.size * 0.56f).coerceIn(3f, 18f)
                bars.forEachIndexed { i, bar ->
                    val cx = xFor(i)
                    val bull = bar.close >= bar.open
                    val c = if (bull) BullEmerald else BearCoral
                    // Wick
                    drawLine(
                        color = c.copy(alpha = 0.85f),
                        start = Offset(cx, yFor(bar.high)),
                        end = Offset(cx, yFor(bar.low)),
                        strokeWidth = 1.3.dp.toPx()
                    )
                    val topY = yFor(maxOf(bar.open, bar.close))
                    val botY = yFor(minOf(bar.open, bar.close))
                    val bodyH = max(2f, botY - topY)
                    drawRoundRect(
                        color = c,
                        topLeft = Offset(cx - candleWidth / 2f, topY),
                        size = Size(candleWidth, bodyH),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            } else {
                val linePath = Path()
                val fillPath = Path()
                bars.forEachIndexed { i, bar ->
                    val x = xFor(i)
                    val y = yFor(bar.close)
                    if (i == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, size.height - padBottom)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(size.width, size.height - padBottom)
                fillPath.close()

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.25f), Color.Transparent),
                        startY = padTop,
                        endY = size.height - padBottom
                    )
                )
                drawPath(
                    path = linePath,
                    color = accentColor,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            if (showMovingAverages) {
                fun drawSma(series: List<Double?>, color: Color) {
                    val path = Path()
                    var started = false
                    series.forEachIndexed { i, v ->
                        if (v != null && i < bars.size) {
                            val x = xFor(i)
                            val y = yFor(v)
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                        }
                    }
                    if (started) {
                        drawPath(
                            path = path,
                            color = color.copy(alpha = 0.9f),
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                drawSma(sma20, InfoSky)
                drawSma(sma50, HoldAmber)
            }

            // Active Scrubbing Crosshair
            val active = scrubIndex?.coerceIn(0, bars.lastIndex)
            if (active != null) {
                val cx = xFor(active)
                val cy = yFor(bars[active].close)
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(cx, padTop),
                    end = Offset(cx, size.height - padBottom),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
                drawCircle(color = accentColor.copy(alpha = 0.3f), radius = 10.dp.toPx(), center = Offset(cx, cy))
                drawCircle(color = accentColor, radius = 4.5.dp.toPx(), center = Offset(cx, cy))
            }
        }
    }
}
