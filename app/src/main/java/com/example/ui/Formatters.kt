package com.example.ui

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val usdFormat: NumberFormat
        get() = NumberFormat.getCurrencyInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }

    fun currency(value: Double): String = usdFormat.format(value)

    fun price(value: Double): String = "$${"%.2f".format(Locale.US, value)}"

    fun signedPercent(pct: Double): String {
        val sign = if (pct > 0) "+" else if (pct < 0) "-" else ""
        return "$sign${"%.2f".format(Locale.US, abs(pct))}%"
    }

    fun signedCurrency(value: Double): String {
        val sign = if (value > 0) "+" else if (value < 0) "-" else ""
        return "$sign${usdFormat.format(abs(value))}"
    }

    fun shares(value: Double): String =
        if (value == value.toLong().toDouble()) "${value.toLong()}"
        else "%.2f".format(Locale.US, value)

    fun volume(vol: Long): String = when {
        vol >= 1_000_000L -> "${"%.1f".format(Locale.US, vol / 1_000_000.0)}M"
        vol >= 1_000L -> "${"%.1f".format(Locale.US, vol / 1_000.0)}K"
        else -> vol.toString()
    }

    fun timestamp(ts: Timestamp?): String {
        val date = (ts ?: Timestamp.now()).toDate()
        return SimpleDateFormat("MMM d, h:mm a", Locale.US).format(date)
    }
}
