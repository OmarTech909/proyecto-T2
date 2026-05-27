// utils/CurrencyManager.kt
package com.yourcompany.guimax.utils

import com.yourcompany.guimax.data.model.Currency

object CurrencyManager {

    private var currentCurrency: Currency = Currency.POPULAR_TOURISM[0] // USD default

    fun setCurrency(code: String, symbol: String) {
        val found = Currency.POPULAR_TOURISM.find { it.code == code }
        currentCurrency = found ?: Currency(code, "Moneda", symbol, "💱")
    }

    fun getCurrency(): Currency = currentCurrency

    fun getCode(): String = currentCurrency.code
    fun getSymbol(): String = currentCurrency.symbol

    fun formatAmount(amount: Double): String {
        return when (currentCurrency.code) {
            "JPY", "KRW" -> "${currentCurrency.symbol}${amount.toInt()}"
            else -> "${currentCurrency.symbol}${String.format("%,.2f", amount)}"
        }
    }

    // Conversión simple (si tienes tasas cargadas)
    fun convertFromUsd(usdAmount: Double, rate: Double): Double {
        return usdAmount * rate
    }
}