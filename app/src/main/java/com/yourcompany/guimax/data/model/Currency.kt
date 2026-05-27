// data/model/Currency.kt
package com.yourcompany.guimax.data.model

data class Currency(
    val code: String,           // "PEN"
    val name: String,           // "Sol Peruano"
    val symbol: String,        // "S/"
    val flagEmoji: String      // "🇵🇪"
) {
    companion object {
        // Monedas populares para turismo (lista curada)
        val POPULAR_TOURISM = listOf(
            Currency("USD", "Dólar Estadounidense", "$", "🇺🇸"),
            Currency("EUR", "Euro", "€", "🇪🇺"),
            Currency("PEN", "Sol Peruano", "S/", "🇵🇪"),
            Currency("MXN", "Peso Mexicano", "$", "🇲🇽"),
            Currency("BRL", "Real Brasileño", "R$", "🇧🇷"),
            Currency("ARS", "Peso Argentino", "$", "🇦🇷"),
            Currency("CLP", "Peso Chileno", "$", "🇨🇱"),
            Currency("COP", "Peso Colombiano", "$", "🇨🇴"),
            Currency("UYU", "Peso Uruguayo", "$", "🇺🇾"),
            Currency("GBP", "Libra Esterlina", "£", "🇬🇧"),
            Currency("JPY", "Yen Japonés", "¥", "🇯🇵"),
            Currency("CAD", "Dólar Canadiense", "C$", "🇨🇦"),
            Currency("AUD", "Dólar Australiano", "A$", "🇦🇺"),
            Currency("CHF", "Franco Suizo", "Fr", "🇨🇭"),
            Currency("CNY", "Yuan Chino", "¥", "🇨🇳")
        )
    }
}