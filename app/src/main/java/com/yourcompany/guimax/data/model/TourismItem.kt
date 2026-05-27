package com.yourcompany.guimax.data.model

import java.io.Serializable

data class TourismItem(
    val id: String = "",
    val nombre: String = "",
    val descripcion: String = "",
    val departamento: String = "",
    val categoria: String = "",
    val imagen: String = "",
    val latitud: Double = 0.0,
    val longitud: Double = 0.0,
    val tipo: String = "",
    // Campos adicionales para Guías
    val email: String? = null,
    val telefono: String? = null,
    val ciudad: String? = null,
    val idiomas: List<String>? = null,
    val biografia: String? = null,
    val especialidades: List<String>? = null,
    val experienciaAnos: Int? = null,
    val licencia: String? = null,
    val rating: Double? = null,
    val totalResenas: Int? = null,
    val biografiaCorta: String? = null,
    val certificaciones: List<String>? = null
) : Serializable {
    fun getCategoryEmoji(): String = when (tipo) {
        "Agencia" -> "\uD83C\uDFE2"
        "Guia" -> "\uD83E\uDDD1\u200D\uD83C\uDFEB"
        "Hotel" -> "\uD83C\uDFE8"
        "Lugar" -> "\uD83D\uDDFF"
        "Museo" -> "\uD83C\uDFDB\uFE0F"
        "Restaurante" -> "\uD83C\uDF74"
        else -> "\uD83D\uDCCD"
    }
}
