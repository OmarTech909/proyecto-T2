package com.yourcompany.guimax.data.model

data class Review(

    val id: String = "",

    val userId: String = "",

    val userName: String = "",

    val userAvatar: String = "",

    val rating: Float = 0f,

    val comment: String = "",

    val date: String = "",

    val location: String = "",

    val targetType: String = "app",

    val imageUrl: String = "",

    val helpfulCount: Int = 0,

    val reportCount: Int = 0,

    // ✅ IMPORTANTE PARA ORDENAR
    val timestamp: Long = 0L
)